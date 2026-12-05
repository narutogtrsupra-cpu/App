package com.auria.music.playback

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.auria.music.domain.model.Track
import com.auria.music.domain.model.TrackSource

private const val KEY_ARTIST_ID = "artist_id"
private const val KEY_WEB_URL = "web_url"
private const val KEY_SOURCE = "source"
private const val KEY_DURATION_MS = "duration_ms"

/**
 * Converts a [Track] to a Media3 item. Everything needed to rebuild the track is stored in the
 * item itself, so the queue can be recovered from the running service after the UI is recreated.
 * Returns null for tracks that have no playable stream URL.
 */
fun Track.toMediaItem(): MediaItem? {
    val url = streamUrl?.takeIf { it.isNotBlank() } ?: return null
    val extras = Bundle().apply {
        putString(KEY_ARTIST_ID, artistId)
        putString(KEY_WEB_URL, webUrl)
        putString(KEY_SOURCE, source.name)
        putLong(KEY_DURATION_MS, durationMs)
    }
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setArtworkUri(artworkUrl?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
        .setIsPlayable(true)
        .setExtras(extras)
        .build()
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(Uri.parse(url))
        .setMediaMetadata(metadata)
        .build()
}

/** Inverse of [toMediaItem]. Missing fields fall back to safe defaults rather than failing. */
fun MediaItem.toTrack(): Track {
    val metadata = mediaMetadata
    val extras = metadata.extras
    return Track(
        id = mediaId,
        title = metadata.title?.toString().orEmpty().ifBlank { "Unknown title" },
        artist = metadata.artist?.toString().orEmpty().ifBlank { "Unknown artist" },
        artistId = extras?.getString(KEY_ARTIST_ID),
        album = metadata.albumTitle?.toString(),
        artworkUrl = metadata.artworkUri?.toString(),
        durationMs = extras?.getLong(KEY_DURATION_MS) ?: 0L,
        streamUrl = localConfiguration?.uri?.toString(),
        webUrl = extras?.getString(KEY_WEB_URL),
        source = extras?.getString(KEY_SOURCE)
            ?.let { name -> TrackSource.entries.firstOrNull { it.name == name } }
            ?: TrackSource.Jamendo,
    )
}
