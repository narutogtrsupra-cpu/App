package com.auria.music.data.remote.jamendo

import com.auria.music.domain.model.Album
import com.auria.music.domain.model.Artist
import com.auria.music.domain.model.OnlinePlaylist
import com.auria.music.domain.model.Track
import com.auria.music.domain.model.TrackSource

/** Tracks without a stream URL cannot be played, so they are dropped. */
internal fun JamendoTrackDto.toDomain(): Track? {
    if (id.isBlank() || audio.isBlank()) return null
    return Track(
        id = "jamendo:$id",
        title = name.ifBlank { "Unknown title" },
        artist = artistName.ifBlank { "Unknown artist" },
        artistId = artistId.ifBlank { null },
        album = albumName.ifBlank { null },
        artworkUrl = image.ifBlank { null },
        durationMs = duration * 1000L,
        streamUrl = audio,
        webUrl = shareurl.ifBlank { null },
        downloadUrl = audiodownload.takeIf { audioDownloadAllowed && it.isNotBlank() },
        source = TrackSource.Jamendo,
    )
}

internal fun JamendoAlbumDto.toDomain(): Album? {
    if (id.isBlank() || name.isBlank()) return null
    return Album(
        id = "jamendo:$id",
        name = name,
        artist = artistName.ifBlank { "Unknown artist" },
        artworkUrl = image.ifBlank { null },
        webUrl = shareurl.ifBlank { null },
        source = TrackSource.Jamendo,
    )
}

internal fun JamendoPlaylistDto.toDomain(): OnlinePlaylist? {
    if (id.isBlank() || name.isBlank()) return null
    return OnlinePlaylist(
        id = "jamendo:$id",
        name = name,
        creator = userName.ifBlank { "Jamendo user" },
        webUrl = shareurl.ifBlank { null },
        source = TrackSource.Jamendo,
    )
}

internal fun JamendoArtistDto.toDomain(): Artist? {
    if (id.isBlank() || name.isBlank()) return null
    return Artist(
        id = "jamendo:$id",
        name = name,
        imageUrl = image.ifBlank { null },
        webUrl = shareurl.ifBlank { null },
        source = TrackSource.Jamendo,
    )
}
