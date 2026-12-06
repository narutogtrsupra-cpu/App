package com.auria.music.playback

import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import com.auria.music.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Fades the end of each song out and the start of the next one in ("fade between songs").
 *
 * This is a fade, not an overlapping crossfade: the app plays through one ExoPlayer, so only
 * one song is ever audible. A true overlap would need two players decoding at once, which this
 * app does not do. Instead the player volume follows a curve based only on the playback position,
 * so there is no state to get out of sync: near the start of a song the volume is rising, near
 * the end it is falling, and in between it is full.
 *
 * Songs with an unknown length (live streams) are never faded. Turning the setting off restores
 * full volume immediately. Must be created and used on the main thread, like the player itself.
 */
class FadeController(
    private val player: ExoPlayer,
    private val settings: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null

    fun start() {
        if (job != null) return
        job = scope.launch {
            settings.preferences
                .map { it.fadeSeconds }
                .distinctUntilChanged()
                .collectLatest { seconds ->
                    if (seconds <= 0) {
                        player.volume = 1f
                    } else {
                        follow(seconds * 1_000L)
                    }
                }
        }
    }

    fun release() {
        scope.cancel()
        job = null
    }

    private suspend fun follow(fadeMs: Long) {
        while (currentCoroutineContext().isActive) {
            val volume = fadeVolume(player.currentPosition, player.duration, fadeMs)
            if (player.volume != volume) player.volume = volume
            // Poll quickly only while audio is playing; an idle or paused player needs no updates.
            delay(if (player.isPlaying) ACTIVE_POLL_MS else IDLE_POLL_MS)
        }
    }

    companion object {
        private const val ACTIVE_POLL_MS = 50L
        private const val IDLE_POLL_MS = 500L

        /**
         * Volume (0..1) for [positionMs] in a song of [durationMs] with a fade of [fadeMs] at both ends.
         * The fade is shortened to half the song, so a short song still reaches full volume only at its middle
         * instead of fading in and out at once.
         */
        fun fadeVolume(positionMs: Long, durationMs: Long, fadeMs: Long): Float {
            if (fadeMs <= 0L || durationMs == C.TIME_UNSET || durationMs <= 0L) return 1f
            val fade = minOf(fadeMs, durationMs / 2).coerceAtLeast(1L)
            val fadeIn = positionMs.coerceAtLeast(0L).toFloat() / fade
            val fadeOut = (durationMs - positionMs).coerceAtLeast(0L).toFloat() / fade
            return minOf(1f, fadeIn, fadeOut).coerceIn(0f, 1f)
        }
    }
}
