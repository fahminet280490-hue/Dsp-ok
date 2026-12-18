package com.example.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

data class BiquadCoeffs(
  val b0: Double = 1.0,
  val b1: Double = 0.0,
  val b2: Double = 0.0,
  val a1: Double = 0.0,
  val a2: Double = 0.0,
)

class BiquadFilter {
  private var coeffs = BiquadCoeffs()
  private var z1 = 0.0
  private var z2 = 0.0

  fun update(newCoeffs: BiquadCoeffs) {
    coeffs = newCoeffs
  }

  fun reset() {
    z1 = 0.0
    z2 = 0.0
  }

  fun process(input: Float): Float {
    val x = input.toDouble()
    val y = coeffs.b0 * x + z1
    z1 = coeffs.b1 * x - coeffs.a1 * y + z2
    z2 = coeffs.b2 * x - coeffs.a2 * y
    return y.toFloat()
  }
}

class DelayLine(maxSamples: Int) {
  private val buffer = FloatArray(maxSamples.coerceAtLeast(1))
  private var writeIdx = 0

  fun process(sample: Float, delaySamples: Int): Float {
    val clampedDelay = delaySamples.coerceIn(0, buffer.size - 1)
    buffer[writeIdx] = sample
    var readIdx = writeIdx - clampedDelay
    if (readIdx < 0) readIdx += buffer.size
    val out = buffer[readIdx]
    writeIdx = (writeIdx + 1) % buffer.size
    return out
  }

  fun clear() {
    buffer.fill(0f)
    writeIdx = 0
  }
}

object DspMath {

  private const val SPEED_OF_SOUND_CM_PER_MS = 34.3f

  fun delayMsToCm(delayMs: Float): Float = delayMs * SPEED_OF_SOUND_CM_PER_MS

  fun dbToLinear(db: Float): Float = 10.0.pow(db / 20.0).toFloat()

  fun peakingEqCoeffs(
    freqHz: Double,
    gainDb: Double,
    qFactor: Double,
    sampleRate: Double,
  ): BiquadCoeffs {
    if (kotlin.math.abs(gainDb) < 0.01) return BiquadCoeffs()
    val a = 10.0.pow(gainDb / 40.0)
    val omega = 2.0 * PI * freqHz.coerceIn(10.0, sampleRate * 0.45) / sampleRate
    val sinW = sin(omega)
    val cosW = cos(omega)
    val alpha = sinW / (2.0 * qFactor.coerceIn(0.3, 6.0))

    val b0 = 1.0 + alpha * a
    val b1 = -2.0 * cosW
    val b2 = 1.0 - alpha * a
    val a0 = 1.0 + alpha / a
    val a1 = -2.0 * cosW
    val a2 = 1.0 - alpha / a

    return BiquadCoeffs(
      b0 = b0 / a0,
      b1 = b1 / a0,
      b2 = b2 / a0,
      a1 = a1 / a0,
      a2 = a2 / a0,
    )
  }

