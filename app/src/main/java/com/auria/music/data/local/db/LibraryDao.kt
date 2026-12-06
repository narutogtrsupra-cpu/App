package com.auria.music.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class LibraryDao {

    // ---- liked songs ----

    @Query("SELECT * FROM favorite_tracks ORDER BY addedAt DESC")
    abstract fun observeFavorites(): Flow<List<FavoriteTrackEntity>>

    @Query("SELECT trackId FROM favorite_tracks")
    abstract fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertFavorite(entity: FavoriteTrackEntity)

    @Query("DELETE FROM favorite_tracks WHERE trackId = :trackId")
    abstract suspend fun deleteFavorite(trackId: String): Int

    /** Adds the song if it is not liked yet, otherwise removes it. Returns true if it is liked afterwards. */
    @Transaction
    open suspend fun toggleFavorite(entity: FavoriteTrackEntity): Boolean {
        val removed = deleteFavorite(entity.trackId)
        if (removed > 0) return false
        insertFavorite(entity)
        return true
    }

    // ---- playlists ----

    @Query(
        "SELECT p.id AS id, p.name AS name, " +
            "(SELECT COUNT(*) FROM playlist_tracks WHERE playlistId = p.id) AS trackCount, " +
            "(SELECT artworkUrl FROM playlist_tracks WHERE playlistId = p.id ORDER BY position ASC LIMIT 1) AS coverUrl " +
            "FROM playlists p ORDER BY p.updatedAt DESC",
    )
    abstract fun observePlaylists(): Flow<List<PlaylistRow>>

    @Query(
        "SELECT p.id AS id, p.name AS name, " +
            "(SELECT COUNT(*) FROM playlist_tracks WHERE playlistId = p.id) AS trackCount, " +
            "(SELECT artworkUrl FROM playlist_tracks WHERE playlistId = p.id ORDER BY position ASC LIMIT 1) AS coverUrl " +
            "FROM playlists p WHERE p.id = :id",
    )
    abstract fun observePlaylist(id: Long): Flow<PlaylistRow?>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    abstract fun observePlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>>

    /** Ids of the playlists that already contain [trackId]. */
    @Query("SELECT playlistId FROM playlist_tracks WHERE trackId = :trackId")
    abstract fun observePlaylistIdsContaining(trackId: String): Flow<List<Long>>

    @Insert
    abstract suspend fun insertPlaylist(entity: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, updatedAt = :now WHERE id = :id")
    abstract suspend fun renamePlaylist(id: Long, name: String, now: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    abstract suspend fun deletePlaylist(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    abstract suspend fun maxPosition(playlistId: Long): Int

    /** IGNORE: a song already in the playlist is skipped (unique index). Returns the new row id, or -1. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertPlaylistTrack(entity: PlaylistTrackEntity): Long

    @Query("UPDATE playlists SET updatedAt = :now WHERE id = :id")
    abstract suspend fun touchPlaylist(id: Long, now: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    abstract suspend fun deletePlaylistTrack(playlistId: Long, trackId: String)

    /** Appends [tracks] to the end of the playlist and returns how many were really added. */
    @Transaction
    open suspend fun appendTracks(playlistId: Long, tracks: List<PlaylistTrackEntity>, now: Long): Int {
        var next = maxPosition(playlistId) + 1
        var added = 0
        for (track in tracks) {
            val rowId = insertPlaylistTrack(track.copy(id = 0, playlistId = playlistId, position = next))
            if (rowId != -1L) {
                next++
                added++
            }
        }
        if (added > 0) touchPlaylist(playlistId, now)
        return added
    }

    @Transaction
    open suspend fun removeTrack(playlistId: Long, trackId: String, now: Long) {
        deletePlaylistTrack(playlistId, trackId)
        touchPlaylist(playlistId, now)
    }
}
