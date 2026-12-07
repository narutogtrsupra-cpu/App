package com.auria.music.data.remote.youtube

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

/** YouTube Data API v3. The API key is added to every request by an interceptor. */
interface YouTubeApi {

    /** Costs 100 quota units per call (of 10,000 per day by default). */
    @GET("search")
    suspend fun search(
        @Query("q") query: String,
        @Query("part") part: String,
        @Query("type") type: String,
        @Query("videoCategoryId") categoryId: String,
        @Query("videoEmbeddable") embeddable: String,
        @Query("safeSearch") safeSearch: String,
        @Query("maxResults") maxResults: Int,
        /** Two-letter country, so results favour what is available where the user is. Omitted when unknown. */
        @Query("regionCode") regionCode: String? = null,
    ): YouTubeSearchDto

    /** Costs 1 quota unit per call. Gives durations and confirms videos can be embedded. */
    @GET("videos")
    suspend fun videos(
        @Query("id") ids: String,
        @Query("part") part: String,
    ): YouTubeVideosDto

    /** Needs an OAuth access token with the youtube.readonly scope. Costs 1 quota unit. */
    @GET("channels")
    suspend fun myChannel(
        @Header("Authorization") authorization: String,
        @Query("part") part: String,
        @Query("mine") mine: Boolean,
    ): YouTubeChannelsDto
}
