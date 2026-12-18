package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dsp.DspConstants
import com.example.dsp.DspMath
import com.example.dsp.DspState
import com.example.ui.theme.BevelBorderLight
import com.example.ui.theme.GridLineMajor
import com.example.ui.theme.GridLineMinor
import com.example.ui.theme.LimeGlow
import com.example.ui.theme.PanelDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs

@Composable
fun EqualizerScreen(
  state: DspState,
  onBandChanged: (Int, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Upper Frequency Response Graph (matching reference unit 20..20K log grid & -20..+20 dB)
    EqResponseGraph(
      eqBandsDb = state.eqBandsDb,
      qFactor = state.tuning.qFactor,
      onGraphTouch = { bandIdx, db -> onBandChanged(bandIdx, db) },
      modifier = Modifier.fillMaxWidth().weight(0.36f),
    )

    // Lower 15-Band Graphic Equalizer Rack
    BoxWithConstraints(
      modifier = Modifier.fillMaxWidth().weight(0.64f)
    ) {
      val edgeScaleWidth = 26.dp
      val innerWidth = maxWidth - edgeScaleWidth * 2
      val minBandWidth = 48.dp
      val needsScroll = innerWidth < minBandWidth * 15
      val bandWidth = if (needsScroll) minBandWidth else innerWidth / 15f

      Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Left dB Scale Column (10 / 0 / -10)
        EqEdgeDbScale(modifier = Modifier.width(edgeScaleWidth).fillMaxHeight())

        // 15 Interactive Faders
        val rowModifier =
          if (needsScroll) {
            Modifier.weight(1f).fillMaxHeight().horizontalScroll(rememberScrollState())
          } else {
            Modifier.weight(1f).fillMaxHeight()
          }
        Row(
          modifier = rowModifier,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          for (i in 0 until 15) {
            val bandVal = state.eqBandsDb.getOrElse(i) { 0f }
            HardwareVerticalFader(
              value = bandVal,
              minValue = DspConstants.EQ_MIN_DB,
              maxValue = DspConstants.EQ_MAX_DB,
              onValueChange = { onBandChanged(i, it) },
              topReadout = formatSignedDb(bandVal),
              bottomLabel = DspConstants.BAND_LABELS[i],
              modifier = Modifier.width(bandWidth).fillMaxHeight(),
              testTag = "eq_fader_$i",
            )
          }
        }

        // Right dB Scale Column (10 / 0 / -10)
        EqEdgeDbScale(modifier = Modifier.width(edgeScaleWidth).fillMaxHeight())
      }
    }
  }
}

@Composable
private fun EqEdgeDbScale(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier.padding(top = 20.dp, bottom = 18.dp),
    verticalArrangement = Arrangement.SpaceBetween,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = "10",
      style = MaterialTheme.typography.labelMedium,
      fontSize = 11.sp,
      color = TextPrimary,
    )
    Text(
      text = "0",
      style = MaterialTheme.typography.labelMedium,
      fontSize = 11.sp,
      color = TextPrimary,
    )
    Text(
      text = "-10",
      style = MaterialTheme.typography.labelMedium,
      fontSize = 11.sp,
      color = TextPrimary,
    )
  }
}

