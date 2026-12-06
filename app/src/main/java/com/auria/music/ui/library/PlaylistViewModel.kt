package com.auria.music.ui.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Playlist
import com.auria.music.domain.model.Track
import com.auria.music.domain.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlaylistUiState(
    val isLoading: Boolean = true,
    /** Null once loaded means the playlist does not exist (any more). */
    val playlist: Playlist? = null,
    val tracks: List<Track> = emptyList(),
)

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val library: LibraryRepository,
) : ViewModel() {

    private val playlistId: Long = savedStateHandle[ARG_ID] ?: -1L

    val uiState: StateFlow<PlaylistUiState> = combine(
        library.observePlaylist(playlistId),
        library.observePlaylistTracks(playlistId),
    ) { playlist, tracks ->
        PlaylistUiState(isLoading = false, playlist = playlist, tracks = tracks)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaylistUiState())

    private val _messages = MutableSharedFlow<LibraryMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<LibraryMessage> = _messages.asSharedFlow()

    fun rename(name: String) {
        viewModelScope.launch {
            if (library.renamePlaylist(playlistId, name) is Outcome.Failure) {
                _messages.tryEmit(LibraryMessage.Failed)
            }
        }
    }

    /** The screen closes itself when the playlist disappears from the database. */
    fun delete() {
        viewModelScope.launch {
            if (library.deletePlaylist(playlistId) is Outcome.Failure) {
                _messages.tryEmit(LibraryMessage.Failed)
            }
        }
    }

    fun removeTrack(track: Track) {
        viewModelScope.launch {
            if (library.removeFromPlaylist(playlistId, track.id) is Outcome.Failure) {
                _messages.tryEmit(LibraryMessage.Failed)
            }
        }
    }

    companion object {
        /** Navigation argument name for the playlist id. */
        const val ARG_ID = "id"
    }
}
