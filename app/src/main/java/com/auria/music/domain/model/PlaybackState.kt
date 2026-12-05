package com.auria.music.domain.model

enum class RepeatMode { Off, All, One }

/** Why playback failed, in terms the UI can explain to the user. */
enum class PlaybackError { Network, UnsupportedFormat, Unknown }

/**
 * Everything the player UI needs except the playback position, which changes several times
 * a second and is exposed separately (PlayerController.positionMs) so that only the small
 * composables that show it recompose.
 *
 * @property isPlaying true while the player is set to play (including while it buffers).
 * @property isBuffering true while playback is waiting for data.
 */
data class PlaybackState(
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.Off,
    val speed: Float = 1f,
) {
    val currentTrack: Track? get() = queue.getOrNull(currentIndex)
}
