package com.example.dsp

enum class DspTab(val title: String) {
  EQUALIZER("Equalizer"),
  DELAY("Delay"),
  VOLUME("Volume"),
  EFFECT("Effect"),
  FREQUENCY("Frequency"),
  TUNING("Tuning"),
}

enum class FilterSlope(val label: String, val dbPerOct: Int) {
  BYPASS("BYPASS", 0),
  DB_6("6 dB", 6),
  DB_12("12 dB", 12),
  DB_24("24 dB", 24),
}

enum class ReverbType(val label: String) {
  NONE("OFF"),
  SMALL_ROOM("ROOM"),
  MEDIUM_HALL("HALL"),
  LARGE_HALL("ARENA"),
  PLATE("PLATE"),
}

enum class TestSignalType(val label: String) {
  GROOVE_LOOP("DSP Groove"),
  ACOUSTIC_CHORDS("Harmonic Pad"),
  PINK_NOISE("Pink Noise"),
  FREQ_SWEEP("20Hz–20kHz Sweep"),
}

enum class SpeakerChannel(val code: String, val fullName: String) {
  FL("FL", "Front Left"),
  FR("FR", "Front Right"),
  RL("RL", "Rear Left"),
  RR("RR", "Rear Right"),
  SUB("SUB", "Subwoofer"),
}

enum class CrossoverGroup(val label: String) {
  FRONT("FRONT"),
  REAR("REAR"),
  SUBWOOFER("SUBWOOFER"),
}

object DspConstants {
  val BAND_FREQUENCIES_HZ =
    listOf(25, 40, 63, 100, 160, 250, 400, 630, 1000, 1600, 2500, 4000, 6300, 10000, 16000)

  val BAND_LABELS =
    listOf(
      "25",
      "40",
      "63",
      "100",
      "160",
      "250",
      "400",
      "630",
      "1K",
      "1.6K",
      "2.5K",
      "4K",
      "6.3K",
      "10K",
      "16K",
    )

  const val EQ_MIN_DB = -10f
  const val EQ_MAX_DB = 10f

  val REFERENCE_CUSTOM_EQ =
    listOf(3f, 4f, 4f, 3f, 2f, 0f, -5f, -6f, -4f, 4f, 1f, 3f, 3f, 6f, 6f)

  val PRESET_BANKS: List<Pair<String, List<Float>>> =
    listOf(
      "CUSTOM" to REFERENCE_CUSTOM_EQ,
      "FLAT" to List(15) { 0f },
      "ROCK" to listOf(5f, 4f, 3f, 1f, -1f, -2f, -1f, 1f, 2f, 3f, 4f, 5f, 5f, 4f, 3f),
      "JAZZ" to listOf(3f, 3f, 2f, 1f, -1f, -2f, 0f, 2f, 3f, 2f, 1f, 2f, 3f, 3f, 2f),
      "POP" to listOf(-1f, 0f, 2f, 4f, 4f, 2f, 0f, -1f, 0f, 2f, 3f, 4f, 4f, 3f, 2f),
      "VOCAL" to listOf(-3f, -3f, -2f, -1f, 0f, 2f, 4f, 5f, 5f, 4f, 2f, 1f, 0f, -1f, -2f),
      "BASS+" to listOf(8f, 8f, 7f, 5f, 3f, 1f, 0f, 0f, 0f, 1f, 2f, 2f, 3f, 3f, 2f),
      "CLUB" to listOf(6f, 5f, 4f, 2f, 0f, -2f, -3f, -2f, 0f, 2f, 4f, 5f, 6f, 5f, 4f),
    )

  // Quick-access factory presets P1, P2, P3
  val QUICK_P1_BASS_PUNCH = listOf(7f, 7f, 6f, 4f, 2f, 0f, -2f, -2f, 0f, 2f, 3f, 3f, 4f, 4f, 3f)
  val QUICK_P2_VOCAL_STAGE = listOf(-2f, -2f, -1f, 0f, 1f, 2f, 4f, 5f, 4f, 3f, 2f, 2f, 1f, 0f, -1f)
  val QUICK_P3_LIVE_CLARITY = listOf(4f, 4f, 3f, 2f, 0f, -3f, -4f, -3f, 1f, 3f, 4f, 5f, 6f, 6f, 5f)
}

