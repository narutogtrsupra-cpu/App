package com.auria.music.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Playlist
import com.auria.music.domain.model.Track
import com.auria.music.domain.repository.LibraryRepository
import com.auria.music.domain.repository.LocalMusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** State of the "On this device" tab. */
sealed interface LocalMusicState {
    /** Nothing requested yet. */
    data object Idle : LocalMusicState
    /** The audio permission has not been granted. */
    data object NoPermission : LocalMusicState
    data object Loading : LocalMusicState
    data class Loaded(val tracks: List<Track>) : LocalMusicState
    data object Failed : LocalMusicState
}

data class LibraryUiState(
    val isLoaded: Boolean = false,
    val favorites: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val library: LibraryRepository,
    private val localMusic: LocalMusicRepository,
) : ViewModel() {

    private val _localState = MutableStateFlow<LocalMusicState>(LocalMusicState.Idle)
    val localState: StateFlow<LocalMusicState> = _localState.asStateFlow()

    /**
     * Scans the device for music. [hasPermission] comes from the UI, which owns the permission
     * request; without it nothing is read.
     */
    fun refreshLocal(hasPermission: Boolean) {
        if (!hasPermission) {
            _localState.value = LocalMusicState.NoPermission
            return
        }
        val current = _localState.value
        if (current == LocalMusicState.Loading) return
        // Keep showing the current list while it refreshes, so it does not flicker.
        if (current !is LocalMusicState.Loaded) _localState.value = LocalMusicState.Loading
        viewModelScope.launch {
            _localState.value = when (val result = localMusic.scan()) {
                is Outcome.Success -> LocalMusicState.Loaded(result.value)
                is Outcome.Failure -> LocalMusicState.Failed
            }
        }
    }


    val uiState: StateFlow<LibraryUiState> = combine(
        library.favoriteTracks,
        library.playlists,
    ) { favorites, playlists ->
        LibraryUiState(isLoaded = true, favorites = favorites, playlists = playlists)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    private val _messages = MutableSharedFlow<LibraryMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<LibraryMessage> = _messages.asSharedFlow()

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            when (library.createPlaylist(name)) {
                is Outcome.Success -> _messages.tryEmit(LibraryMessage.PlaylistCreated(name.trim()))
                is Outcome.Failure -> _messages.tryEmit(LibraryMessage.Failed)
            }
        }
    }
}
