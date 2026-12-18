package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dsp.AudioTelemetry
import com.example.dsp.DspTab
import com.example.ui.theme.BevelBorderDark
import com.example.ui.theme.BevelBorderLight
import com.example.ui.theme.ButtonDarkBottom
import com.example.ui.theme.ButtonDarkTop
import com.example.ui.theme.ButtonFaceBottom
import com.example.ui.theme.ButtonFaceTop
import com.example.ui.theme.ClipRed
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanDim
import com.example.ui.theme.FaderCapBottom
import com.example.ui.theme.FaderCapTop
import com.example.ui.theme.LcdBacklightBottom
import com.example.ui.theme.LcdBacklightTop
import com.example.ui.theme.LcdInk
import com.example.ui.theme.LimeCore
import com.example.ui.theme.LimeGlow
import com.example.ui.theme.PanelDark
import com.example.ui.theme.PanelRecessed
import com.example.ui.theme.ShareTechMonoFamily
import com.example.ui.theme.TabActiveBottom
import com.example.ui.theme.TabActiveTop
import com.example.ui.theme.TabInactiveBottom
import com.example.ui.theme.TabInactiveTop
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HardwareTopTabBar(
  activeTab: DspTab,
  onSelectTab: (DspTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth().height(48.dp).background(PanelDark),
    horizontalArrangement = Arrangement.spacedBy(1.dp),
  ) {
    DspTab.entries.forEach { tab ->
      val selected = tab == activeTab
      val bgBrush =
        if (selected) {
          Brush.verticalGradient(listOf(TabActiveTop, TabActiveBottom))
        } else {
          Brush.verticalGradient(listOf(TabInactiveTop, TabInactiveBottom))
        }
      Box(
        modifier =
          Modifier.weight(1f)
            .fillMaxHeight()
            .background(bgBrush)
            .clickable { onSelectTab(tab) }
            .testTag("tab_${tab.name.lowercase()}"),
        contentAlignment = Alignment.Center,
      ) {
        if (selected) {
          Box(
            modifier =
              Modifier.align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(3.dp)
                .background(CyanAccent)
          )
        }
        Text(
          text = tab.title,
          style = MaterialTheme.typography.titleMedium,
          fontSize = 13.sp,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          color = if (selected) CyanAccent else TextPrimary.copy(alpha = 0.85f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }
    }
  }
}

@Composable
fun HardwareBrandHeader(
  telemetry: AudioTelemetry,
  onTogglePlay: () -> Unit,
  onPickAudioFile: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        HardwareScrewIcon()
        Spacer(Modifier.width(8.dp))
        Text(
          text = "DSP",
          style = MaterialTheme.typography.titleLarge,
          fontSize = 19.sp,
          fontWeight = FontWeight.Bold,
          color = TextPrimary,
          letterSpacing = 1.5.sp,
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "ADVANCE MUSIC STATION",
          style = MaterialTheme.typography.labelSmall,
          fontSize = 10.sp,
          color = TextSecondary,
          letterSpacing = 1.2.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        // Mini L/R LED meter + Source Pill
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(4.dp))
              .background(PanelRecessed)
              .border(1.dp, BevelBorderLight.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
              .padding(horizontal = 7.dp, vertical = 4.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            MiniLevelLed(level = telemetry.leftPeak, isPlaying = telemetry.isPlaying)
            Text(
              text = telemetry.sourceName,
              style = MaterialTheme.typography.labelSmall,
              color = if (telemetry.isPlaying) LimeGlow else TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.width(88.dp),
            )
          }
        }

        // Load Local Audio Button
        Box(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(5.dp))
              .background(Brush.verticalGradient(listOf(ButtonDarkTop, ButtonDarkBottom)))
              .border(1.dp, BevelBorderLight.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
              .clickable(onClick = onPickAudioFile)
              .padding(horizontal = 8.dp, vertical = 5.dp)
              .testTag("pick_audio_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.AudioFile,
            contentDescription = "Load local audio file",
            tint = CyanAccent,
            modifier = Modifier.size(16.dp),
          )
        }

        // Play / Pause DSP Engine Button
        Box(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(5.dp))
              .background(
                if (telemetry.isPlaying) {
                  Brush.verticalGradient(listOf(LimeGlow, LimeCore))
                } else {
                  Brush.verticalGradient(listOf(ButtonFaceTop, ButtonFaceBottom))
                }
              )
              .border(1.dp, BevelBorderLight.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
              .clickable(onClick = onTogglePlay)
              .padding(horizontal = 10.dp, vertical = 5.dp)
              .testTag("play_pause_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (telemetry.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription = if (telemetry.isPlaying) "Pause DSP audio" else "Play DSP audio",
              tint = if (telemetry.isPlaying) PanelDark else LimeGlow,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(3.dp))
            Text(
              text = if (telemetry.isPlaying) "ON" else "PLAY",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (telemetry.isPlaying) PanelDark else TextPrimary,
            )
          }
        }

        HardwareScrewIcon()
      }
    }

    // Subtle cyan hairline under header
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp)
          .height(1.5.dp)
          .background(
            Brush.horizontalGradient(
              listOf(Color.Transparent, CyanAccent.copy(alpha = 0.85f), CyanDim.copy(alpha = 0.4f), Color.Transparent)
            )
          )
    )
  }
}

