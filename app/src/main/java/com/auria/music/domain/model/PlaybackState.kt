package com.auria.music.domain.model

enum class RepeatMode { Off, All, One }

/**
 * Everything the player UI needs except the playback position, which changes several times
 * a second and is exposed separately (PlayerController.positionMs) so that only the small
 * composables that show it recompose.
 */
data class PlaybackState(
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.Off,
    val speed: Float = 1f,
) {
    val currentTrack: Track? get() = queue.getOrNull(currentIndex)
}
