package com.auria.music.domain.model

/** One equalizer band. [level] is in millibels (100 = 1 dB). */
data class EqBand(
    val centerFreqHz: Int,
    val level: Int,
)

/**
 * Current audio-effect settings plus what this device supports. The effects come from Android's
 * built-in audio framework, so the available bands and presets differ between devices.
 */
data class EqualizerState(
    /** False until the player's audio session exists, or when the device has no equalizer. */
    val available: Boolean = false,
    val enabled: Boolean = false,
    val bands: List<EqBand> = emptyList(),
    val minLevel: Int = -1500,
    val maxLevel: Int = 1500,
    val presets: List<String> = emptyList(),
    /** Index into [presets], or -1 when the bands were adjusted by hand. */
    val preset: Int = -1,
    val bassSupported: Boolean = false,
    /** 0..1000 */
    val bassStrength: Int = 0,
    val virtualizerSupported: Boolean = false,
    /** 0..1000 */
    val virtualizerStrength: Int = 0,
    val loudnessSupported: Boolean = false,
    /** Extra gain in millibels, 0..[MAX_LOUDNESS_GAIN]. */
    val loudnessGain: Int = 0,
) {
    companion object {
        const val MAX_LOUDNESS_GAIN = 1000
    }
}
