package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dsp.AudioTelemetry
import com.example.dsp.ChannelConfig
import com.example.dsp.DspMath
import com.example.dsp.DspState
import com.example.dsp.SpeakerChannel
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.BevelBorderLight
import com.example.ui.theme.ButtonDarkBottom
import com.example.ui.theme.ButtonDarkTop
import com.example.ui.theme.ButtonFaceBottom
import com.example.ui.theme.ButtonFaceTop
import com.example.ui.theme.ClipRed
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GridLineMajor
import com.example.ui.theme.LimeGlow
import com.example.ui.theme.PanelDark
import com.example.ui.theme.PanelRecessed
import com.example.ui.theme.ShareTechMonoFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DelayScreen(
  state: DspState,
  onDelayChange: (SpeakerChannel, Float) -> Unit,
  onTogglePhase: (SpeakerChannel) -> Unit,
  onToggleMute: (SpeakerChannel) -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
    val isWide = maxWidth >= 600.dp
    if (isWide) {
      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CabinStageRadar(
          channels = state.channels,
          modifier = Modifier.weight(0.38f).fillMaxHeight(),
        )
        DelayChannelList(
          channels = state.channels,
          onDelayChange = onDelayChange,
          onTogglePhase = onTogglePhase,
          onToggleMute = onToggleMute,
          scrollable = true,
          modifier = Modifier.weight(0.62f).fillMaxHeight(),
        )
      }
    } else {
      Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        CabinStageRadar(
          channels = state.channels,
          modifier = Modifier.fillMaxWidth().height(190.dp),
        )
        DelayChannelList(
          channels = state.channels,
          onDelayChange = onDelayChange,
          onTogglePhase = onTogglePhase,
          onToggleMute = onToggleMute,
          scrollable = false,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@Composable
private fun CabinStageRadar(
  channels: Map<SpeakerChannel, ChannelConfig>,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(6.dp))
        .background(PanelDark)
        .border(1.5.dp, BevelBorderLight.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
        .padding(10.dp)
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Text(
        text = "TIME ALIGNMENT STAGE",
        style = MaterialTheme.typography.labelSmall,
        color = CyanAccent,
        letterSpacing = 1.sp,
      )
      Spacer(Modifier.height(4.dp))
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          val cx = w * 0.5f
          val cy = h * 0.45f

          // Cabin outline
          drawRoundRect(
            color = GridLineMajor,
            topLeft = Offset(w * 0.14f, h * 0.08f),
            size = Size(w * 0.72f, h * 0.84f),
            cornerRadius = CornerRadius(22.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx()),
          )

          // Sweet-spot listening crosshair
          drawCircle(
            color = CyanAccent.copy(alpha = 0.25f),
            radius = 18.dp.toPx(),
            center = Offset(cx, cy),
            style = Stroke(1.2.dp.toPx()),
          )
          drawCircle(color = CyanAccent, radius = 4.dp.toPx(), center = Offset(cx, cy))

          val positions =
            mapOf(
              SpeakerChannel.FL to Offset(w * 0.20f, h * 0.18f),
              SpeakerChannel.FR to Offset(w * 0.80f, h * 0.18f),
              SpeakerChannel.RL to Offset(w * 0.20f, h * 0.74f),
              SpeakerChannel.RR to Offset(w * 0.80f, h * 0.74f),
              SpeakerChannel.SUB to Offset(w * 0.50f, h * 0.86f),
            )

          positions.forEach { (ch, pos) ->
            val cfg = channels[ch] ?: ChannelConfig()
            val ringColor =
              when {
                cfg.muted -> Color(0xFF444A4D)
                ch == SpeakerChannel.SUB -> AlertAmber
                else -> LimeGlow
              }
            if (!cfg.muted) {
              val waveRadius = (12f + cfg.delayMs * 2.1f).dp.toPx().coerceAtMost(w * 0.28f)
              drawCircle(
                color = ringColor.copy(alpha = 0.28f),
                radius = waveRadius,
                center = pos,
                style = Stroke(1.2.dp.toPx()),
              )
              drawLine(
                color = ringColor.copy(alpha = 0.22f),
                start = pos,
                end = Offset(cx, cy),
                strokeWidth = 1.dp.toPx(),
              )
            }
            drawCircle(color = ringColor, radius = 6.dp.toPx(), center = pos)
          }
        }

        // Corner text badges
        val fl = channels[SpeakerChannel.FL] ?: ChannelConfig()
        val fr = channels[SpeakerChannel.FR] ?: ChannelConfig()
        val rl = channels[SpeakerChannel.RL] ?: ChannelConfig()
        val rr = channels[SpeakerChannel.RR] ?: ChannelConfig()
        val sub = channels[SpeakerChannel.SUB] ?: ChannelConfig()

        Text(
          text = "FL ${String.format(Locale.US, "%.1f", fl.delayMs)}ms",
          style = MaterialTheme.typography.labelSmall,
          color = LimeGlow,
          modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
        )
        Text(
          text = "FR ${String.format(Locale.US, "%.1f", fr.delayMs)}ms",
          style = MaterialTheme.typography.labelSmall,
          color = LimeGlow,
          modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
        )
        Text(
          text = "RL ${String.format(Locale.US, "%.1f", rl.delayMs)}ms",
          style = MaterialTheme.typography.labelSmall,
          color = CyanAccent,
          modifier = Modifier.align(Alignment.BottomStart).padding(4.dp),
        )
        Text(
          text = "SUB ${String.format(Locale.US, "%.1f", sub.delayMs)}ms",
          style = MaterialTheme.typography.labelSmall,
          color = AlertAmber,
          modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp),
        )
        Text(
          text = "RR ${String.format(Locale.US, "%.1f", rr.delayMs)}ms",
          style = MaterialTheme.typography.labelSmall,
          color = CyanAccent,
          modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
        )
      }
    }
  }
}