@Composable
private fun HardwareScrewIcon() {
  Canvas(modifier = Modifier.size(10.dp)) {
    val r = size.minDimension / 2f
    drawCircle(color = Color(0xFF0A0E10), radius = r)
    drawCircle(color = Color(0xFF2B3538), radius = r * 0.78f)
    drawLine(
      color = Color(0xFF0F1416),
      start = Offset(center.x - r * 0.45f, center.y),
      end = Offset(center.x + r * 0.45f, center.y),
      strokeWidth = 1.4f,
    )
    drawLine(
      color = Color(0xFF0F1416),
      start = Offset(center.x, center.y - r * 0.45f),
      end = Offset(center.x, center.y + r * 0.45f),
      strokeWidth = 1.4f,
    )
  }
}

@Composable
private fun MiniLevelLed(level: Float, isPlaying: Boolean) {
  Canvas(modifier = Modifier.width(18.dp).height(8.dp)) {
    val segments = 5
    val segW = (size.width - (segments - 1) * 1.5f) / segments
    for (i in 0 until segments) {
      val threshold = (i + 1) / segments.toFloat()
      val lit = isPlaying && level >= threshold * 0.75f
      val color =
        when {
          !lit -> Color(0xFF1F2729)
          i == segments - 1 -> ClipRed
          i >= segments - 2 -> Color(0xFFF2C94C)
          else -> LimeGlow
        }
      drawRoundRect(
        color = color,
        topLeft = Offset(i * (segW + 1.5f), 0f),
        size = Size(segW, size.height),
        cornerRadius = CornerRadius(1.dp.toPx()),
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HardwareBottomControlDeck(
  presetName: String,
  activeQuickSlot: String?,
  savedUserSlots: Set<String>,
  onPrevPreset: () -> Unit,
  onNextPreset: () -> Unit,
  onQuickSlotClick: (String) -> Unit,
  onUserSlotLongPress: (String) -> Unit,
  onResetClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  androidx.compose.foundation.layout.BoxWithConstraints(
    modifier =
      modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(listOf(Color(0xFF101618), Color(0xFF0A0D0F)))
        )
        .border(1.dp, BevelBorderDark)
        .padding(horizontal = 12.dp, vertical = 6.dp)
  ) {
    val isWide = maxWidth >= 600.dp

    val presetSelector: @Composable () -> Unit = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        RoundArrowButton(isLeft = true, onClick = onPrevPreset, testTag = "preset_prev_button")

        Box(
          modifier =
            Modifier.width(114.dp)
              .height(34.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(Brush.verticalGradient(listOf(LcdBacklightTop, LcdBacklightBottom)))
              .border(1.5.dp, Color(0xFF0B0E0D), RoundedCornerShape(4.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = presetName,
            fontFamily = ShareTechMonoFamily,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = LcdInk,
            letterSpacing = 1.4.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        RoundArrowButton(isLeft = false, onClick = onNextPreset, testTag = "preset_next_button")
      }
    }

    val resetButton: @Composable () -> Unit = {
      Box(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .height(34.dp)
            .defaultMinSize(minWidth = 80.dp)
            .shadow(2.dp, RoundedCornerShape(5.dp))
            .clip(RoundedCornerShape(5.dp))
            .background(Brush.verticalGradient(listOf(ButtonDarkTop, ButtonDarkBottom)))
            .border(1.dp, BevelBorderLight.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
            .clickable(onClick = onResetClick)
            .padding(horizontal = 12.dp)
            .testTag("reset_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "RESET",
          style = MaterialTheme.typography.labelLarge,
          fontSize = 13.sp,
          color = TextPrimary,
          letterSpacing = 1.sp,
        )
      }
    }

    val slotRow: @Composable (Modifier) -> Unit = { rowMod ->
      Row(
        modifier = rowMod,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        listOf("P1", "P2", "P3").forEach { slot ->
          HardwarePresetButton(
            label = slot,
            isActive = activeQuickSlot == slot,
            hasIndicatorDot = false,
            onClick = { onQuickSlotClick(slot) },
            onLongClick = null,
            modifier = Modifier.weight(1f, fill = false).defaultMinSize(minWidth = 42.dp),
          )
        }
        listOf("U1", "U2", "U3").forEach { slot ->
          HardwarePresetButton(
            label = slot,
            isActive = activeQuickSlot == slot,
            hasIndicatorDot = savedUserSlots.contains(slot),
            onClick = { onQuickSlotClick(slot) },
            onLongClick = { onUserSlotLongPress(slot) },
            modifier = Modifier.weight(1f, fill = false).defaultMinSize(minWidth = 42.dp),
          )
        }
      }
    }

    if (isWide) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        presetSelector()
        slotRow(Modifier.weight(1f))
        resetButton()
      }
    } else {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          presetSelector()
          resetButton()
        }
        slotRow(Modifier.fillMaxWidth())
      }
    }
  }
}

@Composable
private fun RoundArrowButton(
  isLeft: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Box(
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .size(34.dp)
        .shadow(3.dp, CircleShape)
        .clip(CircleShape)
        .background(
          Brush.verticalGradient(listOf(Color(0xFF2B3134), Color(0xFF131618)))
        )
        .border(1.dp, BevelBorderLight.copy(alpha = 0.45f), CircleShape)
        .clickable(onClick = onClick)
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector =
        if (isLeft) Icons.AutoMirrored.Filled.KeyboardArrowLeft
        else Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = if (isLeft) "Previous preset" else "Next preset",
      tint = TextSecondary,
      modifier = Modifier.size(20.dp),
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HardwarePresetButton(
  label: String,
  isActive: Boolean,
  hasIndicatorDot: Boolean,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val bg =
    if (isActive) {
      Brush.verticalGradient(listOf(Color(0xFF4C575A), Color(0xFF2C3336)))
    } else {
      Brush.verticalGradient(listOf(ButtonFaceTop, ButtonFaceBottom))
    }
  val borderColor = if (isActive) LimeGlow.copy(alpha = 0.85f) else BevelBorderLight.copy(alpha = 0.55f)

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .height(34.dp)
        .shadow(2.dp, RoundedCornerShape(5.dp))
        .clip(RoundedCornerShape(5.dp))
        .background(bg)
        .border(1.dp, borderColor, RoundedCornerShape(5.dp))
        .combinedClickable(
          onClick = onClick,
          onLongClick = onLongClick,
        )
        .padding(horizontal = 10.dp)
        .testTag("preset_btn_${label.lowercase()}"),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontSize = 13.sp,
        color = if (isActive) LimeGlow else TextPrimary,
      )
      if (hasIndicatorDot) {
        Box(
          modifier =
            Modifier.size(width = 12.dp, height = 2.dp)
              .background(if (isActive) LimeGlow else CyanAccent, RoundedCornerShape(1.dp))
        )
      }
    }
  }
}

/**
 * Custom hardware-style vertical fader matching the reference unit:
 * Dark recessed channel, bright lime active bottom fill, metallic gunmetal fader cap with lime slit.
 */
@Composable
fun HardwareVerticalFader(
  value: Float,
  minValue: Float,
  maxValue: Float,
  onValueChange: (Float) -> Unit,
  topReadout: String,
  bottomLabel: String,
  modifier: Modifier = Modifier,
  accentColor: Color = LimeGlow,
  testTag: String = "",
) {
  var trackHeightPx by remember { mutableFloatStateOf(1f) }
  val normalized = ((value - minValue) / (maxValue - minValue)).coerceIn(0f, 1f)

  fun yToValue(yPx: Float): Float {
    val capMargin = trackHeightPx * 0.08f
    val usable = (trackHeightPx - 2 * capMargin).coerceAtLeast(1f)
    val frac = 1f - ((yPx - capMargin) / usable).coerceIn(0f, 1f)
    return minValue + frac * (maxValue - minValue)
  }

  Column(
    modifier = modifier.fillMaxHeight().then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = topReadout,
      style = MaterialTheme.typography.labelMedium,
      fontSize = 12.sp,
      color = if (kotlin.math.abs(value) > 0.05f) TextPrimary else TextSecondary,
      textAlign = TextAlign.Center,
      maxLines = 1,
    )

    Box(
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          .padding(vertical = 4.dp)
          .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
          .pointerInput(minValue, maxValue) {
            detectTapGestures { offset -> onValueChange(yToValue(offset.y)) }
          }
          .pointerInput(minValue, maxValue) {
            detectDragGestures { change, _ ->
              change.consume()
              onValueChange(yToValue(change.position.y))
            }
          },
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val centerX = size.width / 2f
        val trackW = 5.dp.toPx()
        val capH = 18.dp.toPx()
        val capW = (size.width * 0.72f).coerceIn(22.dp.toPx(), 32.dp.toPx())
        val topY = capH / 2f
        val bottomY = size.height - capH / 2f
        val usableH = (bottomY - topY).coerceAtLeast(1f)
        val thumbY = bottomY - normalized * usableH

        // Recessed dark track
        drawRoundRect(
          color = Color(0xFF040607),
          topLeft = Offset(centerX - trackW / 2f, topY - 4.dp.toPx()),
          size = Size(trackW, usableH + 8.dp.toPx()),
          cornerRadius = CornerRadius(trackW / 2f),
        )

        // Bright lime fill from bottom up to thumb (matching reference screenshot!)
        if (normalized > 0.01f) {
          drawRoundRect(
            color = accentColor.copy(alpha = 0.28f),
            topLeft = Offset(centerX - trackW * 0.8f, thumbY),
            size = Size(trackW * 1.6f, bottomY - thumbY + 3.dp.toPx()),
            cornerRadius = CornerRadius(trackW),
          )
          drawRoundRect(
            color = accentColor,
            topLeft = Offset(centerX - trackW / 2f, thumbY),
            size = Size(trackW, bottomY - thumbY + 2.dp.toPx()),
            cornerRadius = CornerRadius(trackW / 2f),
          )
        }

        // 3D Metallic Fader Cap
        val capTopLeft = Offset(centerX - capW / 2f, thumbY - capH / 2f)
        // Drop shadow
        drawRoundRect(
          color = Color.Black.copy(alpha = 0.65f),
          topLeft = capTopLeft + Offset(0f, 3.dp.toPx()),
          size = Size(capW, capH),
          cornerRadius = CornerRadius(3.dp.toPx()),
        )
        // Cap body gradient
        drawRoundRect(
          brush =
            Brush.verticalGradient(
              colors = listOf(FaderCapTop, FaderCapBottom),
              startY = capTopLeft.y,
              endY = capTopLeft.y + capH,
            ),
          topLeft = capTopLeft,
          size = Size(capW, capH),
          cornerRadius = CornerRadius(3.dp.toPx()),
        )
        // Bevel rim
        drawRoundRect(
          color = BevelBorderLight.copy(alpha = 0.6f),
          topLeft = capTopLeft,
          size = Size(capW, capH),
          cornerRadius = CornerRadius(3.dp.toPx()),
          style = Stroke(width = 1.dp.toPx()),
        )
        // Glowing center indicator slit on fader cap
        val slitMargin = 4.dp.toPx()
        drawLine(
          color = accentColor,
          start = Offset(capTopLeft.x + slitMargin, thumbY),
          end = Offset(capTopLeft.x + capW - slitMargin, thumbY),
          strokeWidth = 2.4.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
    }

    Text(
      text = bottomLabel,
      style = MaterialTheme.typography.labelMedium,
      fontSize = 11.sp,
      color = TextPrimary,
      textAlign = TextAlign.Center,
      maxLines = 1,
    )
  }
}

/**
 * Interactive hardware rotary knob for Effect / Crossover / Q controls.
 */
@Composable
fun HardwareRotaryKnob(
  label: String,
  valueText: String,
  normalizedValue: Float,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = LimeGlow,
) {
  val clamped = normalizedValue.coerceIn(0f, 1f)
  Column(
    modifier = modifier.padding(4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = TextSecondary,
      maxLines = 1,
    )
    Spacer(Modifier.height(4.dp))
    Box(
      modifier =
        Modifier.size(72.dp)
          .pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
              change.consume()
              val delta = (-dragAmount.y + dragAmount.x) / 180f
              onValueChange((clamped + delta).coerceIn(0f, 1f))
            }
          }
          .pointerInput(Unit) {
            detectTapGestures { pos ->
              val dx = pos.x - size.width / 2f
              val dy = pos.y - size.height / 2f
              var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
              // Map 135 deg (min) clockwise through top to 405 deg (max)
              if (angle < 90f) angle += 360f
              val frac = ((angle - 135f) / 270f).coerceIn(0f, 1f)
              onValueChange(frac)
            }
          },
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeW = 4.dp.toPx()
        val pad = strokeW + 4.dp.toPx()
        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
        val topLeft = Offset(pad, pad)

        // Background track arc (270 degrees starting at 135 deg)
        drawArc(
          color = Color(0xFF1E2628),
          startAngle = 135f,
          sweepAngle = 270f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )
        // Active arc
        drawArc(
          color = accentColor,
          startAngle = 135f,
          sweepAngle = 270f * clamped,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )

        // Metallic inner dial
        val dialR = (size.minDimension / 2f) - 10.dp.toPx()
        drawCircle(
          brush = Brush.verticalGradient(listOf(Color(0xFF394144), Color(0xFF181D1F))),
          radius = dialR,
        )
        drawCircle(
          color = BevelBorderLight.copy(alpha = 0.5f),
          radius = dialR,
          style = Stroke(1.dp.toPx()),
        )

        // Indicator needle dot
        val angleRad = Math.toRadians((135f + 270f * clamped).toDouble())
        val dotR = dialR * 0.68f
        val dotOffset =
          Offset(
            center.x + (cos(angleRad) * dotR).toFloat(),
            center.y + (sin(angleRad) * dotR).toFloat(),
          )
        drawCircle(color = accentColor, radius = 3.dp.toPx(), center = dotOffset)
      }
    }
    Spacer(Modifier.height(2.dp))
    Text(
      text = valueText,
      fontFamily = ShareTechMonoFamily,
      fontSize = 12.sp,
      color = accentColor,
    )
  }
}

fun formatSignedDb(db: Float): String {
  val rounded = db.roundToInt()
  return rounded.toString()
}
