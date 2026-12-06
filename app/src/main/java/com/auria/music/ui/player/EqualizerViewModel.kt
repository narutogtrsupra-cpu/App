package com.auria.music.ui.player

import androidx.lifecycle.ViewModel
import com.auria.music.domain.model.EqualizerState
import com.auria.music.domain.playback.AudioEffectsController
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val effects: AudioEffectsController,
) : ViewModel() {
    val state: StateFlow<EqualizerState> = effects.state

    fun setEnabled(enabled: Boolean) = effects.setEnabled(enabled)
    fun setBandLevel(band: Int, level: Int) = effects.setBandLevel(band, level)
    fun selectPreset(index: Int) = effects.selectPreset(index)
    fun setBass(strength: Int) = effects.setBassStrength(strength)
    fun setVirtualizer(strength: Int) = effects.setVirtualizerStrength(strength)
    fun setLoudness(gain: Int) = effects.setLoudnessGain(gain)
    fun reset() = effects.reset()
}