@Composable
private fun DelayChannelList(
  channels: Map<SpeakerChannel, ChannelConfig>,
  onDelayChange: (SpeakerChannel, Float) -> Unit,
  onTogglePhase: (SpeakerChannel) -> Unit,
  onToggleMute: (SpeakerChannel) -> Unit,
  scrollable: Boolean,
  modifier: Modifier = Modifier,
) {
  val scrollMod = if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(6.dp))
        .background(PanelRecessed)
        .border(1.dp, BevelBorderLight.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
        .padding(8.dp)
        .then(scrollMod),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    SpeakerChannel.entries.forEach { channel ->
      val cfg = channels[channel] ?: ChannelConfig()
      val cm = DspMath.delayMsToCm(cfg.delayMs)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(PanelDark)
            .border(1.dp, GridLineMajor, RoundedCornerShape(5.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Column(modifier = Modifier.width(44.dp)) {
          Text(
            text = channel.code,
            style = MaterialTheme.typography.labelLarge,
            color = if (cfg.muted) TextSecondary else LimeGlow,
          )
          Text(
            text = "${cm.roundToInt()} cm",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }

        // -0.1 ms Stepper
        Box(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .size(32.dp)
              .clip(CircleShape)
              .background(Brush.verticalGradient(listOf(ButtonDarkTop, ButtonDarkBottom)))
              .border(1.dp, BevelBorderLight.copy(alpha = 0.4f), CircleShape)
              .clickable { onDelayChange(channel, cfg.delayMs - 0.1f) }
              .testTag("delay_dec_${channel.code.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Remove,
            contentDescription = "Decrease ${channel.fullName} delay",
            tint = TextPrimary,
            modifier = Modifier.size(16.dp),
          )
        }

        Slider(
          value = cfg.delayMs,
          onValueChange = { onDelayChange(channel, it) },
          valueRange = 0f..20f,
          colors =
            SliderDefaults.colors(
              thumbColor = LimeGlow,
              activeTrackColor = LimeGlow,
              inactiveTrackColor = GridLineMajor,
            ),
          modifier = Modifier.weight(1f),
        )

        // +0.1 ms Stepper
        Box(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .size(32.dp)
              .clip(CircleShape)
              .background(Brush.verticalGradient(listOf(ButtonDarkTop, ButtonDarkBottom)))
              .border(1.dp, BevelBorderLight.copy(alpha = 0.4f), CircleShape)
              .clickable { onDelayChange(channel, cfg.delayMs + 0.1f) }
              .testTag("delay_inc_${channel.code.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Increase ${channel.fullName} delay",
            tint = TextPrimary,
            modifier = Modifier.size(16.dp),
          )
        }

        Text(
          text = String.format(Locale.US, "%4.1fms", cfg.delayMs),
          fontFamily = ShareTechMonoFamily,
          fontSize = 12.sp,
          color = CyanAccent,
          modifier = Modifier.width(50.dp),
        )

        // Phase 0°/180° toggle
        Box(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(4.dp))
              .background(
                if (cfg.phaseInverted) AlertAmber.copy(alpha = 0.25f) else Color(0xFF1A2123)
              )
              .border(
                1.dp,
                if (cfg.phaseInverted) AlertAmber else GridLineMajor,
                RoundedCornerShape(4.dp),
              )
              .clickable { onTogglePhase(channel) }
              .padding(horizontal = 7.dp, vertical = 5.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (cfg.phaseInverted) "180°" else "0°",
            style = MaterialTheme.typography.labelSmall,
            color = if (cfg.phaseInverted) AlertAmber else TextSecondary,
          )
        }

        // Channel Mute
        Box(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(4.dp))
              .background(if (cfg.muted) ClipRed.copy(alpha = 0.25f) else Color(0xFF1A2123))
              .border(1.dp, if (cfg.muted) ClipRed else GridLineMajor, RoundedCornerShape(4.dp))
              .clickable { onToggleMute(channel) }
              .padding(horizontal = 7.dp, vertical = 5.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (cfg.muted) "MUTE" else "ON",
            style = MaterialTheme.typography.labelSmall,
            color = if (cfg.muted) ClipRed else LimeGlow,
          )
        }
      }
    }
  }
}

