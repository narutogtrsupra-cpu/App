package com.auria.music.data.remote.jamendo

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Jamendo API v3.0. client_id and format=json are added to every request by
 * JamendoParamsInterceptor (see NetworkModule). Null query parameters are omitted.
 *
 * Valid `order` values include relevance, popularity_week, popularity_month,
 * popularity_total, releasedate, name; append _desc or _asc. Popularity orders are always descending.
 */
interface JamendoApi {

    @GET("tracks/")
    suspend fun tracks(
        @Query("limit") limit: Int,
        @Query("order") order: String,
        @Query("imagesize") imageSize: Int = 300,
        @Query("audioformat") audioFormat: String = "mp32",
        @Query("featured") featured: String? = null,
        @Query("search") search: String? = null,
        @Query("tags") tags: String? = null,
    ): JamendoResponse<JamendoTrackDto>

    /**
     * One track with `include=lyrics`. The documentation does not describe the lyrics field, so the
     * response is read defensively (see JamendoLyricsDto).
     */
    @GET("tracks/")
    suspend fun trackLyrics(
        @Query("id") id: String,
        @Query("include") include: String = "lyrics",
        @Query("limit") limit: Int = 1,
    ): JamendoResponse<JamendoLyricsDto>

    @GET("artists/")
    suspend fun artists(
        @Query("limit") limit: Int,
        @Query("order") order: String,
        @Query("hasimage") hasImage: String? = null,
        @Query("namesearch") nameSearch: String? = null,
    ): JamendoResponse<JamendoArtistDto>

    @GET("albums/")
    suspend fun albums(
        @Query("limit") limit: Int,
        @Query("order") order: String,
        @Query("imagesize") imageSize: Int = 300,
        @Query("namesearch") nameSearch: String? = null,
    ): JamendoResponse<JamendoAlbumDto>

    @GET("playlists/")
    suspend fun playlists(
        @Query("limit") limit: Int,
        @Query("order") order: String,
        @Query("namesearch") nameSearch: String? = null,
    ): JamendoResponse<JamendoPlaylistDto>
}
