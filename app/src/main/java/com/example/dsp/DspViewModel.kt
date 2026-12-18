package com.example.dsp

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DspViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = DspPreferencesRepository(application.applicationContext)
  private val engine = AudioDspEngine(application.applicationContext)

  private val _state = MutableStateFlow(DspState())
  val state: StateFlow<DspState> = _state.asStateFlow()

  val telemetry: StateFlow<AudioTelemetry> = engine.telemetry

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  private var saveDebounceJob: Job? = null
  private var bannerJob: Job? = null

  init {
    viewModelScope.launch {
      val loaded = repository.loadState()
      _state.value = loaded
      engine.updateState(loaded)
    }
  }

  fun selectTab(tab: DspTab) {
    _state.update { it.copy(activeTab = tab) }
  }

  fun updateEqBand(index: Int, gainDb: Float) {
    if (index !in 0 until 15) return
    val snapped = kotlin.math.round(gainDb).coerceIn(DspConstants.EQ_MIN_DB, DspConstants.EQ_MAX_DB)
    mutateState { s ->
      val updated = s.eqBandsDb.toMutableList()
      updated[index] = snapped
      s.copy(eqBandsDb = updated, activePresetName = "CUSTOM", activeQuickSlot = null)
    }
  }

  fun cyclePreset(delta: Int) {
    mutateState { s ->
      val banks = DspConstants.PRESET_BANKS
      val curIdx = banks.indexOfFirst { it.first == s.activePresetName }.takeIf { it >= 0 } ?: 0
      val nextIdx = (curIdx + delta + banks.size) % banks.size
      val (name, bands) = banks[nextIdx]
      s.copy(eqBandsDb = bands, activePresetName = name, activeQuickSlot = null)
    }
  }

  fun applyQuickPreset(slot: String) {
    when (slot) {
      "P1" -> {
        mutateState {
          it.copy(
            eqBandsDb = DspConstants.QUICK_P1_BASS_PUNCH,
            activePresetName = "P1 BASS",
            activeQuickSlot = "P1",
          )
        }
        showBanner("Loaded Factory Preset P1: Bass Punch")
      }
      "P2" -> {
        mutateState {
          it.copy(
            eqBandsDb = DspConstants.QUICK_P2_VOCAL_STAGE,
            activePresetName = "P2 VOCAL",
            activeQuickSlot = "P2",
          )
        }
        showBanner("Loaded Factory Preset P2: Vocal Stage")
      }
      "P3" -> {
        mutateState {
          it.copy(
            eqBandsDb = DspConstants.QUICK_P3_LIVE_CLARITY,
            activePresetName = "P3 LIVE",
            activeQuickSlot = "P3",
          )
        }
        showBanner("Loaded Factory Preset P3: Live Clarity")
      }
      "U1",
      "U2",
      "U3" -> {
        val saved = _state.value.savedUserSlots[slot]
        if (saved != null) {
          mutateState {
            it.copy(eqBandsDb = saved, activePresetName = "USER $slot", activeQuickSlot = slot)
          }
          showBanner("Loaded User Memory $slot")
        } else {
          saveUserSlot(slot)
        }
      }
    }
  }

  fun saveUserSlot(slot: String) {
    mutateState { s ->
      val slots = s.savedUserSlots.toMutableMap()
      slots[slot] = s.eqBandsDb
      s.copy(savedUserSlots = slots, activePresetName = "USER $slot", activeQuickSlot = slot)
    }
    showBanner("Saved current EQ curve to $slot (Long-press anytime to overwrite)")
  }

  fun resetActiveTab() {
    mutateState { s ->
      when (s.activeTab) {
        DspTab.EQUALIZER ->
          s.copy(
            eqBandsDb = List(15) { 0f },
            activePresetName = "FLAT",
            activeQuickSlot = null,
          )
        DspTab.DELAY ->
          s.copy(
            channels =
              s.channels.mapValues { (_, cfg) ->
                cfg.copy(delayMs = 0f, phaseInverted = false)
              }
          )
        DspTab.VOLUME ->
          s.copy(
            masterVolume = 0.80f,
            masterMuted = false,
            channels = s.channels.mapValues { (_, cfg) -> cfg.copy(gainDb = 0f, muted = false) },
          )
        DspTab.EFFECT -> s.copy(effects = EffectConfig())
        DspTab.FREQUENCY ->
          s.copy(
            crossovers =
              CrossoverGroup.entries.associateWith { CrossoverConfig() }
          )
        DspTab.TUNING -> s.copy(tuning = TuningConfig())
      }
    }
    showBanner("Reset ${_state.value.activeTab.title} parameters to flat/default")
  }

  fun updateChannelDelay(channel: SpeakerChannel, delayMs: Float) {
    val clamped = ((delayMs * 10f).toInt() / 10f).coerceIn(0f, 20f)
    mutateState { s ->
      val chMap = s.channels.toMutableMap()
      val cur = chMap[channel] ?: ChannelConfig()
      chMap[channel] = cur.copy(delayMs = clamped)
      s.copy(channels = chMap)
    }
  }

  fun updateChannelGain(channel: SpeakerChannel, gainDb: Float) {
    val clamped = ((gainDb * 2f).toInt() / 2f).coerceIn(-20f, 12f)
    mutateState { s ->
      val chMap = s.channels.toMutableMap()
      val cur = chMap[channel] ?: ChannelConfig()
      chMap[channel] = cur.copy(gainDb = clamped)
      s.copy(channels = chMap)
    }
  }

  fun toggleChannelMute(channel: SpeakerChannel) {
    mutateState { s ->
      val chMap = s.channels.toMutableMap()
      val cur = chMap[channel] ?: ChannelConfig()
      chMap[channel] = cur.copy(muted = !cur.muted)
      s.copy(channels = chMap)
    }
  }

  fun toggleChannelPhase(channel: SpeakerChannel) {
    mutateState { s ->
      val chMap = s.channels.toMutableMap()
      val cur = chMap[channel] ?: ChannelConfig()
      chMap[channel] = cur.copy(phaseInverted = !cur.phaseInverted)
      s.copy(channels = chMap)
    }
  }

  fun setMasterVolume(vol: Float) {
    mutateState { it.copy(masterVolume = vol.coerceIn(0f, 1f), masterMuted = false) }
  }

  fun toggleMasterMute() {
    mutateState { it.copy(masterMuted = !it.masterMuted) }
  }

  fun updateEffects(transform: (EffectConfig) -> EffectConfig) {
    mutateState { s -> s.copy(effects = transform(s.effects)) }
  }

  fun selectCrossoverGroup(group: CrossoverGroup) {
    _state.update { it.copy(selectedCrossoverGroup = group) }
  }

  fun updateCrossover(group: CrossoverGroup, transform: (CrossoverConfig) -> CrossoverConfig) {
    mutateState { s ->
      val map = s.crossovers.toMutableMap()
      val cur = map[group] ?: CrossoverConfig()
      map[group] = transform(cur)
      s.copy(crossovers = map)
    }
  }

  fun updateTuning(transform: (TuningConfig) -> TuningConfig) {
    mutateState { s -> s.copy(tuning = transform(s.tuning)) }
  }

  fun togglePlayback() {
    engine.togglePlayback()
  }

  fun setAudioFile(uri: Uri?, displayName: String?) {
    engine.setAudioUri(uri, displayName)
    if (uri != null && !telemetry.value.isPlaying) {
      engine.startPlayback()
    }
  }

  private fun mutateState(transform: (DspState) -> DspState) {
    _state.update { current ->
      val next = transform(current)
      engine.updateState(next)
      scheduleSave(next)
      next
    }
  }

  private fun scheduleSave(stateToSave: DspState) {
    saveDebounceJob?.cancel()
    saveDebounceJob =
      viewModelScope.launch {
        delay(250)
        repository.saveState(stateToSave)
      }
  }

  private fun showBanner(message: String) {
    _statusBanner.value = message
    bannerJob?.cancel()
    bannerJob =
      viewModelScope.launch {
        delay(2400)
        _statusBanner.value = null
      }
  }

  override fun onCleared() {
    super.onCleared()
    engine.release()
  }
}
