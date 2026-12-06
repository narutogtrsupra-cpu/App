package com.auria.music.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.domain.model.PlaybackError
import com.auria.music.domain.model.PlaybackState
import com.auria.music.domain.model.Track
import com.auria.music.domain.playback.PlayerController
import com.auria.music.domain.repository.LibraryRepository
import com.auria.music.playback.SleepTimerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Thin bridge between the player UI and the app-wide playback singletons. */
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val controller: PlayerController,
    private val sleepTimer: SleepTimerManager,
    private val library: LibraryRepository,
) : ViewModel() {

    val state: StateFlow<PlaybackState> = controller.state
    val positionMs: StateFlow<Long> = controller.positionMs
    val errors: SharedFlow<PlaybackError> = controller.errors
    val sleepRemainingMs: StateFlow<Long?> = sleepTimer.remainingMs

    /** Whether the song that is loaded in the player is in Liked songs. */
    val isCurrentLiked: StateFlow<Boolean> = combine(
        controller.state.map { it.currentTrack?.id }.distinctUntilChanged(),
        library.favoriteIds,
    ) { id, liked -> id != null && id in liked }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun toggleCurrentLiked() {
        val track = controller.state.value.currentTrack ?: return
        viewModelScope.launch { library.toggleFavorite(track) }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int) = controller.playQueue(tracks, startIndex)
    fun pause() = controller.pause()
    fun togglePlayPause() = controller.togglePlayPause()
    fun next() = controller.next()
    fun previous() = controller.previous()
    fun seekTo(positionMs: Long) = controller.seekTo(positionMs)
    fun skipToIndex(index: Int) = controller.skipToIndex(index)
    fun removeFromQueue(index: Int) = controller.removeFromQueue(index)
    fun toggleShuffle() = controller.toggleShuffle()
    fun cycleRepeatMode() = controller.cycleRepeatMode()
    fun setSpeed(speed: Float) = controller.setSpeed(speed)

    fun startSleepTimer(minutes: Int) = sleepTimer.start(minutes)
    fun cancelSleepTimer() = sleepTimer.cancel()
}
