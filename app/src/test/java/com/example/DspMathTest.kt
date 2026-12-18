package com.example

import com.example.dsp.CrossoverConfig
import com.example.dsp.DelayLine
import com.example.dsp.DspConstants
import com.example.dsp.DspMath
import com.example.dsp.FilterSlope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DspMathTest {

  @Test
  fun flatEqProducesZeroDbResponse() {
    val flat = List(15) { 0f }
    val dbAt1k = DspMath.computeEqResponseDb(flat, qFactor = 1.4f, freqHz = 1000.0)
    assertEquals(0f, dbAt1k, 0.01f)
  }

  @Test
  fun boostedBandReflectsGainAtCenterFrequency() {
    val bands = MutableList(15) { 0f }
    bands[8] = 6f // 1K band
    val dbAt1k = DspMath.computeEqResponseDb(bands, qFactor = 1.4f, freqHz = 1000.0)
    assertTrue("Expected ~+6 dB at 1kHz, got $dbAt1k", dbAt1k in 5.5f..6.5f)
  }

  @Test
  fun delayMsConvertsAccuratelyToCentimeters() {
    assertEquals(34.3f, DspMath.delayMsToCm(1.0f), 0.05f)
    assertEquals(0f, DspMath.delayMsToCm(0f), 0.001f)
  }

  @Test
  fun crossoverAttenuatesOutOfBandFrequencies() {
    val subCfg =
      CrossoverConfig(
        hpfFreqHz = 25f,
        hpfSlope = FilterSlope.DB_24,
        lpfFreqHz = 90f,
        lpfSlope = FilterSlope.DB_24,
      )
    val subPassband = DspMath.computeCrossoverResponseDb(subCfg, 55.0)
    val subStopband = DspMath.computeCrossoverResponseDb(subCfg, 500.0)
    assertTrue("Passband should be near 0 dB, got $subPassband", subPassband > -2f)
    assertTrue("Stopband at 500Hz should be strongly attenuated, got $subStopband", subStopband < -20f)
  }

  @Test
  fun delayLineDelaysSampleByExactFrames() {
    val line = DelayLine(64)
    val inputs = floatArrayOf(1f, 0f, 0f, 0f, 0f)
    val outputs = FloatArray(5)
    for (i in inputs.indices) {
      outputs[i] = line.process(inputs[i], delaySamples = 3)
    }
    assertEquals(0f, outputs[0], 0.0001f)
    assertEquals(0f, outputs[1], 0.0001f)
    assertEquals(0f, outputs[2], 0.0001f)
    assertEquals(1f, outputs[3], 0.0001f)
  }

  @Test
  fun referencePresetHasFifteenBandsAndLabels() {
    assertEquals(15, DspConstants.BAND_FREQUENCIES_HZ.size)
    assertEquals(15, DspConstants.BAND_LABELS.size)
    assertEquals(15, DspConstants.REFERENCE_CUSTOM_EQ.size)
  }
}
