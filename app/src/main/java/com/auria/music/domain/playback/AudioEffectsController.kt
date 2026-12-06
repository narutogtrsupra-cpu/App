package com.auria.music.domain.playback

import com.auria.music.domain.model.EqualizerState
import kotlinx.coroutines.flow.StateFlow

/** Equalizer, bass boost, surround and loudness boost for everything Auria plays itself. Main thread only. */
interface AudioEffectsController {
    val state: StateFlow<EqualizerState>

    fun setEnabled(enabled: Boolean)
    fun setBandLevel(band: Int, level: Int)
    fun selectPreset(index: Int)
    fun setBassStrength(strength: Int)
    fun setVirtualizerStrength(strength: Int)
    fun setLoudnessGain(gain: Int)

    /** Flat bands and all other effects off. The on/off switch is left as it is. */
    fun reset()
}
