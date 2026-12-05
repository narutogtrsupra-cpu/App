package com.auria.music.domain.repository

import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Artist
import com.auria.music.domain.model.Track

/** Browsable online music catalog (Jamendo for now). Phase 6 adds search methods. */
interface CatalogRepository {
    suspend fun trendingTracks(limit: Int = 12): Outcome<List<Track>>
    suspend fun newReleases(limit: Int = 12): Outcome<List<Track>>
    suspend fun recommendedTracks(limit: Int = 12): Outcome<List<Track>>
    suspend fun popularArtists(limit: Int = 12): Outcome<List<Artist>>
}
