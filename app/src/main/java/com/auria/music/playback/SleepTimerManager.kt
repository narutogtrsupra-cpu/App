package com.auria.music.playback

import android.os.SystemClock
import com.auria.music.domain.playback.PlayerController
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
import kotlinx.coroutines.launch

/**
 * Pauses playback after a chosen number of minutes. It works with any [PlayerController],
 * so it keeps working unchanged when the real audio engine arrives in Phase 8.
 * Uses the monotonic clock, so the countdown stays accurate however long the UI is hidden.
 */
@Singleton
class SleepTimerManager @Inject constructor(
    private val controller: PlayerController,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _remainingMs = MutableStateFlow<Long?>(null)

    /** Time left, or null when no timer is running. */
    val remainingMs: StateFlow<Long?> = _remainingMs.asStateFlow()

    private var job: Job? = null

    fun start(minutes: Int) {
        cancel()
        val endsAt = SystemClock.elapsedRealtime() + minutes * 60_000L
        _remainingMs.value = minutes * 60_000L
        job = scope.launch {
            while (true) {
                val left = endsAt - SystemClock.elapsedRealtime()
                if (left <= 0) break
                _remainingMs.value = left
                delay(1_000)
            }
            controller.pause()
            _remainingMs.value = null
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _remainingMs.value = null
    }
}
