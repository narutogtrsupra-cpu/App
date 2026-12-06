package com.auria.music.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Playlist
import com.auria.music.domain.model.Track
import com.auria.music.domain.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Backs the song actions sheet: like, add to or remove from a playlist, create a playlist. */
@HiltViewModel
class TrackActionsViewModel @Inject constructor(
    private val library: LibraryRepository,
) : ViewModel() {

    val favoriteIds: StateFlow<Set<String>> = library.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val playlists: StateFlow<List<Playlist>> = library.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _messages = MutableSharedFlow<LibraryMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<LibraryMessage> = _messages.asSharedFlow()

    fun playlistIdsContaining(trackId: String): Flow<Set<Long>> =
        library.observePlaylistIdsContaining(trackId)

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            when (val result = library.toggleFavorite(track)) {
                is Outcome.Success ->
                    _messages.tryEmit(if (result.value) LibraryMessage.Liked else LibraryMessage.Unliked)
                is Outcome.Failure -> _messages.tryEmit(LibraryMessage.Failed)
            }
        }
    }

    /** Adds the song to [playlist], or removes it if [contained] says it is already there. */
    fun togglePlaylist(track: Track, playlist: Playlist, contained: Boolean) {
        viewModelScope.launch {
            if (contained) {
                when (library.removeFromPlaylist(playlist.id, track.id)) {
                    is Outcome.Success -> _messages.tryEmit(LibraryMessage.RemovedFromPlaylist(playlist.name))
                    is Outcome.Failure -> _messages.tryEmit(LibraryMessage.Failed)
                }
            } else {
                when (val result = library.addToPlaylist(playlist.id, listOf(track))) {
                    is Outcome.Success -> _messages.tryEmit(
                        if (result.value > 0) {
                            LibraryMessage.AddedToPlaylist(playlist.name)
                        } else {
                            LibraryMessage.AlreadyInPlaylist(playlist.name)
                        },
                    )
                    is Outcome.Failure -> _messages.tryEmit(LibraryMessage.Failed)
                }
            }
        }
    }

    fun createPlaylistWith(track: Track, name: String) {
        viewModelScope.launch {
            val created = library.createPlaylist(name)
            if (created is Outcome.Success && library.addToPlaylist(created.value, listOf(track)) is Outcome.Success) {
                _messages.tryEmit(LibraryMessage.AddedToPlaylist(name.trim()))
            } else {
                _messages.tryEmit(LibraryMessage.Failed)
            }
        }
    }
}
