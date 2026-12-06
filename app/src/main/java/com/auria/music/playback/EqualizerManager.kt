package com.auria.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.auria.music.domain.model.EqBand
import com.auria.music.domain.model.EqualizerState
import com.auria.music.domain.playback.AudioEffectsController
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Audio effects for the app's own player, built on Android's android.media.audiofx classes.
 *
 * [PlaybackService] calls [attach] with the ExoPlayer audio session id, so the effects process
 * exactly what Auria plays. The user's choices are kept in [settings] and saved to DataStore, and
 * are re-applied whenever the session changes. Everything runs on the main thread.
 *
 * Every effect is created inside try/catch: devices differ, and an effect that is missing or fails
 * simply shows as unsupported instead of crashing playback.
 */
@Singleton
class EqualizerManager @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : AudioEffectsController {

    private data class Settings(
        val enabled: Boolean = false,
        val preset: Int = -1,
        val bandLevels: List<Int> = emptyList(),
        val bass: Int = 0,
        val virtualizer: Int = 0,
        val loudness: Int = 0,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(EqualizerState())
    override val state: StateFlow<EqualizerState> = _state.asStateFlow()

    private var settings = Settings()
    private var settingsLoaded = false
    private var sessionId = 0

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var saveJob: Job? = null

    init {
        scope.launch {
            settings = loadSettings()
            settingsLoaded = true
            if (sessionId > 0) attach(sessionId)
        }
    }

    // ---- called by PlaybackService ----

    /** Connects the effects to the player's audio session. Session 0 is the global mix and is never touched. */
    fun attach(audioSessionId: Int) {
        sessionId = audioSessionId
        releaseEffects()
        if (audioSessionId <= 0 || !settingsLoaded) return

        equalizer = create { Equalizer(0, audioSessionId) }
        bassBoost = create { BassBoost(0, audioSessionId) }
        virtualizer = create { Virtualizer(0, audioSessionId) }
        loudnessEnhancer = create { LoudnessEnhancer(audioSessionId) }
        applySettings()
    }

    fun release() {
        releaseEffects()
        sessionId = 0
        _state.value = _state.value.copy(available = false)
    }

    // ---- AudioEffectsController ----

    override fun setEnabled(enabled: Boolean) {
        settings = settings.copy(enabled = enabled)
        applyEnabledFlags()
        publish()
        scheduleSave()
    }

    override fun setBandLevel(band: Int, level: Int) {
        val eq = equalizer ?: return
        guard {
            val range = eq.bandLevelRange
            eq.setBandLevel(band.toShort(), level.coerceIn(range[0].toInt(), range[1].toInt()).toShort())
        }
        settings = settings.copy(preset = -1, bandLevels = readBandLevels())
        publish()
        scheduleSave()
    }

    override fun selectPreset(index: Int) {
        val eq = equalizer ?: return
        if (index !in 0 until eq.numberOfPresets.toInt()) return
        guard { eq.usePreset(index.toShort()) }
        settings = settings.copy(preset = index, bandLevels = readBandLevels())
        publish()
        scheduleSave()
    }

    override fun setBassStrength(strength: Int) {
        settings = settings.copy(bass = strength.coerceIn(0, 1000))
        applyBass()
        publish()
        scheduleSave()
    }

    override fun setVirtualizerStrength(strength: Int) {
        settings = settings.copy(virtualizer = strength.coerceIn(0, 1000))
        applyVirtualizer()
        publish()
        scheduleSave()
    }

    override fun setLoudnessGain(gain: Int) {
        settings = settings.copy(loudness = gain.coerceIn(0, EqualizerState.MAX_LOUDNESS_GAIN))
        applyLoudness()
        publish()
        scheduleSave()
    }

    override fun reset() {
        val eq = equalizer
        guard { if (eq != null) for (band in 0 until eq.numberOfBands.toInt()) eq.setBandLevel(band.toShort(), 0) }
        settings = settings.copy(
            preset = -1,
            bandLevels = readBandLevels(),
            bass = 0,
            virtualizer = 0,
            loudness = 0,
        )
        applyBass()
        applyVirtualizer()
        applyLoudness()
        publish()
        scheduleSave()
    }

    // ---- applying settings to the effects ----

    private fun applySettings() {
        val eq = equalizer
        if (eq != null) {
            guard {
                if (settings.preset in 0 until eq.numberOfPresets.toInt()) {
                    eq.usePreset(settings.preset.toShort())
                } else if (settings.bandLevels.size == eq.numberOfBands.toInt()) {
                    val range = eq.bandLevelRange
                    settings.bandLevels.forEachIndexed { band, level ->
                        eq.setBandLevel(band.toShort(), level.coerceIn(range[0].toInt(), range[1].toInt()).toShort())
                    }
                }
            }
            settings = settings.copy(bandLevels = readBandLevels())
        }
        applyBass()
        applyVirtualizer()
        applyLoudness()
        applyEnabledFlags()
        publish()
    }

    private fun applyEnabledFlags() {
        guard { equalizer?.enabled = settings.enabled }
        applyBass()
        applyVirtualizer()
        applyLoudness()
    }

    private fun applyBass() {
        val effect = bassBoost ?: return
        guard {
            if (effect.strengthSupported) effect.setStrength(settings.bass.toShort())
            effect.enabled = settings.enabled && settings.bass > 0
        }
    }

    private fun applyVirtualizer() {
        val effect = virtualizer ?: return
        guard {
            if (effect.strengthSupported) effect.setStrength(settings.virtualizer.toShort())
            effect.enabled = settings.enabled && settings.virtualizer > 0
        }
    }

    private fun applyLoudness() {
        val effect = loudnessEnhancer ?: return
        guard {
            effect.setTargetGain(settings.loudness)
            effect.enabled = settings.enabled && settings.loudness > 0
        }
    }

    private fun readBandLevels(): List<Int> {
        val eq = equalizer ?: return settings.bandLevels
        return try {
            List(eq.numberOfBands.toInt()) { eq.getBandLevel(it.toShort()).toInt() }
        } catch (e: Exception) {
            settings.bandLevels
        }
    }

    private fun publish() {
        val eq = equalizer
        if (eq == null) {
            _state.value = EqualizerState(available = false, enabled = settings.enabled)
            return
        }
        _state.value = try {
            val range = eq.bandLevelRange
            val levels = readBandLevels()
            EqualizerState(
                available = true,
                enabled = settings.enabled,
                bands = List(eq.numberOfBands.toInt()) { band ->
                    EqBand(
                        centerFreqHz = eq.getCenterFreq(band.toShort()) / 1000,
                        level = levels.getOrElse(band) { 0 },
                    )
                },
                minLevel = range[0].toInt(),
                maxLevel = range[1].toInt(),
                presets = List(eq.numberOfPresets.toInt()) { eq.getPresetName(it.toShort()) },
                preset = settings.preset,
                bassSupported = bassBoost?.strengthSupported == true,
                bassStrength = settings.bass,
                virtualizerSupported = virtualizer?.strengthSupported == true,
                virtualizerStrength = settings.virtualizer,
                loudnessSupported = loudnessEnhancer != null,
                loudnessGain = settings.loudness,
            )
        } catch (e: Exception) {
            EqualizerState(available = false, enabled = settings.enabled)
        }
    }

    private fun releaseEffects() {
        equalizer?.let { guard { it.release() } }
        bassBoost?.let { guard { it.release() } }
        virtualizer?.let { guard { it.release() } }
        loudnessEnhancer?.let { guard { it.release() } }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
    }

    private inline fun <T> create(factory: () -> T): T? = try {
        factory()
    } catch (e: Exception) {
        null // not supported on this device, or the session is not valid right now
    }

    /** Effect calls can throw when an effect was released or is unsupported; that must not crash playback. */
    private inline fun guard(block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            // Ignored on purpose: the effect is simply not applied.
        }
    }