@Composable
fun VolumeScreen(
  state: DspState,
  telemetry: AudioTelemetry,
  onMasterVolumeChange: (Float) -> Unit,
  onToggleMasterMute: () -> Unit,
  onChannelGainChange: (SpeakerChannel, Float) -> Unit,
  onToggleChannelMute: (SpeakerChannel) -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(
    modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
  ) {
    val isWide = maxWidth >= 560.dp
    val masterPanel: @Composable (Modifier) -> Unit = { panelMod ->
      Column(
        modifier =
          panelMod
            .clip(RoundedCornerShape(6.dp))
            .background(PanelDark)
            .border(1.5.dp, BevelBorderLight.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
      Text(
        text = "MASTER OUTPUT",
        style = MaterialTheme.typography.labelSmall,
        color = CyanAccent,
        letterSpacing = 1.sp,
      )

      Row(
        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HardwareVerticalFader(
          value = if (state.masterMuted) 0f else state.masterVolume * 100f,
          minValue = 0f,
          maxValue = 100f,
          onValueChange = { onMasterVolumeChange(it / 100f) },
          topReadout = if (state.masterMuted) "MUTE" else "${(state.masterVolume * 100).roundToInt()}%",
          bottomLabel = "MAIN",
          modifier = Modifier.width(64.dp).fillMaxHeight(),
          accentColor = CyanAccent,
          testTag = "master_volume_fader",
        )

        // Stereo Peak LED Meters
        StereoLedVuMeter(
          leftPeak = telemetry.leftPeak,
          rightPeak = telemetry.rightPeak,
          isPlaying = telemetry.isPlaying,
          modifier = Modifier.width(46.dp).fillMaxHeight().padding(vertical = 18.dp),
        )
      }

      Box(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(
              if (state.masterMuted) Brush.verticalGradient(listOf(ClipRed, Color(0xFF8A2222)))
              else Brush.verticalGradient(listOf(ButtonFaceTop, ButtonFaceBottom))
            )
            .border(1.dp, BevelBorderLight.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
            .clickable(onClick = onToggleMasterMute)
            .padding(vertical = 7.dp)
            .testTag("master_mute_button"),
        contentAlignment = Alignment.Center,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector =
              if (state.masterMuted) Icons.AutoMirrored.Filled.VolumeOff
              else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = "Master mute",
            tint = TextPrimary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = if (state.masterMuted) "UNMUTE" else "MUTE ALL",
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
          )
        }
      }
    }
    }

    val channelPanel: @Composable (Modifier) -> Unit = { panelMod ->
      // 5-Channel Trim Faders
      Column(
        modifier =
          panelMod
            .clip(RoundedCornerShape(6.dp))
            .background(PanelRecessed)
            .border(1.dp, BevelBorderLight.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(10.dp)
      ) {
      Text(
        text = "CHANNEL GAIN STAGING (-20 dB to +12 dB)",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        letterSpacing = 1.sp,
      )
      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        SpeakerChannel.entries.forEach { ch ->
          val cfg = state.channels[ch] ?: ChannelConfig()
          Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            HardwareVerticalFader(
              value = cfg.gainDb,
              minValue = -20f,
              maxValue = 12f,
              onValueChange = { onChannelGainChange(ch, it) },
              topReadout = String.format(Locale.US, "%+.1f", cfg.gainDb),
              bottomLabel = ch.code,
              accentColor = if (ch == SpeakerChannel.SUB) AlertAmber else LimeGlow,
              modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Box(
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(4.dp))
                  .background(if (cfg.muted) ClipRed.copy(alpha = 0.25f) else PanelDark)
                  .border(
                    1.dp,
                    if (cfg.muted) ClipRed else GridLineMajor,
                    RoundedCornerShape(4.dp),
                  )
                  .clickable { onToggleChannelMute(ch) }
                  .padding(horizontal = 10.dp, vertical = 4.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (cfg.muted) "MUTE" else "ACTIVE",
                style = MaterialTheme.typography.labelSmall,
                color = if (cfg.muted) ClipRed else LimeGlow,
              )
            }
          }
        }
      }
    }
    }

    if (isWide) {
      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        masterPanel(Modifier.width(172.dp).fillMaxHeight())
        channelPanel(Modifier.weight(1f).fillMaxHeight())
      }
    } else {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        masterPanel(Modifier.fillMaxWidth().weight(0.45f))
        channelPanel(Modifier.fillMaxWidth().weight(0.55f))
      }
    }
  }
}

