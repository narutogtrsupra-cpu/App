package com.auria.music.playback

import com.auria.music.domain.model.PlaybackState
import com.auria.music.domain.model.RepeatMode
import com.auria.music.domain.model.Track
import com.auria.music.domain.playback.PlayerController
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * TEMPORARY stand-in for the real audio engine. It keeps the queue, current track, play/pause
 * state, shuffle, repeat, speed and a ticking position in memory, and **produces no sound**.
 * It exists only so the Phase 7 player UI can be built and tested end to end.
 * Phase 8 replaces it with a Media3 implementation (see PlayerModule).
 */
@Singleton
class SimulatedPlayerController @Inject constructor() : PlayerController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    override val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private var ticker: Job? = null

    override fun playQueue(tracks: List<Track>, startIndex: Int) {
        if (tracks.isEmpty()) return
        _positionMs.value = 0L
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = startIndex.coerceIn(0, tracks.lastIndex),
                isPlaying = true,
            )
        }
        ensureTicker()
    }

    override fun play() {
        if (_state.value.currentTrack == null) return
        _state.update { it.copy(isPlaying = true) }
        ensureTicker()
    }

    override fun pause() {
        _state.update { it.copy(isPlaying = false) }
        ticker?.cancel()
        ticker = null
    }

    override fun togglePlayPause() {
        if (_state.value.isPlaying) pause() else play()
    }

    override fun next() {
        val target = nextIndex(_state.value) ?: return
        moveTo(target)
    }

    override fun previous() {
        val s = _state.value
        if (s.currentTrack == null) return
        when {
            // Like most players: a restart first, and only a quick second press goes back a track.
            _positionMs.value > RESTART_THRESHOLD_MS -> _positionMs.value = 0L
            s.currentIndex > 0 -> moveTo(s.currentIndex - 1)
            s.repeatMode == RepeatMode.All -> moveTo(s.queue.lastIndex)
            else -> _positionMs.value = 0L
        }
    }

    override fun seekTo(positionMs: Long) {
        val duration = _state.value.currentTrack?.durationMs ?: return
        // Unknown duration (0) means there is no upper bound to clamp to.
        _positionMs.value = positionMs.coerceIn(0L, if (duration > 0) duration else Long.MAX_VALUE)
    }

    override fun skipToIndex(index: Int) {
        if (index in _state.value.queue.indices) moveTo(index)
    }

    override fun removeFromQueue(index: Int) {
        val s = _state.value
        if (index !in s.queue.indices) return
        val newQueue = s.queue.toMutableList().apply { removeAt(index) }
        if (newQueue.isEmpty()) {
            ticker?.cancel()
            ticker = null
            _positionMs.value = 0L
            _state.value = s.copy(queue = emptyList(), currentIndex = -1, isPlaying = false)
            return
        }
        val removedCurrent = index == s.currentIndex
        val newIndex = when {
            index < s.currentIndex -> s.currentIndex - 1
            removedCurrent -> minOf(index, newQueue.lastIndex)
            else -> s.currentIndex
        }
        if (removedCurrent) _positionMs.value = 0L
        _state.value = s.copy(queue = newQueue, currentIndex = newIndex)
    }

    override fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    override fun cycleRepeatMode() {
        _state.update {
            it.copy(
                repeatMode = when (it.repeatMode) {
                    RepeatMode.Off -> RepeatMode.All
                    RepeatMode.All -> RepeatMode.One
                    RepeatMode.One -> RepeatMode.Off
                },
            )
        }
    }

    override fun setSpeed(speed: Float) {
        _state.update { it.copy(speed = speed.coerceIn(0.25f, 3f)) }
    }

    // ---- internals ----

    private fun moveTo(index: Int) {
        _positionMs.value = 0L
        _state.update { it.copy(currentIndex = index, isPlaying = true) }
        ensureTicker()
    }

    /** Index that follows the current one, or null at the end of the queue with repeat off. */
    private fun nextIndex(s: PlaybackState): Int? {
        if (s.queue.isEmpty()) return null
        return when {
            s.shuffleEnabled && s.queue.size > 1 -> {
                // Any track except the current one.
                val pick = Random.nextInt(s.queue.size - 1)
                if (pick >= s.currentIndex) pick + 1 else pick
            }
            s.currentIndex < s.queue.lastIndex -> s.currentIndex + 1
            s.repeatMode == RepeatMode.All -> 0
            else -> null
        }
    }

    private fun onTrackEnded() {
        val s = _state.value
        if (s.repeatMode == RepeatMode.One) {
            _positionMs.value = 0L
            return
        }
        val target = nextIndex(s)
        if (target != null) {
            moveTo(target)
        } else {
            // End of the queue: stop and rewind the last track.
            _positionMs.value = 0L
            _state.update { it.copy(isPlaying = false) }
            ticker?.cancel()
            ticker = null
        }
    }

    private fun ensureTicker() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                delay(TICK_MS)
                val s = _state.value
                val track = s.currentTrack ?: break
                _positionMs.value += (TICK_MS * s.speed).toLong()
                if (track.durationMs > 0 && _positionMs.value >= track.durationMs) onTrackEnded()
            }
        }
    }

    private companion object {
        const val TICK_MS = 250L
        const val RESTART_THRESHOLD_MS = 3_000L
    }
}