data class ChannelConfig(
  val delayMs: Float = 0f,
  val gainDb: Float = 0f,
  val muted: Boolean = false,
  val phaseInverted: Boolean = false,
)

data class CrossoverConfig(
  val hpfFreqHz: Float = 20f,
  val hpfSlope: FilterSlope = FilterSlope.BYPASS,
  val lpfFreqHz: Float = 20000f,
  val lpfSlope: FilterSlope = FilterSlope.BYPASS,
)

data class EffectConfig(
  val bassBoost: Float = 0.25f,
  val virtualizer: Float = 0.20f,
  val reverbType: ReverbType = ReverbType.NONE,
  val tubeWarmth: Float = 0.15f,
  val compressor: Float = 0.10f,
)

data class TuningConfig(
  val qFactor: Float = 1.4f,
  val loudnessEnabled: Boolean = false,
  val limiterEnabled: Boolean = true,
  val globalSessionEnabled: Boolean = false,
  val testSignal: TestSignalType = TestSignalType.GROOVE_LOOP,
)

data class DspState(
  val activeTab: DspTab = DspTab.EQUALIZER,
  val eqBandsDb: List<Float> = DspConstants.REFERENCE_CUSTOM_EQ,
  val activePresetName: String = "CUSTOM",
  val activeQuickSlot: String? = null, // P1..P3 or U1..U3
  val savedUserSlots: Map<String, List<Float>> = emptyMap(),
  val masterVolume: Float = 0.80f, // 0..1
  val masterMuted: Boolean = false,
  val channels: Map<SpeakerChannel, ChannelConfig> =
    mapOf(
      SpeakerChannel.FL to ChannelConfig(delayMs = 1.2f, gainDb = 0f),
      SpeakerChannel.FR to ChannelConfig(delayMs = 0.0f, gainDb = 0f),
      SpeakerChannel.RL to ChannelConfig(delayMs = 2.4f, gainDb = -1.5f),
      SpeakerChannel.RR to ChannelConfig(delayMs = 1.8f, gainDb = -1.5f),
      SpeakerChannel.SUB to ChannelConfig(delayMs = 3.5f, gainDb = 2.0f),
    ),
  val selectedCrossoverGroup: CrossoverGroup = CrossoverGroup.FRONT,
  val crossovers: Map<CrossoverGroup, CrossoverConfig> =
    mapOf(
      CrossoverGroup.FRONT to
        CrossoverConfig(
          hpfFreqHz = 65f,
          hpfSlope = FilterSlope.DB_12,
          lpfFreqHz = 20000f,
          lpfSlope = FilterSlope.BYPASS,
        ),
      CrossoverGroup.REAR to
        CrossoverConfig(
          hpfFreqHz = 80f,
          hpfSlope = FilterSlope.DB_12,
          lpfFreqHz = 16000f,
          lpfSlope = FilterSlope.DB_6,
        ),
      CrossoverGroup.SUBWOOFER to
        CrossoverConfig(
          hpfFreqHz = 25f,
          hpfSlope = FilterSlope.DB_24,
          lpfFreqHz = 95f,
          lpfSlope = FilterSlope.DB_24,
        ),
    ),
  val effects: EffectConfig = EffectConfig(),
  val tuning: TuningConfig = TuningConfig(),
)

data class AudioTelemetry(
  val isPlaying: Boolean = false,
  val sourceName: String = "Internal: DSP Groove",
  val isExternalFile: Boolean = false,
  val leftPeak: Float = 0f,
  val rightPeak: Float = 0f,
  val isClipping: Boolean = false,
  val globalEffectStatus: String = "32-BIT INTERNAL DSP",
)
