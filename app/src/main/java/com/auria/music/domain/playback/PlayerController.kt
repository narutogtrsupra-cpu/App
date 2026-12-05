package com.auria.music.domain.playback

import com.auria.music.domain.model.PlaybackState
import com.auria.music.domain.model.Track
import kotlinx.coroutines.flow.StateFlow

/**
 * The single entry point the UI uses to control playback. Phase 7 ships a simulated
 * implementation (no audio) so the player UI can be built and tested; Phase 8 replaces it
 * with a Media3-backed implementation by changing one binding in PlayerModule.
 *
 * All functions must be called on the main thread.
 */
interface PlayerController {
    val state: StateFlow<PlaybackState>

    /** Current playback position in milliseconds. Updated several times per second while playing. */
    val positionMs: StateFlow<Long>

    /** Replaces the queue with [tracks] and starts playing the one at [startIndex]. */
    fun playQueue(tracks: List<Track>, startIndex: Int = 0)

    fun play()
    fun pause()
    fun togglePlayPause()
    fun next()
    fun previous()
    fun seekTo(positionMs: Long)
    fun skipToIndex(index: Int)
    fun removeFromQueue(index: Int)
    fun toggleShuffle()
    fun cycleRepeatMode()
    fun setSpeed(speed: Float)
}
