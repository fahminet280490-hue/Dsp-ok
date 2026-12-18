package com.example.dsp

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.dspDataStore: DataStore<Preferences> by preferencesDataStore(name = "dsp_station_prefs")

class DspPreferencesRepository(private val context: Context) {

  private val stateKey = stringPreferencesKey("dsp_state_json")

  suspend fun loadState(): DspState {
    val prefs = context.dspDataStore.data.first()
    val raw = prefs[stateKey] ?: return DspState()
    return decodeState(raw) ?: DspState()
  }

  suspend fun saveState(state: DspState) {
    val json = encodeState(state)
    context.dspDataStore.edit { prefs -> prefs[stateKey] = json }
  }

  private fun encodeState(state: DspState): String {
    val root = JSONObject()
    root.put("activePresetName", state.activePresetName)
    root.put("activeQuickSlot", state.activeQuickSlot ?: JSONObject.NULL)
    root.put("masterVolume", state.masterVolume.toDouble())
    root.put("masterMuted", state.masterMuted)

    val eqArr = JSONArray()
    state.eqBandsDb.forEach { eqArr.put(it.toDouble()) }
    root.put("eqBandsDb", eqArr)

    val userSlotsObj = JSONObject()
    state.savedUserSlots.forEach { (slot, bands) ->
      val arr = JSONArray()
      bands.forEach { arr.put(it.toDouble()) }
      userSlotsObj.put(slot, arr)
    }
    root.put("savedUserSlots", userSlotsObj)

    val chObj = JSONObject()
    state.channels.forEach { (ch, cfg) ->
      val o = JSONObject()
      o.put("delayMs", cfg.delayMs.toDouble())
      o.put("gainDb", cfg.gainDb.toDouble())
      o.put("muted", cfg.muted)
      o.put("phaseInverted", cfg.phaseInverted)
      chObj.put(ch.name, o)
    }
    root.put("channels", chObj)

    val xoverObj = JSONObject()
    state.crossovers.forEach { (grp, cfg) ->
      val o = JSONObject()
      o.put("hpfFreqHz", cfg.hpfFreqHz.toDouble())
      o.put("hpfSlope", cfg.hpfSlope.name)
      o.put("lpfFreqHz", cfg.lpfFreqHz.toDouble())
      o.put("lpfSlope", cfg.lpfSlope.name)
      xoverObj.put(grp.name, o)
    }
    root.put("crossovers", xoverObj)

    val fxObj = JSONObject()
    fxObj.put("bassBoost", state.effects.bassBoost.toDouble())
    fxObj.put("virtualizer", state.effects.virtualizer.toDouble())
    fxObj.put("reverbType", state.effects.reverbType.name)
    fxObj.put("tubeWarmth", state.effects.tubeWarmth.toDouble())
    fxObj.put("compressor", state.effects.compressor.toDouble())
    root.put("effects", fxObj)

    val tuneObj = JSONObject()
    tuneObj.put("qFactor", state.tuning.qFactor.toDouble())
    tuneObj.put("loudnessEnabled", state.tuning.loudnessEnabled)
    tuneObj.put("limiterEnabled", state.tuning.limiterEnabled)
    tuneObj.put("globalSessionEnabled", state.tuning.globalSessionEnabled)
    tuneObj.put("testSignal", state.tuning.testSignal.name)
    root.put("tuning", tuneObj)

    return root.toString()
  }

  private fun decodeState(raw: String): DspState? {
    return runCatching {
        val root = JSONObject(raw)
        val defaults = DspState()

        val eqArr = root.optJSONArray("eqBandsDb")
        val eqBands =
          if (eqArr != null && eqArr.length() == 15) {
            List(15) { i -> eqArr.optDouble(i, 0.0).toFloat() }
          } else {
            defaults.eqBandsDb
          }

        val userSlots = mutableMapOf<String, List<Float>>()
        val userObj = root.optJSONObject("savedUserSlots")
        if (userObj != null) {
          userObj.keys().forEach { key ->
            val arr = userObj.optJSONArray(key)
            if (arr != null && arr.length() == 15) {
              userSlots[key] = List(15) { i -> arr.optDouble(i, 0.0).toFloat() }
            }
          }
        }

        val chMap = defaults.channels.toMutableMap()
        val chObj = root.optJSONObject("channels")
        if (chObj != null) {
          SpeakerChannel.entries.forEach { ch ->
            val o = chObj.optJSONObject(ch.name)
            if (o != null) {
              chMap[ch] =
                ChannelConfig(
                  delayMs = o.optDouble("delayMs", 0.0).toFloat(),
                  gainDb = o.optDouble("gainDb", 0.0).toFloat(),
                  muted = o.optBoolean("muted", false),
                  phaseInverted = o.optBoolean("phaseInverted", false),
                )
            }
          }
        }

        val xoverMap = defaults.crossovers.toMutableMap()
        val xObj = root.optJSONObject("crossovers")
        if (xObj != null) {
          CrossoverGroup.entries.forEach { grp ->
            val o = xObj.optJSONObject(grp.name)
            if (o != null) {
              xoverMap[grp] =
                CrossoverConfig(
                  hpfFreqHz = o.optDouble("hpfFreqHz", 20.0).toFloat(),
                  hpfSlope =
                    runCatching { FilterSlope.valueOf(o.optString("hpfSlope")) }
                      .getOrDefault(FilterSlope.BYPASS),
                  lpfFreqHz = o.optDouble("lpfFreqHz", 20000.0).toFloat(),
                  lpfSlope =
                    runCatching { FilterSlope.valueOf(o.optString("lpfSlope")) }
                      .getOrDefault(FilterSlope.BYPASS),
                )
            }
          }
        }

        val fxObj = root.optJSONObject("effects")
        val effects =
          if (fxObj != null) {
            EffectConfig(
              bassBoost = fxObj.optDouble("bassBoost", 0.25).toFloat(),
              virtualizer = fxObj.optDouble("virtualizer", 0.20).toFloat(),
              reverbType =
                runCatching { ReverbType.valueOf(fxObj.optString("reverbType")) }
                  .getOrDefault(ReverbType.NONE),
              tubeWarmth = fxObj.optDouble("tubeWarmth", 0.15).toFloat(),
              compressor = fxObj.optDouble("compressor", 0.10).toFloat(),
            )
          } else {
            defaults.effects
          }

        val tuneObj = root.optJSONObject("tuning")
        val tuning =
          if (tuneObj != null) {
            TuningConfig(
              qFactor = tuneObj.optDouble("qFactor", 1.4).toFloat(),
              loudnessEnabled = tuneObj.optBoolean("loudnessEnabled", false),
              limiterEnabled = tuneObj.optBoolean("limiterEnabled", true),
              globalSessionEnabled = tuneObj.optBoolean("globalSessionEnabled", false),
              testSignal =
                runCatching { TestSignalType.valueOf(tuneObj.optString("testSignal")) }
                  .getOrDefault(TestSignalType.GROOVE_LOOP),
            )
          } else {
            defaults.tuning
          }

        val quickSlotRaw = root.optString("activeQuickSlot", "")
        defaults.copy(
          activePresetName = root.optString("activePresetName", "CUSTOM"),
          activeQuickSlot = quickSlotRaw.takeIf { it.isNotBlank() && it != "null" },
          masterVolume = root.optDouble("masterVolume", 0.80).toFloat(),
          masterMuted = root.optBoolean("masterMuted", false),
          eqBandsDb = eqBands,
          savedUserSlots = userSlots,
          channels = chMap,
          crossovers = xoverMap,
          effects = effects,
          tuning = tuning,
        )
      }
      .getOrNull()
  }
}
