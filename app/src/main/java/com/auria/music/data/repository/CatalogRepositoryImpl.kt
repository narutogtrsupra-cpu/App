package com.auria.music.data.repository

import com.auria.music.BuildConfig
import com.auria.music.data.remote.jamendo.JamendoApi
import com.auria.music.data.remote.jamendo.JamendoHeaders
import com.auria.music.data.remote.jamendo.JamendoResponse
import com.auria.music.data.remote.jamendo.JamendoTrackDto
import com.auria.music.data.remote.jamendo.toDomain
import com.auria.music.data.remote.safeApiCall
import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Artist
import com.auria.music.domain.model.Track
import com.auria.music.domain.repository.CatalogRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogRepositoryImpl @Inject constructor(
    private val api: JamendoApi,
) : CatalogRepository {

    override suspend fun trendingTracks(limit: Int): Outcome<List<Track>> =
        tracks { api.tracks(limit = limit, order = "popularity_week") }

    override suspend fun newReleases(limit: Int): Outcome<List<Track>> =
        tracks { api.tracks(limit = limit, order = "releasedate_desc") }

    /** "Recommended" = tracks hand-picked by the Jamendo team, ordered by monthly popularity. */
    override suspend fun recommendedTracks(limit: Int): Outcome<List<Track>> =
        tracks { api.tracks(limit = limit, order = "popularity_month", featured = "true") }

    override suspend fun popularArtists(limit: Int): Outcome<List<Artist>> {
        if (!isConfigured()) return missingKey()
        return safeApiCall {
            val response = api.artists(limit = limit, order = "popularity_week", hasImage = "true")
            response.headers.throwIfError()
            response.results.mapNotNull { it.toDomain() }
        }
    }

    private suspend fun tracks(
        call: suspend () -> JamendoResponse<JamendoTrackDto>,
    ): Outcome<List<Track>> {
        if (!isConfigured()) return missingKey()
        return safeApiCall {
            val response = call()
            response.headers.throwIfError()
            response.results.mapNotNull { it.toDomain() }
        }
    }

    private fun isConfigured(): Boolean = BuildConfig.JAMENDO_CLIENT_ID.isNotBlank()

    private fun missingKey() = Outcome.Failure(AppError.MissingApiKey("JAMENDO_CLIENT_ID"))

    private fun JamendoHeaders.throwIfError() {
        if (code != 0) throw IllegalStateException(errorMessage.ifBlank { "Jamendo error $code" })
    }
}
