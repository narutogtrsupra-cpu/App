package com.auria.music.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A liked song. The track's details are copied into the row, so the Library still shows
 * the song even when the catalog is offline.
 */
@Entity(tableName = "favorite_tracks")
data class FavoriteTrackEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val artistId: String?,
    val album: String?,
    val artworkUrl: String?,
    val durationMs: Long,
    val streamUrl: String?,
    val webUrl: String?,
    val source: String,
    val addedAt: Long,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
)

/**
 * One song inside a playlist, with a copy of its details. A song can be in a playlist only once
 * (unique index); deleting the playlist deletes its rows.
 */
@Entity(
    tableName = "playlist_tracks",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["playlistId", "trackId"], unique = true)],
)
data class PlaylistTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val position: Int,
    val trackId: String,
    val title: String,
    val artist: String,
    val artistId: String?,
    val album: String?,
    val artworkUrl: String?,
    val durationMs: Long,
    val streamUrl: String?,
    val webUrl: String?,
    val source: String,
    val addedAt: Long,
)

/** Result row of the playlist overview query (not a table). */
data class PlaylistRow(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val coverUrl: String?,
)
