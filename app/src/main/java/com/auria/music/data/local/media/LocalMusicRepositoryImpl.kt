package com.auria.music.data.local.media

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Track
import com.auria.music.domain.model.TrackSource
import com.auria.music.domain.repository.LocalMusicRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lists songs through Android's MediaStore, the system's own index of media files. The app
 * never copies or moves the files: each song is played straight from its content URI.
 */
@Singleton
class LocalMusicRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : LocalMusicRepository {

    override suspend fun scan(): Outcome<List<Track>> = withContext(Dispatchers.IO) {
        try {
            Outcome.Success(query().sortedBy { it.title.lowercase() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            // The permission was missing or was revoked while the app was open.
            Outcome.Failure(AppError.Unknown("Audio permission missing"))
        } catch (e: Exception) {
            Outcome.Failure(AppError.Unknown(e.message))
        }
    }

    private fun query(): List<Track> {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
        )
        // Music only: the system's "is music" flag, plus (Android 10+) the Download folder, where
        // files saved from a browser are often not flagged. Short clips are skipped.
        val selection = buildString {
            append("${MediaStore.Audio.Media.DURATION} >= ? AND (${MediaStore.Audio.Media.IS_MUSIC} != 0")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                append(" OR ${MediaStore.Audio.Media.RELATIVE_PATH} LIKE 'Download/%'")
            }
            append(")")
        }
        val tracks = mutableListOf<Track>()
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            arrayOf(MIN_DURATION_MS.toString()),
            null,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val artist = cursor.getString(artistCol)
                val album = cursor.getString(albumCol)
                tracks += Track(
                    id = "local:$id",
                    title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown title",
                    artist = artist.cleanOrNull() ?: "Unknown artist",
                    album = album.cleanOrNull(),
                    artworkUrl = ContentUris.withAppendedId(ALBUM_ART_URI, cursor.getLong(albumIdCol)).toString(),
                    durationMs = cursor.getLong(durationCol),
                    streamUrl = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id).toString(),
                    source = TrackSource.Local,
                )
            }
        }
        return tracks
    }

    /** MediaStore uses "<unknown>" when a file has no tag. */
    private fun String?.cleanOrNull(): String? =
        this?.takeIf { it.isNotBlank() && it != MediaStore.UNKNOWN_STRING }

    private companion object {
        const val MIN_DURATION_MS = 30_000L
        val ALBUM_ART_URI: Uri = Uri.parse("content://media/external/audio/albumart")
    }
}
