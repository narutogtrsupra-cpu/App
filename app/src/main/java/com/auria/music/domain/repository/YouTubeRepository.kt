package com.auria.music.domain.repository

import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.YouTubeChannel
import com.auria.music.domain.model.YouTubeVideo

interface YouTubeRepository {
    /** Searches embeddable music videos. Costs YouTube API quota, so call it only on demand. */
    suspend fun searchVideos(query: String): Outcome<List<YouTubeVideo>>

    /** The channel of the Google account that [accessToken] belongs to, or Success(null) if it has none. */
    suspend fun fetchMyChannel(accessToken: String): Outcome<YouTubeChannel?>
}
