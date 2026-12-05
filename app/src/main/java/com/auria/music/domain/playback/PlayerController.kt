package com.auria.music.domain.playback

import com.auria.music.domain.model.PlaybackError
import com.auria.music.domain.model.PlaybackState
import com.auria.music.domain.model.Track
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The single entry point the UI uses to control playback. The implementation
 * (Media3PlayerController) talks to the background PlaybackService, which owns the real player.
 *
 * All functions must be called on the main thread.
 */
interface PlayerController {
    val state: StateFlow<PlaybackState>

    /** Current playback position in milliseconds. Updated several times per second while playing. */
    val positionMs: StateFlow<Long>

    /** One-off playback failures (network, unsupported format) for the UI to report. */
    val errors: SharedFlow<PlaybackError>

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
