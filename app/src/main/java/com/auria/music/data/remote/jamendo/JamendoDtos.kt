package com.auria.music.data.remote.jamendo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Every Jamendo response is { headers, results }. A non-zero headers.code means an error. */
@Serializable
data class JamendoResponse<T>(
    val headers: JamendoHeaders = JamendoHeaders(),
    val results: List<T> = emptyList(),
)

@Serializable
data class JamendoHeaders(
    val status: String = "",
    val code: Int = 0,
    @SerialName("error_message") val errorMessage: String = "",
)

@Serializable
data class JamendoTrackDto(
    val id: String = "",
    val name: String = "",
    /** Length in seconds. */
    val duration: Int = 0,
    @SerialName("artist_id") val artistId: String = "",
    @SerialName("artist_name") val artistName: String = "",
    @SerialName("album_name") val albumName: String = "",
    val image: String = "",
    val audio: String = "",
    val shareurl: String = "",
    val audiodownload: String = "",
    @SerialName("audiodownload_allowed") val audioDownloadAllowed: Boolean = false,
)

@Serializable
data class JamendoAlbumDto(
    val id: String = "",
    val name: String = "",
    @SerialName("artist_name") val artistName: String = "",
    val image: String = "",
    val shareurl: String = "",
)

@Serializable
data class JamendoPlaylistDto(
    val id: String = "",
    val name: String = "",
    @SerialName("user_name") val userName: String = "",
    val shareurl: String = "",
)

@Serializable
data class JamendoArtistDto(
    val id: String = "",
    val name: String = "",
    val image: String = "",
    val shareurl: String = "",
)

/** Track id plus its lyrics. The lyrics are a raw JSON value because their exact shape is not documented. */
@Serializable
data class JamendoLyricsDto(
    val id: String = "",
    val lyrics: JsonElement? = null,
)