    // ---- persistence ----

    /** Slider drags change values many times a second, so saving waits until they settle. */
    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(SAVE_DELAY_MS)
            val current = settings
            dataStore.edit { prefs ->
                prefs[ENABLED] = current.enabled
                prefs[PRESET] = current.preset
                prefs[LEVELS] = current.bandLevels.joinToString(",")
                prefs[BASS] = current.bass
                prefs[VIRTUALIZER] = current.virtualizer
                prefs[LOUDNESS] = current.loudness
            }
        }
    }

    private suspend fun loadSettings(): Settings {
        val prefs = dataStore.data
            .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
            .first()
        return Settings(
            enabled = prefs[ENABLED] ?: false,
            preset = prefs[PRESET] ?: -1,
            bandLevels = prefs[LEVELS].orEmpty().split(",").mapNotNull { it.toIntOrNull() },
            bass = prefs[BASS] ?: 0,
            virtualizer = prefs[VIRTUALIZER] ?: 0,
            loudness = prefs[LOUDNESS] ?: 0,
        )
    }

    private companion object {
        const val SAVE_DELAY_MS = 400L
        val ENABLED = booleanPreferencesKey("fx_enabled")
        val PRESET = intPreferencesKey("fx_preset")
        val LEVELS = stringPreferencesKey("fx_band_levels")
        val BASS = intPreferencesKey("fx_bass")
        val VIRTUALIZER = intPreferencesKey("fx_virtualizer")
        val LOUDNESS = intPreferencesKey("fx_loudness")
    }
}