@Composable
private fun EqResponseGraph(
  eqBandsDb: List<Float>,
  qFactor: Float,
  onGraphTouch: (bandIdx: Int, db: Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  // Precompute sample points along logarithmic 20Hz..20kHz axis
  val samplePoints =
    remember(eqBandsDb, qFactor) {
      val steps = 160
      List(steps + 1) { idx ->
        val norm = idx / steps.toFloat()
        val freq = DspMath.normalizedLogToFreq(norm, 20.0, 20000.0)
        norm to DspMath.computeEqResponseDb(eqBandsDb, qFactor, freq)
      }
    }

  fun handleGraphPointer(offset: Offset, width: Float, height: Float) {
    val leftPad = 32f
    val rightPad = 10f
    val topPad = 10f
    val bottomPad = 20f
    val plotW = (width - leftPad - rightPad).coerceAtLeast(1f)
    val plotH = (height - topPad - bottomPad).coerceAtLeast(1f)
    val normX = ((offset.x - leftPad) / plotW).coerceIn(0f, 1f)
    val normY = ((offset.y - topPad) / plotH).coerceIn(0f, 1f)
    val freq = DspMath.normalizedLogToFreq(normX, 20.0, 20000.0)
    val nearestBand =
      DspConstants.BAND_FREQUENCIES_HZ.indices.minByOrNull {
        abs(DspConstants.BAND_FREQUENCIES_HZ[it] - freq)
      } ?: 0
    val db = ((1f - normY) * 20f - 10f).coerceIn(-10f, 10f)
    onGraphTouch(nearestBand, db)
  }

  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(4.dp))
        .background(PanelDark)
        .border(1.5.dp, BevelBorderLight.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
        .testTag("eq_response_graph")
  ) {
    Row(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)) {
      // Y-axis Labels (20, 10, 0, -10, -20)
      Column(
        modifier = Modifier.width(26.dp).fillMaxHeight().padding(bottom = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End,
      ) {
        listOf("20", "10", "0", "-10", "-20").forEach { lbl ->
          Text(
            text = lbl,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = TextSecondary,
          )
        }
      }

      Spacer(Modifier.width(4.dp))

      // Graph Plot + X-Axis Labels
      Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
        Canvas(
          modifier =
            Modifier.weight(1f)
              .fillMaxWidth()
              .pointerInput(Unit) {
                detectTapGestures { offset ->
                  handleGraphPointer(offset, size.width.toFloat(), size.height.toFloat())
                }
              }
              .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                  change.consume()
                  handleGraphPointer(
                    change.position,
                    size.width.toFloat(),
                    size.height.toFloat(),
                  )
                }
              }
        ) {
          val w = size.width
          val h = size.height

          // Minor logarithmic vertical frequency gridlines
          val minorFreqs =
            listOf(
              30.0,
              40.0,
              50.0,
              60.0,
              70.0,
              80.0,
              90.0,
              200.0,
              300.0,
              400.0,
              500.0,
              600.0,
              700.0,
              800.0,
              900.0,
              2000.0,
              3000.0,
              4000.0,
              5000.0,
              6000.0,
              7000.0,
              8000.0,
              9000.0,
              20000.0,
            )
          minorFreqs.forEach { f ->
            val x = DspMath.freqToNormalizedLog(f) * w
            drawLine(GridLineMinor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
          }

          // Major logarithmic gridlines (20, 100, 1K, 10K)
          listOf(20.0, 100.0, 1000.0, 10000.0).forEach { f ->
            val x = DspMath.freqToNormalizedLog(f) * w
            drawLine(GridLineMajor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.4f)
          }

          // Horizontal dB lines (-20, -10, 0, +10, +20)
          for (row in 0..4) {
            val y = (row / 4f) * h
            val isZero = row == 2
            drawLine(
              color = if (isZero) Color(0xFF3E4B4E) else GridLineMajor,
              start = Offset(0f, y),
              end = Offset(w, y),
              strokeWidth = if (isZero) 1.6f else 1f,
            )
          }

          // Outer border of plot area
          drawRect(color = Color(0xFF3E4A4D), style = Stroke(width = 1.2f))

          // Build EQ response path
          val curvePath = Path()
          val fillPath = Path()
          val zeroY = h * 0.5f

          samplePoints.forEachIndexed { idx, (normX, db) ->
            val x = normX * w
            val yNorm = ((20f - db) / 40f).coerceIn(0f, 1f)
            val y = yNorm * h
            if (idx == 0) {
              curvePath.moveTo(x, y)
              fillPath.moveTo(x, zeroY)
              fillPath.lineTo(x, y)
            } else {
              curvePath.lineTo(x, y)
              fillPath.lineTo(x, y)
            }
          }
          fillPath.lineTo(w, zeroY)
          fillPath.close()

          // Soft glow fill under curve
          drawPath(
            path = fillPath,
            brush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    LimeGlow.copy(alpha = 0.16f),
                    LimeGlow.copy(alpha = 0.02f),
                    LimeGlow.copy(alpha = 0.14f),
                  )
              ),
          )

          // Outer soft neon stroke
          drawPath(
            path = curvePath,
            color = LimeGlow.copy(alpha = 0.30f),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )

          // Crisp main curve
          drawPath(
            path = curvePath,
            color = LimeGlow,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
        }

        // X-axis frequency labels positioned accurately along log scale
        Box(modifier = Modifier.fillMaxWidth().height(16.dp)) {
          val labels = listOf(20.0 to "20", 100.0 to "100", 1000.0 to "1K", 10000.0 to "10K")
          BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val totalW = maxWidth
            labels.forEach { (freq, text) ->
              val norm = DspMath.freqToNormalizedLog(freq)
              val xPos = (totalW * norm - 10.dp).coerceIn(0.dp, totalW - 28.dp)
              Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = TextSecondary,
                modifier = Modifier.padding(start = xPos, top = 2.dp),
              )
            }
          }
        }
      }
    }
  }
}
