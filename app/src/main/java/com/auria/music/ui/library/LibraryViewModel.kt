package com.auria.music.ui.library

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

data class LibraryUiState(
    val isLoaded: Boolean = false,
    val favorites: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val library: LibraryRepository,
) : ViewModel() {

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
