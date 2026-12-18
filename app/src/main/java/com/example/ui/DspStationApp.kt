package com.example.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dsp.DspTab
import com.example.dsp.DspViewModel
import com.example.ui.theme.ChassisBottom
import com.example.ui.theme.ChassisMid
import com.example.ui.theme.ChassisTop
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.PanelDark
import com.example.ui.theme.TextPrimary

@Composable
fun DspStationApp(viewModel: DspViewModel = viewModel()) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
  val banner by viewModel.statusBanner.collectAsStateWithLifecycle()
  val context = LocalContext.current

  val audioPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      if (uri != null) {
        val displayName = resolveDisplayName(context, uri)
        viewModel.setAudioFile(uri, displayName)
      }
    }

  // Handle back press on secondary tabs by returning to Equalizer tab
  BackHandler(enabled = state.activeTab != DspTab.EQUALIZER) {
    viewModel.selectTab(DspTab.EQUALIZER)
  }

  Scaffold(
    containerColor = ChassisBottom,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Brush.verticalGradient(listOf(ChassisTop, ChassisMid, ChassisBottom)))
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(innerPadding)
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Top 6-Tab Hardware Strip
        HardwareTopTabBar(
          activeTab = state.activeTab,
          onSelectTab = viewModel::selectTab,
        )

        // Brand Subheader + Integrated Audio Transport
        HardwareBrandHeader(
          telemetry = telemetry,
          onTogglePlay = viewModel::togglePlayback,
          onPickAudioFile = { audioPickerLauncher.launch(arrayOf("audio/*")) },
        )

        // Active Tab Workspace
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          when (state.activeTab) {
            DspTab.EQUALIZER ->
              EqualizerScreen(
                state = state,
                onBandChanged = viewModel::updateEqBand,
              )
            DspTab.DELAY ->
              DelayScreen(
                state = state,
                onDelayChange = viewModel::updateChannelDelay,
                onTogglePhase = viewModel::toggleChannelPhase,
                onToggleMute = viewModel::toggleChannelMute,
              )
            DspTab.VOLUME ->
              VolumeScreen(
                state = state,
                telemetry = telemetry,
                onMasterVolumeChange = viewModel::setMasterVolume,
                onToggleMasterMute = viewModel::toggleMasterMute,
                onChannelGainChange = viewModel::updateChannelGain,
                onToggleChannelMute = viewModel::toggleChannelMute,
              )
            DspTab.EFFECT ->
              EffectScreen(
                state = state,
                onUpdateEffects = viewModel::updateEffects,
              )
            DspTab.FREQUENCY ->
              FrequencyScreen(
                state = state,
                onSelectGroup = viewModel::selectCrossoverGroup,
                onUpdateCrossover = viewModel::updateCrossover,
              )
            DspTab.TUNING ->
              TuningScreen(
                state = state,
                telemetry = telemetry,
                onUpdateTuning = viewModel::updateTuning,
                onPickAudioFile = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                onClearExternalAudio = { viewModel.setAudioFile(null, null) },
              )
          }
        }

        // Bottom Hardware Preset LCD & Control Deck
        HardwareBottomControlDeck(
          presetName = state.activePresetName,
          activeQuickSlot = state.activeQuickSlot,
          savedUserSlots = state.savedUserSlots.keys,
          onPrevPreset = { viewModel.cyclePreset(-1) },
          onNextPreset = { viewModel.cyclePreset(1) },
          onQuickSlotClick = viewModel::applyQuickPreset,
          onUserSlotLongPress = viewModel::saveUserSlot,
          onResetClick = viewModel::resetActiveTab,
        )
      }

      // Floating transient status banner (e.g. preset saved / reset confirmation)
      AnimatedVisibility(
        visible = banner != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 58.dp),
      ) {
        banner?.let { msg ->
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(6.dp))
                .background(PanelDark.copy(alpha = 0.94f))
                .border(1.dp, CyanAccent.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp)
          ) {
            Text(
              text = msg,
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
            )
          }
        }
      }
    }
  }
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
  runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
      cursor ->
      if (cursor.moveToFirst()) {
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0) return cursor.getString(idx)
      }
    }
  }
  return uri.lastPathSegment ?: "Audio Track"
}
