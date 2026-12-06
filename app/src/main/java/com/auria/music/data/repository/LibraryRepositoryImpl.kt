package com.auria.music.data.repository

import android.database.sqlite.SQLiteException
import com.auria.music.data.local.db.FavoriteTrackEntity
import com.auria.music.data.local.db.LibraryDao
import com.auria.music.data.local.db.PlaylistEntity
import com.auria.music.data.local.db.PlaylistRow
import com.auria.music.data.local.db.PlaylistTrackEntity
import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Playlist
import com.auria.music.domain.model.Track
import com.auria.music.domain.model.TrackSource
import com.auria.music.domain.repository.LibraryRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Singleton
class LibraryRepositoryImpl @Inject constructor(
    private val dao: LibraryDao,
) : LibraryRepository {

    // A database read error must not crash the UI: the lists just come back empty.
    override val favoriteTracks: Flow<List<Track>> =
        dao.observeFavorites().map { rows -> rows.map { it.toTrack() } }.catch { emit(emptyList()) }

    override val favoriteIds: Flow<Set<String>> =
        dao.observeFavoriteIds().map { it.toSet() }.catch { emit(emptySet()) }

    override val playlists: Flow<List<Playlist>> =
        dao.observePlaylists().map { rows -> rows.map { it.toDomain() } }.catch { emit(emptyList()) }

    override fun observePlaylist(id: Long): Flow<Playlist?> =
        dao.observePlaylist(id).map { it?.toDomain() }.catch { emit(null) }

    override fun observePlaylistTracks(id: Long): Flow<List<Track>> =
        dao.observePlaylistTracks(id).map { rows -> rows.map { it.toTrack() } }.catch { emit(emptyList()) }

    override fun observePlaylistIdsContaining(trackId: String): Flow<Set<Long>> =
        dao.observePlaylistIdsContaining(trackId).map { it.toSet() }.catch { emit(emptySet()) }

    override suspend fun toggleFavorite(track: Track): Outcome<Boolean> =
        write { dao.toggleFavorite(track.toFavoriteEntity(now())) }

    override suspend fun createPlaylist(name: String): Outcome<Long> {
        val clean = name.cleanName() ?: return Outcome.Failure(AppError.Unknown("Empty name"))
        val now = now()
        return write { dao.insertPlaylist(PlaylistEntity(name = clean, createdAt = now, updatedAt = now)) }
    }

    override suspend fun renamePlaylist(id: Long, name: String): Outcome<Unit> {
        val clean = name.cleanName() ?: return Outcome.Failure(AppError.Unknown("Empty name"))
        return write { dao.renamePlaylist(id, clean, now()) }
    }

    override suspend fun deletePlaylist(id: Long): Outcome<Unit> = write { dao.deletePlaylist(id) }

    override suspend fun addToPlaylist(playlistId: Long, tracks: List<Track>): Outcome<Int> {
        val now = now()
        val rows = tracks.map { it.toPlaylistEntity(playlistId, now) }
        return write { dao.appendTracks(playlistId, rows, now) }
    }

    override suspend fun removeFromPlaylist(playlistId: Long, trackId: String): Outcome<Unit> =
        write { dao.removeTrack(playlistId, trackId, now()) }

    private suspend fun <T> write(block: suspend () -> T): Outcome<T> =
        try {
            Outcome.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: SQLiteException) {
            Outcome.Failure(AppError.Unknown(e.message))
        } catch (e: Exception) {
            Outcome.Failure(AppError.Unknown(e.message))
        }

    private fun now(): Long = System.currentTimeMillis()

    /** Trims and limits the name; null when nothing is left. */
    private fun String.cleanName(): String? = trim().take(MAX_NAME_LENGTH).ifBlank { null }

    private companion object {
        const val MAX_NAME_LENGTH = 60
    }
}

private fun PlaylistRow.toDomain() = Playlist(id = id, name = name, trackCount = trackCount, coverUrl = coverUrl)

private fun sourceOf(name: String): TrackSource =
    TrackSource.entries.firstOrNull { it.name == name } ?: TrackSource.Jamendo

private fun FavoriteTrackEntity.toTrack() = Track(
    id = trackId, title = title, artist = artist, artistId = artistId, album = album,
    artworkUrl = artworkUrl, durationMs = durationMs, streamUrl = streamUrl, webUrl = webUrl,
    source = sourceOf(source),
)

private fun PlaylistTrackEntity.toTrack() = Track(
    id = trackId, title = title, artist = artist, artistId = artistId, album = album,
    artworkUrl = artworkUrl, durationMs = durationMs, streamUrl = streamUrl, webUrl = webUrl,
    source = sourceOf(source),
)

private fun Track.toFavoriteEntity(now: Long) = FavoriteTrackEntity(
    trackId = id, title = title, artist = artist, artistId = artistId, album = album,
    artworkUrl = artworkUrl, durationMs = durationMs, streamUrl = streamUrl, webUrl = webUrl,
    source = source.name, addedAt = now,
)

private fun Track.toPlaylistEntity(playlistId: Long, now: Long) = PlaylistTrackEntity(
    playlistId = playlistId, position = 0, trackId = id, title = title, artist = artist,
    artistId = artistId, album = album, artworkUrl = artworkUrl, durationMs = durationMs,
    streamUrl = streamUrl, webUrl = webUrl, source = source.name, addedAt = now,
)
