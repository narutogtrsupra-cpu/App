package com.auria.music.domain.repository

import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Artist
import com.auria.music.domain.model.SearchResults
import com.auria.music.domain.model.Track

/** Browsable and searchable online music catalog (Jamendo for now). */
interface CatalogRepository {
    // Home
    suspend fun trendingTracks(limit: Int = 12): Outcome<List<Track>>
    suspend fun newReleases(limit: Int = 12): Outcome<List<Track>>
    suspend fun recommendedTracks(limit: Int = 12): Outcome<List<Track>>
    suspend fun popularArtists(limit: Int = 12): Outcome<List<Artist>>

    // Search: all four categories are requested in parallel.
    suspend fun search(query: String, limit: Int = 20): SearchResults

    /** Artists whose name matches [query], for typing suggestions. */
    suspend fun searchArtists(query: String, limit: Int = 5): Outcome<List<Artist>>

    // Explore
    suspend fun tracksByTag(tag: String, limit: Int = 30): Outcome<List<Track>>
    suspend fun topTracks(limit: Int = 20): Outcome<List<Track>>
}