  fun lowShelfCoeffs(
    freqHz: Double,
    gainDb: Double,
    sampleRate: Double,
  ): BiquadCoeffs {
    if (kotlin.math.abs(gainDb) < 0.01) return BiquadCoeffs()
    val a = 10.0.pow(gainDb / 40.0)
    val omega = 2.0 * PI * freqHz.coerceIn(15.0, sampleRate * 0.4) / sampleRate
    val sinW = sin(omega)
    val cosW = cos(omega)
    val sqrtA = sqrt(a)
    val alpha = sinW / 2.0 * sqrt(2.0)

    val b0 = a * ((a + 1.0) - (a - 1.0) * cosW + 2.0 * sqrtA * alpha)
    val b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW)
    val b2 = a * ((a + 1.0) - (a - 1.0) * cosW - 2.0 * sqrtA * alpha)
    val a0 = (a + 1.0) + (a - 1.0) * cosW + 2.0 * sqrtA * alpha
    val a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW)
    val a2 = (a + 1.0) + (a - 1.0) * cosW - 2.0 * sqrtA * alpha

    return BiquadCoeffs(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
  }

  fun highPassCoeffs(
    freqHz: Double,
    qFactor: Double = 0.7071,
    sampleRate: Double,
  ): BiquadCoeffs {
    val omega = 2.0 * PI * freqHz.coerceIn(10.0, sampleRate * 0.45) / sampleRate
    val sinW = sin(omega)
    val cosW = cos(omega)
    val alpha = sinW / (2.0 * qFactor)

    val b0 = (1.0 + cosW) / 2.0
    val b1 = -(1.0 + cosW)
    val b2 = (1.0 + cosW) / 2.0
    val a0 = 1.0 + alpha
    val a1 = -2.0 * cosW
    val a2 = 1.0 - alpha

    return BiquadCoeffs(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
  }

  fun lowPassCoeffs(
    freqHz: Double,
    qFactor: Double = 0.7071,
    sampleRate: Double,
  ): BiquadCoeffs {
    val omega = 2.0 * PI * freqHz.coerceIn(20.0, sampleRate * 0.45) / sampleRate
    val sinW = sin(omega)
    val cosW = cos(omega)
    val alpha = sinW / (2.0 * qFactor)

    val b0 = (1.0 - cosW) / 2.0
    val b1 = 1.0 - cosW
    val b2 = (1.0 - cosW) / 2.0
    val a0 = 1.0 + alpha
    val a1 = -2.0 * cosW
    val a2 = 1.0 - alpha

    return BiquadCoeffs(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
  }

  /**
   * Computes exact frequency response magnitude in dB of a biquad at frequency [freqHz].
   */
  fun biquadMagnitudeDb(coeffs: BiquadCoeffs, freqHz: Double, sampleRate: Double): Double {
    val w = 2.0 * PI * freqHz / sampleRate
    val cosW = cos(w)
    val cos2W = cos(2.0 * w)
    val sinW = sin(w)
    val sin2W = sin(2.0 * w)

    val numRe = coeffs.b0 + coeffs.b1 * cosW + coeffs.b2 * cos2W
    val numIm = -(coeffs.b1 * sinW + coeffs.b2 * sin2W)
    val denRe = 1.0 + coeffs.a1 * cosW + coeffs.a2 * cos2W
    val denIm = -(coeffs.a1 * sinW + coeffs.a2 * sin2W)

    val numSq = numRe * numRe + numIm * numIm
    val denSq = (denRe * denRe + denIm * denIm).coerceAtLeast(1e-18)
    val mag = sqrt(numSq / denSq).coerceAtLeast(1e-9)
    return 20.0 * log10(mag)
  }

  /**
   * Computes the combined 15-band EQ curve magnitude in dB at [freqHz].
   */
  fun computeEqResponseDb(
    bandsDb: List<Float>,
    qFactor: Float,
    freqHz: Double,
    sampleRate: Double = 48000.0,
  ): Float {
    var totalDb = 0.0
    val count = minOf(bandsDb.size, DspConstants.BAND_FREQUENCIES_HZ.size)
    for (i in 0 until count) {
      val gain = bandsDb[i].toDouble()
      if (kotlin.math.abs(gain) < 0.05) continue
      val coeffs =
        peakingEqCoeffs(
          freqHz = DspConstants.BAND_FREQUENCIES_HZ[i].toDouble(),
          gainDb = gain,
          qFactor = qFactor.toDouble(),
          sampleRate = sampleRate,
        )
      totalDb += biquadMagnitudeDb(coeffs, freqHz, sampleRate)
    }
    // Gentle ultrasonic roll-off above 18kHz like analog/DAC reconstruction filter
    if (freqHz > 16500.0) {
      val ratio = (freqHz - 16500.0) / 3500.0
      totalDb -= (ratio * ratio * 3.5).coerceAtMost(8.0)
    }
    return totalDb.toFloat().coerceIn(-20f, 20f)
  }

  /**
   * Computes crossover magnitude response in dB at [freqHz] for HPF + LPF.
   */
  fun computeCrossoverResponseDb(config: CrossoverConfig, freqHz: Double): Float {
    var db = 0.0
    if (config.hpfSlope != FilterSlope.BYPASS) {
      val ratio = (config.hpfFreqHz.toDouble() / freqHz.coerceAtLeast(1.0)).coerceAtLeast(1e-4)
      val order = config.hpfSlope.dbPerOct / 6.0
      db += -10.0 * log10(1.0 + ratio.pow(2.0 * order))
    }
    if (config.lpfSlope != FilterSlope.BYPASS) {
      val ratio = (freqHz / config.lpfFreqHz.toDouble().coerceAtLeast(1.0)).coerceAtLeast(1e-4)
      val order = config.lpfSlope.dbPerOct / 6.0
      db += -10.0 * log10(1.0 + ratio.pow(2.0 * order))
    }
    return db.toFloat().coerceIn(-36f, 6f)
  }

  fun softSaturate(sample: Float, warmth: Float): Float {
    if (warmth <= 0.01f) return sample
    val drive = 1f + warmth * 2.5f
    return (tanh((sample * drive).toDouble()) / tanh(drive.toDouble())).toFloat()
  }

  fun freqToNormalizedLog(freqHz: Double, minHz: Double = 20.0, maxHz: Double = 20000.0): Float {
    val logMin = ln(minHz)
    val logMax = ln(maxHz)
    val logF = ln(freqHz.coerceIn(minHz, maxHz))
    return ((logF - logMin) / (logMax - logMin)).toFloat()
  }

  fun normalizedLogToFreq(norm: Float, minHz: Double = 20.0, maxHz: Double = 20000.0): Double {
    val logMin = ln(minHz)
    val logMax = ln(maxHz)
    return kotlin.math.exp(logMin + norm.coerceIn(0f, 1f) * (logMax - logMin))
  }
}
