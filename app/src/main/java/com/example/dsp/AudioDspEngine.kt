package com.example.dsp

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.os.Build
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AudioDspEngine(private val context: Context) {

  private val sampleRate = 48000
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var playbackJob: Job? = null

  @Volatile private var currentState = DspState()
  @Volatile private var selectedUri: Uri? = null
  @Volatile private var selectedFileName: String? = null

  // Stereo 15-band EQ biquads
  private val leftEq = Array(15) { BiquadFilter() }
  private val rightEq = Array(15) { BiquadFilter() }

  // Bass boost low-shelf & loudness contour
  private val leftBassShelf = BiquadFilter()
  private val rightBassShelf = BiquadFilter()
  private val leftHpf1 = BiquadFilter()
  private val leftHpf2 = BiquadFilter()
  private val rightHpf1 = BiquadFilter()
  private val rightHpf2 = BiquadFilter()
  private val leftLpf1 = BiquadFilter()
  private val leftLpf2 = BiquadFilter()
  private val rightLpf1 = BiquadFilter()
  private val rightLpf2 = BiquadFilter()

  // Time alignment delay lines (max 25ms at 48kHz = 1200 samples)
  private val leftDelay = DelayLine(1400)
  private val rightDelay = DelayLine(1400)

  // Simple stereo Schroeder reverb taps
  private val revBufL = FloatArray(3600)
  private val revBufR = FloatArray(3900)
  private var revIdxL = 0
  private var revIdxR = 0

  // Android native Session 0 global AudioEffects (optional)
  private var globalDynamics: DynamicsProcessing? = null
  private var globalEq: Equalizer? = null
  private var globalBass: BassBoost? = null
  private var globalVirt: Virtualizer? = null

  private val _telemetry = MutableStateFlow(AudioTelemetry())
  val telemetry: StateFlow<AudioTelemetry> = _telemetry.asStateFlow()

  private val coeffsLock = Any()

  init {
    recomputeCoefficients(currentState)
  }

  fun updateState(state: DspState) {
    val prevGlobal = currentState.tuning.globalSessionEnabled
    val prevSignal = currentState.tuning.testSignal
    currentState = state
    recomputeCoefficients(state)

    if (state.tuning.globalSessionEnabled != prevGlobal) {
      if (state.tuning.globalSessionEnabled) {
        attachGlobalEffects()
      } else {
        releaseGlobalEffects()
      }
    } else if (state.tuning.globalSessionEnabled) {
      syncGlobalEffects(state)
    }

    if (!state.tuning.globalSessionEnabled) {
      _telemetry.update { it.copy(globalEffectStatus = "32-BIT INTERNAL DSP") }
    }

    if (selectedUri == null && state.tuning.testSignal != prevSignal) {
      _telemetry.update { it.copy(sourceName = "Internal: ${state.tuning.testSignal.label}") }
    }
  }

  private fun recomputeCoefficients(state: DspState) {
    val sr = sampleRate.toDouble()
    val q = state.tuning.qFactor.toDouble()
    val eqCoeffs =
      Array(15) { i ->
        val bandGain = state.eqBandsDb.getOrElse(i) { 0f }.toDouble()
        DspMath.peakingEqCoeffs(
          freqHz = DspConstants.BAND_FREQUENCIES_HZ[i].toDouble(),
          gainDb = bandGain,
          qFactor = q,
          sampleRate = sr,
        )
      }

    val bassGainDb = state.effects.bassBoost * 9.0 + if (state.tuning.loudnessEnabled) 3.5 else 0.0
    val bassCoeffs = DspMath.lowShelfCoeffs(85.0, bassGainDb, sr)

    val frontXover = state.crossovers[CrossoverGroup.FRONT] ?: CrossoverConfig()
    val hpfC =
      if (frontXover.hpfSlope != FilterSlope.BYPASS) {
        DspMath.highPassCoeffs(frontXover.hpfFreqHz.toDouble(), 0.7071, sr)
      } else {
        BiquadCoeffs()
      }
    val lpfC =
      if (frontXover.lpfSlope != FilterSlope.BYPASS) {
        DspMath.lowPassCoeffs(frontXover.lpfFreqHz.toDouble(), 0.7071, sr)
      } else {
        BiquadCoeffs()
      }

    synchronized(coeffsLock) {
      for (i in 0 until 15) {
        leftEq[i].update(eqCoeffs[i])
        rightEq[i].update(eqCoeffs[i])
      }
      leftBassShelf.update(bassCoeffs)
      rightBassShelf.update(bassCoeffs)
      leftHpf1.update(hpfC)
      leftHpf2.update(hpfC)
      rightHpf1.update(hpfC)
      rightHpf2.update(hpfC)
      leftLpf1.update(lpfC)
      leftLpf2.update(lpfC)
      rightLpf1.update(lpfC)
      rightLpf2.update(lpfC)
    }
  }

  fun setAudioUri(uri: Uri?, displayName: String?) {
    selectedUri = uri
    selectedFileName = displayName
    val label =
      if (uri != null) {
        displayName ?: "Audio File"
      } else {
        "Internal: ${currentState.tuning.testSignal.label}"
      }
    _telemetry.update { it.copy(sourceName = label, isExternalFile = uri != null) }
    if (_telemetry.value.isPlaying) {
      stopPlayback()
      startPlayback()
    }
  }

  fun togglePlayback() {
    if (_telemetry.value.isPlaying) {
      stopPlayback()
    } else {
      startPlayback()
    }
  }

  fun startPlayback() {
    if (playbackJob?.isActive == true) return
    _telemetry.update { it.copy(isPlaying = true) }
    playbackJob =
      scope.launch {
        val minBufBytes =
          AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
          )
        val bufferFrames = max(minBufBytes / 4, 1024)
        val track =
          try {
            AudioTrack.Builder()
              .setAudioAttributes(
                AudioAttributes.Builder()
                  .setUsage(AudioAttributes.USAGE_MEDIA)
                  .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                  .build()
              )
              .setAudioFormat(
                AudioFormat.Builder()
                  .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                  .setSampleRate(sampleRate)
                  .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                  .build()
              )
              .setBufferSizeInBytes(bufferFrames * 4)
              .setTransferMode(AudioTrack.MODE_STREAM)
              .build()
          } catch (_: Throwable) {
            _telemetry.update { it.copy(isPlaying = false, leftPeak = 0f, rightPeak = 0f) }
            return@launch
          }

        try {
          track.play()
          val uri = selectedUri
          if (uri != null) {
            streamDecodedFile(track, uri, bufferFrames)
          } else {
            streamSynthesizedAudio(track, bufferFrames)
          }
        } finally {
          runCatching {
            track.pause()
            track.flush()
            track.release()
          }
          _telemetry.update {
            it.copy(isPlaying = false, leftPeak = 0f, rightPeak = 0f, isClipping = false)
          }
        }
      }
  }

  fun stopPlayback() {
    playbackJob?.cancel()
    playbackJob = null
    _telemetry.update {
      it.copy(isPlaying = false, leftPeak = 0f, rightPeak = 0f, isClipping = false)
    }
  }

  private fun CoroutineScope.streamSynthesizedAudio(track: AudioTrack, chunkFrames: Int) {
    val pcmOut = ShortArray(chunkFrames * 2)
    val leftIn = FloatArray(chunkFrames)
    val rightIn = FloatArray(chunkFrames)
    var sampleCounter = 0L
    var pinkB0 = 0.0
    var pinkB1 = 0.0
    var pinkB2 = 0.0
    val rng = Random(42)

    while (isActive) {
      val signal = currentState.tuning.testSignal
      for (i in 0 until chunkFrames) {
        val t = sampleCounter.toDouble() / sampleRate.toDouble()
        var l = 0f
        var r = 0f
        when (signal) {
          TestSignalType.GROOVE_LOOP -> {
            // Musical 120 BPM groove: warm sub bass + chord pad + rhythmic hi-hat pulse
            val beatPos = (t * 2.0) % 4.0
            val subFreq =
              when {
                beatPos < 1.0 -> 55.0 // A1
                beatPos < 2.0 -> 65.41 // C2
                beatPos < 3.0 -> 73.42 // D2
                else -> 49.0 // G1
              }
            val beatFrac = (t * 2.0) % 1.0
            val kickEnv = kotlin.math.exp(-beatFrac * 9.0)
            val kickFreq = 48.0 + 90.0 * kotlin.math.exp(-beatFrac * 24.0)
            val kick = sin(2.0 * PI * kickFreq * beatFrac) * kickEnv * 0.45

            val bassEnv = kotlin.math.exp(-((t * 4.0) % 1.0) * 3.5)
            val bass =
              (sin(2.0 * PI * subFreq * t) * 0.6 +
                sin(2.0 * PI * subFreq * 2.0 * t) * 0.22 +
                sin(2.0 * PI * subFreq * 3.0 * t) * 0.08) * bassEnv * 0.42

            val pad =
              (sin(2.0 * PI * 220.0 * t) +
                sin(2.0 * PI * 277.18 * t) +
                sin(2.0 * PI * 329.63 * t) +
                sin(2.0 * PI * 440.0 * t) * 0.6) * 0.08

            val hatFrac = (t * 4.0) % 1.0
            val hatEnv = kotlin.math.exp(-hatFrac * 45.0)
            val hat = (rng.nextFloat() * 2f - 1f) * hatEnv.toFloat() * 0.14f

            l = (kick + bass + pad).toFloat() + hat * 0.8f
            r = (kick + bass + pad * 0.95).toFloat() - hat * 0.8f
          }
          TestSignalType.ACOUSTIC_CHORDS -> {
            val chordStep = ((t * 0.5) % 4.0).toInt()
            val freqs =
              when (chordStep) {
                0 -> doubleArrayOf(130.81, 196.0, 261.63, 329.63, 392.0) // Cmaj
                1 -> doubleArrayOf(110.0, 164.81, 220.0, 261.63, 329.63) // Am
                2 -> doubleArrayOf(87.31, 174.61, 220.0, 261.63, 349.23) // Fmaj
                else -> doubleArrayOf(98.0, 196.0, 246.94, 293.66, 392.0) // Gmaj
              }
            var sumL = 0.0
            var sumR = 0.0
            freqs.forEachIndexed { idx, f ->
              val vibrato = 1.0 + 0.002 * sin(2.0 * PI * 4.5 * t + idx)
              val tone = sin(2.0 * PI * f * vibrato * t) * 0.13
              val pan = (idx - 2) * 0.15
              sumL += tone * (1.0 - pan)
              sumR += tone * (1.0 + pan)
            }
            l = sumL.toFloat()
            r = sumR.toFloat()
          }
          TestSignalType.PINK_NOISE -> {
            val white = rng.nextDouble() * 2.0 - 1.0
            pinkB0 = 0.99765 * pinkB0 + white * 0.0990460
            pinkB1 = 0.96300 * pinkB1 + white * 0.2965164
            pinkB2 = 0.57000 * pinkB2 + white * 1.0526913
            val pink = (pinkB0 + pinkB1 + pinkB2 + white * 0.1848) * 0.08
            l = pink.toFloat()
            r = (pink * 0.98).toFloat()
          }
          TestSignalType.FREQ_SWEEP -> {
            val sweepPeriod = 8.0
            val phase = (t % sweepPeriod) / sweepPeriod
            val freq = 20.0 * 1000.0.pow(phase)
            val amp = 0.35 * sin(2.0 * PI * freq * t)
            l = amp.toFloat()
            r = amp.toFloat()
          }
        }
        leftIn[i] = l
        rightIn[i] = r
        sampleCounter++
      }

      processAndWriteChunk(track, leftIn, rightIn, chunkFrames, pcmOut)
    }
  }

  private fun CoroutineScope.streamDecodedFile(
    track: AudioTrack,
    uri: Uri,
    chunkFrames: Int,
  ) {
    val pcmOut = ShortArray(chunkFrames * 2)
    val leftChunk = FloatArray(chunkFrames)
    val rightChunk = FloatArray(chunkFrames)

    while (isActive) {
      val extractor = MediaExtractor()
      var codec: MediaCodec? = null
      try {
        extractor.setDataSource(context, uri, null)
        var audioTrackIdx = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
          val fmt = extractor.getTrackFormat(i)
          val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
          if (mime.startsWith("audio/")) {
            audioTrackIdx = i
            format = fmt
            break
          }
        }
        if (audioTrackIdx < 0 || format == null) {
          // Fallback to internal groove if unsupported track
          streamSynthesizedAudio(track, chunkFrames)
          return
        }
        extractor.selectTrack(audioTrackIdx)
        val mime = format.getString(MediaFormat.KEY_MIME)!!
        codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var outputDone = false
        var srcChannels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        var srcSampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var fillIdx = 0

        while (isActive && !outputDone) {
          if (!inputDone) {
            val inIdx = codec.dequeueInputBuffer(5000)
            if (inIdx >= 0) {
              val inBuf = codec.getInputBuffer(inIdx)
              val sampleSize = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
              if (sampleSize < 0) {
                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                inputDone = true
              } else {
                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                extractor.advance()
              }
            }
          }

          val outIdx = codec.dequeueOutputBuffer(info, 5000)
          if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
            val outFmt = codec.outputFormat
            srcChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            srcSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
          } else if (outIdx >= 0) {
            val outBuf = codec.getOutputBuffer(outIdx)
            if (outBuf != null && info.size > 0) {
              outBuf.order(ByteOrder.LITTLE_ENDIAN)
              val shortBuf = outBuf.asShortBuffer()
              val totalShorts = info.size / 2
              val step = (srcSampleRate.toDouble() / sampleRate.toDouble()).coerceAtLeast(0.25)
              var srcPos = 0.0
              val totalFrames = totalShorts / srcChannels.coerceAtLeast(1)

              while (srcPos < totalFrames && isActive) {
                val frameIdx = srcPos.toInt().coerceIn(0, totalFrames - 1)
                val sIdx = frameIdx * srcChannels
                val l = shortBuf.get(sIdx) / 32768f
                val r =
                  if (srcChannels >= 2 && sIdx + 1 < totalShorts) {
                    shortBuf.get(sIdx + 1) / 32768f
                  } else {
                    l
                  }
                leftChunk[fillIdx] = l
                rightChunk[fillIdx] = r
                fillIdx++
                if (fillIdx >= chunkFrames) {
                  processAndWriteChunk(track, leftChunk, rightChunk, chunkFrames, pcmOut)
                  fillIdx = 0
                }
                srcPos += step
              }
            }
            codec.releaseOutputBuffer(outIdx, false)
            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
              outputDone = true
            }
          }
        }
      } catch (_: Throwable) {
        streamSynthesizedAudio(track, chunkFrames)
        return
      } finally {
        runCatching {
          codec?.stop()
          codec?.release()
        }
        runCatching { extractor.release() }
      }
    }
  }

  private fun processAndWriteChunk(
    track: AudioTrack,
    leftIn: FloatArray,
    rightIn: FloatArray,
    frames: Int,
    pcmOut: ShortArray,
  ) {
    val state = currentState
    val flCfg = state.channels[SpeakerChannel.FL] ?: ChannelConfig()
    val frCfg = state.channels[SpeakerChannel.FR] ?: ChannelConfig()
    val frontXover = state.crossovers[CrossoverGroup.FRONT] ?: CrossoverConfig()

    val flDelaySamples = ((flCfg.delayMs / 1000f) * sampleRate).toInt()
    val frDelaySamples = ((frCfg.delayMs / 1000f) * sampleRate).toInt()
    val flGain =
      if (flCfg.muted) 0f
      else DspMath.dbToLinear(flCfg.gainDb) * (if (flCfg.phaseInverted) -1f else 1f)
    val frGain =
      if (frCfg.muted) 0f
      else DspMath.dbToLinear(frCfg.gainDb) * (if (frCfg.phaseInverted) -1f else 1f)

    val masterGain = if (state.masterMuted) 0f else state.masterVolume
    val width = 1f + state.effects.virtualizer * 0.85f
    val warmth = state.effects.tubeWarmth
    val compAmt = state.effects.compressor
    val limiterOn = state.tuning.limiterEnabled

    val revMix =
      when (state.effects.reverbType) {
        ReverbType.NONE -> 0f
        ReverbType.SMALL_ROOM -> 0.14f
        ReverbType.MEDIUM_HALL -> 0.24f
        ReverbType.LARGE_HALL -> 0.34f
        ReverbType.PLATE -> 0.28f
      }
    val revFeedback =
      when (state.effects.reverbType) {
        ReverbType.NONE -> 0f
        ReverbType.SMALL_ROOM -> 0.35f
        ReverbType.MEDIUM_HALL -> 0.55f
        ReverbType.LARGE_HALL -> 0.72f
        ReverbType.PLATE -> 0.62f
      }

    var peakL = 0f
    var peakR = 0f
    var clipped = false

    synchronized(coeffsLock) {
      for (i in 0 until frames) {
        var l = leftIn[i]
        var r = rightIn[i]

        // 1. 15-Band Peaking EQ
        for (b in 0 until 15) {
          l = leftEq[b].process(l)
          r = rightEq[b].process(r)
        }

        // 2. BassBoost + Loudness low shelf
        l = leftBassShelf.process(l)
        r = rightBassShelf.process(r)

        // 3. Crossover HPF / LPF
        if (frontXover.hpfSlope != FilterSlope.BYPASS) {
          l = leftHpf1.process(l)
          r = rightHpf1.process(r)
          if (frontXover.hpfSlope == FilterSlope.DB_24) {
            l = leftHpf2.process(l)
            r = rightHpf2.process(r)
          }
        }
        if (frontXover.lpfSlope != FilterSlope.BYPASS) {
          l = leftLpf1.process(l)
          r = rightLpf1.process(r)
          if (frontXover.lpfSlope == FilterSlope.DB_24) {
            l = leftLpf2.process(l)
            r = rightLpf2.process(r)
          }
        }

        // 4. Stereo Virtualizer (Mid/Side width)
        if (state.effects.virtualizer > 0.01f) {
          val mid = 0.5f * (l + r)
          val side = 0.5f * (l - r) * width
          l = mid + side
          r = mid - side
        }

        // 5. Reverb
        if (revMix > 0.01f) {
          val tapL = revBufL[revIdxL]
          val tapR = revBufR[revIdxR]
          revBufL[revIdxL] = l + tapR * revFeedback
          revBufR[revIdxR] = r + tapL * revFeedback
          revIdxL = (revIdxL + 1) % revBufL.size
          revIdxR = (revIdxR + 1) % revBufR.size
          l = l * (1f - revMix * 0.4f) + tapL * revMix
          r = r * (1f - revMix * 0.4f) + tapR * revMix
        }

        // 6. Tube Warmth Saturation
        l = DspMath.softSaturate(l, warmth)
        r = DspMath.softSaturate(r, warmth)

        // 7. Time Alignment Delay + Channel Gain/Phase
        l = leftDelay.process(l, flDelaySamples) * flGain
        r = rightDelay.process(r, frDelaySamples) * frGain

        // 8. Soft Compressor
        if (compAmt > 0.05f) {
          val env = max(abs(l), abs(r))
          val thresh = 0.45f - compAmt * 0.2f
          if (env > thresh) {
            val ratio = 1f + compAmt * 3f
            val target = thresh + (env - thresh) / ratio
            val gainComp = target / env
            l *= gainComp
            r *= gainComp
          }
        }

        // 9. Master Volume & Limiter
        l *= masterGain
        r *= masterGain

        if (limiterOn) {
          l = DspMath.softSaturate(l, 0.2f).coerceIn(-0.98f, 0.98f)
          r = DspMath.softSaturate(r, 0.2f).coerceIn(-0.98f, 0.98f)
        } else {
          if (abs(l) > 0.99f || abs(r) > 0.99f) clipped = true
          l = l.coerceIn(-1f, 1f)
          r = r.coerceIn(-1f, 1f)
        }

        peakL = max(peakL, abs(l))
        peakR = max(peakR, abs(r))

        pcmOut[i * 2] = (l * 32767f).toInt().toShort()
        pcmOut[i * 2 + 1] = (r * 32767f).toInt().toShort()
      }
    }

    _telemetry.update {
      it.copy(
        leftPeak = peakL,
        rightPeak = peakR,
        isClipping = clipped,
      )
    }

    track.write(pcmOut, 0, frames * 2)
  }

  private fun attachGlobalEffects() {
    releaseGlobalEffects()
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val cfg =
          DynamicsProcessing.Config.Builder(
              DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
              1,
              true,
              15,
              false,
              0,
              false,
              0,
              false,
            )
            .build()
        val dp = DynamicsProcessing(0, 0, cfg)
        dp.enabled = true
        globalDynamics = dp
        syncGlobalEffects(currentState)
        _telemetry.update { it.copy(globalEffectStatus = "GLOBAL MIX 15-BAND ACTIVE") }
      } else {
        val eq = Equalizer(0, 0).apply { enabled = true }
        val bass = BassBoost(0, 0).apply { enabled = true }
        val virt = Virtualizer(0, 0).apply { enabled = true }
        globalEq = eq
        globalBass = bass
        globalVirt = virt
        syncGlobalEffects(currentState)
        _telemetry.update { it.copy(globalEffectStatus = "GLOBAL MIX EQ ACTIVE") }
      }
    } catch (_: Throwable) {
      releaseGlobalEffects()
      _telemetry.update { it.copy(globalEffectStatus = "SESSION 0 RESTRICTED • INTERNAL DSP") }
    }
  }

  private fun syncGlobalEffects(state: DspState) {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val dp = globalDynamics ?: return
        val eq = dp.getPreEqByChannelIndex(0)
        eq.isEnabled = true
        for (i in 0 until 15) {
          val band = eq.getBand(i)
          band.isEnabled = true
          band.cutoffFrequency = DspConstants.BAND_FREQUENCIES_HZ[i].toFloat()
          band.gain = state.eqBandsDb.getOrElse(i) { 0f }
          eq.setBand(i, band)
        }
        dp.setPreEqAllChannelsTo(eq)
      } else {
        val eq = globalEq ?: return
        val numBands = eq.numberOfBands.toInt()
        val range = eq.bandLevelRange
        val minLvl = range[0].toFloat()
        val maxLvl = range[1].toFloat()
        for (b in 0 until numBands) {
          val centerHz = eq.getCenterFreq(b.toShort()) / 1000
          val nearestIdx =
            DspConstants.BAND_FREQUENCIES_HZ.indices.minByOrNull {
              abs(DspConstants.BAND_FREQUENCIES_HZ[it] - centerHz)
            } ?: 0
          val db = state.eqBandsDb.getOrElse(nearestIdx) { 0f }
          val norm = ((db + 10f) / 20f).coerceIn(0f, 1f)
          val lvl = (minLvl + norm * (maxLvl - minLvl)).toInt().toShort()
          eq.setBandLevel(b.toShort(), lvl)
        }
        globalBass?.setStrength((state.effects.bassBoost * 1000).toInt().toShort())
        globalVirt?.setStrength((state.effects.virtualizer * 1000).toInt().toShort())
      }
    }
  }

  private fun releaseGlobalEffects() {
    runCatching { globalDynamics?.release() }
    runCatching { globalEq?.release() }
    runCatching { globalBass?.release() }
    runCatching { globalVirt?.release() }
    globalDynamics = null
    globalEq = null
    globalBass = null
    globalVirt = null
  }

  fun release() {
    stopPlayback()
    releaseGlobalEffects()
  }
}
