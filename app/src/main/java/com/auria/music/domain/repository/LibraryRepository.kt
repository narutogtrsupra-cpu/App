package com.auria.music.domain.repository

import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Playlist
import com.auria.music.domain.model.Track
import kotlinx.coroutines.flow.Flow

/** The user's own collection: liked songs and playlists, stored on the device. */
interface LibraryRepository {
    val favoriteTracks: Flow<List<Track>>
    val favoriteIds: Flow<Set<String>>
    val playlists: Flow<List<Playlist>>

    fun observePlaylist(id: Long): Flow<Playlist?>
    fun observePlaylistTracks(id: Long): Flow<List<Track>>

    /** Ids of the playlists that contain the song. */
    fun observePlaylistIdsContaining(trackId: String): Flow<Set<Long>>

    /** Success(true) = the song is now liked, Success(false) = it was un-liked. */
    suspend fun toggleFavorite(track: Track): Outcome<Boolean>

    /** Creates a playlist and returns its id. The name is trimmed; a blank name is a failure. */
    suspend fun createPlaylist(name: String): Outcome<Long>
    suspend fun renamePlaylist(id: Long, name: String): Outcome<Unit>
    suspend fun deletePlaylist(id: Long): Outcome<Unit>

    /** Returns how many of [tracks] were new to the playlist (songs already in it are skipped). */
    suspend fun addToPlaylist(playlistId: Long, tracks: List<Track>): Outcome<Int>
    suspend fun removeFromPlaylist(playlistId: Long, trackId: String): Outcome<Unit>
}
