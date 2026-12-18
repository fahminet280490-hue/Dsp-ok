package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dsp.AudioTelemetry
import com.example.dsp.CrossoverConfig
import com.example.dsp.CrossoverGroup
import com.example.dsp.DspMath
import com.example.dsp.DspState
import com.example.dsp.EffectConfig
import com.example.dsp.FilterSlope
import com.example.dsp.ReverbType
import com.example.dsp.TestSignalType
import com.example.dsp.TuningConfig
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.BevelBorderLight
import com.example.ui.theme.ButtonDarkBottom
import com.example.ui.theme.ButtonDarkTop
import com.example.ui.theme.ButtonFaceBottom
import com.example.ui.theme.ButtonFaceTop
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GridLineMajor
import com.example.ui.theme.GridLineMinor
import com.example.ui.theme.LimeGlow
import com.example.ui.theme.PanelDark
import com.example.ui.theme.PanelRecessed
import com.example.ui.theme.ShareTechMonoFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EffectScreen(
  state: DspState,
  onUpdateEffects: ((EffectConfig) -> EffectConfig) -> Unit,
  modifier: Modifier = Modifier,
) {
  val fx = state.effects
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .padding(horizontal = 14.dp, vertical = 10.dp)
        .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Rotary DSP Processors Row
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(6.dp))
          .background(PanelDark)
          .border(1.5.dp, BevelBorderLight.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
          .padding(12.dp)
    ) {
      Column {
        Text(
          text = "ACOUSTIC & DYNAMICS PROCESSORS",
          style = MaterialTheme.typography.labelSmall,
          color = CyanAccent,
          letterSpacing = 1.sp,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          HardwareRotaryKnob(
            label = "BASS BOOST",
            valueText = "${(fx.bassBoost * 100).roundToInt()}%",
            normalizedValue = fx.bassBoost,
            onValueChange = { v -> onUpdateEffects { it.copy(bassBoost = v) } },
            accentColor = LimeGlow,
          )
          HardwareRotaryKnob(
            label = "VIRTUALIZER",
            valueText = "${(fx.virtualizer * 100).roundToInt()}%",
            normalizedValue = fx.virtualizer,
            onValueChange = { v -> onUpdateEffects { it.copy(virtualizer = v) } },
            accentColor = CyanAccent,
          )
          HardwareRotaryKnob(
            label = "TUBE WARMTH",
            valueText = "${(fx.tubeWarmth * 100).roundToInt()}%",
            normalizedValue = fx.tubeWarmth,
            onValueChange = { v -> onUpdateEffects { it.copy(tubeWarmth = v) } },
            accentColor = AlertAmber,
          )
          HardwareRotaryKnob(
            label = "COMPRESSOR",
            valueText = "${(fx.compressor * 100).roundToInt()}%",
            normalizedValue = fx.compressor,
            onValueChange = { v -> onUpdateEffects { it.copy(compressor = v) } },
            accentColor = LimeGlow,
          )
        }
      }
    }

    // Spatial Reverb Matrix
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(6.dp))
          .background(PanelRecessed)
          .border(1.dp, BevelBorderLight.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
          .padding(12.dp)
    ) {
      Column {
        Text(
          text = "SPATIAL REVERB AMBIENCE",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
          letterSpacing = 1.sp,
        )
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ReverbType.entries.forEach { preset ->
            val selected = fx.reverbType == preset
            Box(
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(5.dp))
                  .background(
                    if (selected) Brush.verticalGradient(listOf(Color(0xFF283A3D), Color(0xFF172325)))
                    else Brush.verticalGradient(listOf(ButtonFaceTop, ButtonFaceBottom))
                  )
                  .border(
                    1.dp,
                    if (selected) CyanAccent else BevelBorderLight.copy(alpha = 0.45f),
                    RoundedCornerShape(5.dp),
                  )
                  .clickable { onUpdateEffects { it.copy(reverbType = preset) } }
                  .padding(vertical = 10.dp)
                  .testTag("reverb_${preset.name.lowercase()}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = preset.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) CyanAccent else TextPrimary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun FrequencyScreen(
  state: DspState,
  onSelectGroup: (CrossoverGroup) -> Unit,
  onUpdateCrossover: (CrossoverGroup, (CrossoverConfig) -> CrossoverConfig) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeGroup = state.selectedCrossoverGroup
  val cfg = state.crossovers[activeGroup] ?: CrossoverConfig()

  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Combined Crossover Frequency Graph
    CrossoverGraph(
      crossovers = state.crossovers,
      activeGroup = activeGroup,
      modifier = Modifier.fillMaxWidth().weight(0.42f),
    )

    // Group Selector + HPF/LPF Controls
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .weight(0.58f)
          .clip(RoundedCornerShape(6.dp))
          .background(PanelRecessed)
          .border(1.dp, BevelBorderLight.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
          .padding(10.dp)
          .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Group Selector Pills
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CrossoverGroup.entries.forEach { grp ->
          val selected = grp == activeGroup
          val accent =
            when (grp) {
              CrossoverGroup.FRONT -> LimeGlow
              CrossoverGroup.REAR -> CyanAccent
              CrossoverGroup.SUBWOOFER -> AlertAmber
            }
          Box(
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(5.dp))
                .background(
                  if (selected) Brush.verticalGradient(listOf(Color(0xFF28373A), Color(0xFF172123)))
                  else Brush.verticalGradient(listOf(ButtonDarkTop, ButtonDarkBottom))
                )
                .border(1.dp, if (selected) accent else GridLineMajor, RoundedCornerShape(5.dp))
                .clickable { onSelectGroup(grp) }
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = grp.label,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) accent else TextSecondary,
            )
          }
        }
      }

      // HPF & LPF side-by-side on wide, stacked on narrow
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 560.dp
        if (wide) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            FilterControlCard(
              title = "HIGH-PASS FILTER (HPF)",
              freqHz = cfg.hpfFreqHz,
              minFreq = 20f,
              maxFreq = 250f,
              slope = cfg.hpfSlope,
              accent = LimeGlow,
              onFreqChange = { f -> onUpdateCrossover(activeGroup) { it.copy(hpfFreqHz = f) } },
              onSlopeChange = { s -> onUpdateCrossover(activeGroup) { it.copy(hpfSlope = s) } },
              modifier = Modifier.weight(1f),
            )
            FilterControlCard(
              title = "LOW-PASS FILTER (LPF)",
              freqHz = cfg.lpfFreqHz,
              minFreq = 40f,
              maxFreq = 20000f,
              slope = cfg.lpfSlope,
              accent = CyanAccent,
              onFreqChange = { f -> onUpdateCrossover(activeGroup) { it.copy(lpfFreqHz = f) } },
              onSlopeChange = { s -> onUpdateCrossover(activeGroup) { it.copy(lpfSlope = s) } },
              modifier = Modifier.weight(1f),
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterControlCard(
              title = "HIGH-PASS FILTER (HPF)",
              freqHz = cfg.hpfFreqHz,
              minFreq = 20f,
              maxFreq = 250f,
              slope = cfg.hpfSlope,
              accent = LimeGlow,
              onFreqChange = { f -> onUpdateCrossover(activeGroup) { it.copy(hpfFreqHz = f) } },
              onSlopeChange = { s -> onUpdateCrossover(activeGroup) { it.copy(hpfSlope = s) } },
              modifier = Modifier.fillMaxWidth(),
            )
            FilterControlCard(
              title = "LOW-PASS FILTER (LPF)",
              freqHz = cfg.lpfFreqHz,
              minFreq = 40f,
              maxFreq = 20000f,
              slope = cfg.lpfSlope,
              accent = CyanAccent,
              onFreqChange = { f -> onUpdateCrossover(activeGroup) { it.copy(lpfFreqHz = f) } },
              onSlopeChange = { s -> onUpdateCrossover(activeGroup) { it.copy(lpfSlope = s) } },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FilterControlCard(
  title: String,
  freqHz: Float,
  minFreq: Float,
  maxFreq: Float,
  slope: FilterSlope,
  accent: Color,
  onFreqChange: (Float) -> Unit,
  onSlopeChange: (FilterSlope) -> Unit,
  modifier: Modifier = Modifier,
) {
  val norm =
    DspMath.freqToNormalizedLog(freqHz.toDouble(), minFreq.toDouble(), maxFreq.toDouble())
  val formattedFreq =
    if (freqHz >= 1000f) String.format(Locale.US, "%.1f kHz", freqHz / 1000f)
    else "${freqHz.roundToInt()} Hz"

  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(5.dp))
        .background(PanelDark)
        .border(1.dp, GridLineMajor, RoundedCornerShape(5.dp))
        .padding(8.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(text = title, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      Text(
        text = if (slope == FilterSlope.BYPASS) "BYPASS" else formattedFreq,
        fontFamily = ShareTechMonoFamily,
        fontSize = 13.sp,
        color = accent,
      )
    }

    Slider(
      value = norm,
      onValueChange = { n ->
        val f = DspMath.normalizedLogToFreq(n, minFreq.toDouble(), maxFreq.toDouble()).toFloat()
        onFreqChange(f)
      },
      colors =
        SliderDefaults.colors(
          thumbColor = accent,
          activeTrackColor = accent,
          inactiveTrackColor = GridLineMajor,
        ),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      FilterSlope.entries.forEach { s ->
        val selected = s == slope
        Box(
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(4.dp))
              .background(if (selected) accent.copy(alpha = 0.2f) else Color(0xFF151A1C))
              .border(1.dp, if (selected) accent else GridLineMajor, RoundedCornerShape(4.dp))
              .clickable { onSlopeChange(s) }
              .padding(vertical = 5.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = s.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else TextSecondary,
          )
        }
      }
    }
  }
}

@Composable
private fun CrossoverGraph(
  crossovers: Map<CrossoverGroup, CrossoverConfig>,
  activeGroup: CrossoverGroup,
  modifier: Modifier = Modifier,
) {
  val curves =
    remember(crossovers) {
      val steps = 140
      CrossoverGroup.entries.associateWith { grp ->
        val cfg = crossovers[grp] ?: CrossoverConfig()
        List(steps + 1) { i ->
          val norm = i / steps.toFloat()
          val freq = DspMath.normalizedLogToFreq(norm, 20.0, 20000.0)
          norm to DspMath.computeCrossoverResponseDb(cfg, freq)
        }
      }
    }

  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(4.dp))
        .background(PanelDark)
        .border(1.5.dp, BevelBorderLight.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
        .padding(8.dp)
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      listOf(20.0, 100.0, 1000.0, 10000.0).forEach { f ->
        val x = DspMath.freqToNormalizedLog(f) * w
        drawLine(GridLineMajor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.2f)
      }
      for (r in 0..4) {
        val y = (r / 4f) * h
        drawLine(GridLineMinor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
      }

      val order = listOf(CrossoverGroup.SUBWOOFER, CrossoverGroup.REAR, CrossoverGroup.FRONT)
      order.forEach { grp ->
        val pts = curves[grp] ?: return@forEach
        val color =
          when (grp) {
            CrossoverGroup.FRONT -> LimeGlow
            CrossoverGroup.REAR -> CyanAccent
            CrossoverGroup.SUBWOOFER -> AlertAmber
          }
        val path = Path()
        pts.forEachIndexed { idx, (nx, db) ->
          val x = nx * w
          // Map +6 dB .. -36 dB
          val yNorm = ((6f - db) / 42f).coerceIn(0f, 1f)
          val y = yNorm * h
          if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val isActive = grp == activeGroup
        drawPath(
          path = path,
          color = if (isActive) color else color.copy(alpha = 0.35f),
          style = Stroke(width = if (isActive) 2.5.dp.toPx() else 1.5.dp.toPx(), cap = StrokeCap.Round),
        )
      }
    }

    Row(
      modifier = Modifier.align(Alignment.TopEnd),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("● FRONT", style = MaterialTheme.typography.labelSmall, color = LimeGlow)
      Text("● REAR", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
      Text("● SUB", style = MaterialTheme.typography.labelSmall, color = AlertAmber)
    }
  }
}

@Composable
fun TuningScreen(
  state: DspState,
  telemetry: AudioTelemetry,
  onUpdateTuning: ((TuningConfig) -> TuningConfig) -> Unit,
  onPickAudioFile: () -> Unit,
  onClearExternalAudio: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tune = state.tuning
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .padding(horizontal = 14.dp, vertical = 10.dp)
        .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Audio Source & Built-in Signal Generator
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(6.dp))
          .background(PanelDark)
          .border(1.5.dp, BevelBorderLight.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
          .padding(12.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "AUDIO SOURCE & SIGNAL GENERATOR",
              style = MaterialTheme.typography.labelSmall,
              color = CyanAccent,
              letterSpacing = 1.sp,
            )
            Text(
              text = "Active: ${telemetry.sourceName}  •  ${telemetry.globalEffectStatus}",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (telemetry.isExternalFile) {
              Box(
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.verticalGradient(listOf(ButtonDarkTop, ButtonDarkBottom)))
                    .border(1.dp, GridLineMajor, RoundedCornerShape(5.dp))
                    .clickable(onClick = onClearExternalAudio)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text("USE SYNTH", style = MaterialTheme.typography.labelSmall, color = AlertAmber)
              }
            }
            Box(
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(5.dp))
                  .background(Brush.verticalGradient(listOf(ButtonFaceTop, ButtonFaceBottom)))
                  .border(1.dp, CyanAccent.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
                  .clickable(onClick = onPickAudioFile)
                  .padding(horizontal = 12.dp, vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.AudioFile,
                  contentDescription = "Choose audio file",
                  tint = CyanAccent,
                  modifier = Modifier.width(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("PICK AUDIO FILE", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TestSignalType.entries.forEach { sig ->
            val selected = !telemetry.isExternalFile && tune.testSignal == sig
            Box(
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(5.dp))
                  .background(if (selected) LimeGlow.copy(alpha = 0.16f) else PanelRecessed)
                  .border(1.dp, if (selected) LimeGlow else GridLineMajor, RoundedCornerShape(5.dp))
                  .clickable {
                    onClearExternalAudio()
                    onUpdateTuning { it.copy(testSignal = sig) }
                  }
                  .padding(horizontal = 6.dp, vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = sig.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) LimeGlow else TextSecondary,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // Parametric Q-Factor & System Switches
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(6.dp))
          .background(PanelRecessed)
          .border(1.dp, BevelBorderLight.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
          .padding(12.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Tune,
              contentDescription = null,
              tint = LimeGlow,
              modifier = Modifier.width(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = "PARAMETRIC EQ BANDWIDTH (Q-FACTOR)",
              style = MaterialTheme.typography.labelSmall,
              color = TextPrimary,
            )
          }
          Text(
            text = String.format(Locale.US, "Q = %.2f", tune.qFactor),
            fontFamily = ShareTechMonoFamily,
            fontSize = 13.sp,
            color = LimeGlow,
          )
        }

        Slider(
          value = tune.qFactor,
          onValueChange = { q -> onUpdateTuning { it.copy(qFactor = q) } },
          valueRange = 0.7f..3.0f,
          colors =
            SliderDefaults.colors(
              thumbColor = LimeGlow,
              activeTrackColor = LimeGlow,
              inactiveTrackColor = GridLineMajor,
            ),
        )

        TuningToggleRow(
          title = "Loudness Contour Compensation",
          subtitle = "Dynamic low-end warmth (+3.5 dB shelf) for low listening levels",
          checked = tune.loudnessEnabled,
          onCheckedChange = { v -> onUpdateTuning { it.copy(loudnessEnabled = v) } },
        )
        TuningToggleRow(
          title = "Output Brickwall Limiter",
          subtitle = "Prevents digital clipping when boosting multiple EQ bands",
          checked = tune.limiterEnabled,
          onCheckedChange = { v -> onUpdateTuning { it.copy(limiterEnabled = v) } },
        )
        TuningToggleRow(
          title = "Global Output Mix Hook (Session 0)",
          subtitle = "Apply Android DynamicsProcessing/Equalizer to device media output when permitted",
          checked = tune.globalSessionEnabled,
          onCheckedChange = { v -> onUpdateTuning { it.copy(globalSessionEnabled = v) } },
        )
      }
    }
  }
}

@Composable
private fun TuningToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(5.dp))
        .background(PanelDark)
        .border(1.dp, GridLineMajor, RoundedCornerShape(5.dp))
        .padding(horizontal = 10.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
      Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = PanelDark,
          checkedTrackColor = LimeGlow,
          uncheckedThumbColor = TextSecondary,
          uncheckedTrackColor = Color(0xFF1F2729),
        ),
    )
  }
}