@Composable
private fun StereoLedVuMeter(
  leftPeak: Float,
  rightPeak: Float,
  isPlaying: Boolean,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Canvas(modifier = Modifier.weight(1f).fillMaxWidth()) {
      val segCount = 16
      val gap = 2.dp.toPx()
      val segH = (size.height - (segCount - 1) * gap) / segCount
      val colW = (size.width - 6.dp.toPx()) / 2f

      fun drawColumn(xStart: Float, peak: Float) {
        for (i in 0 until segCount) {
          val levelThresh = (i + 1) / segCount.toFloat()
          val active = isPlaying && peak >= levelThresh * 0.85f
          val color =
            when {
              !active -> Color(0xFF1A2123)
              i >= segCount - 2 -> ClipRed
              i >= segCount - 5 -> AlertAmber
              i >= segCount - 9 -> LimeGlow
              else -> CyanAccent
            }
          val y = size.height - (i + 1) * segH - i * gap
          drawRoundRect(
            color = color,
            topLeft = Offset(xStart, y),
            size = Size(colW, segH),
            cornerRadius = CornerRadius(1.5.dp.toPx()),
          )
        }
      }

      drawColumn(0f, leftPeak)
      drawColumn(colW + 6.dp.toPx(), rightPeak)
    }
    Spacer(Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceAround,
    ) {
      Text("L", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      Text("R", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
  }
}
