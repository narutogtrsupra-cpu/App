package com.auria.music.data.repository

import com.auria.music.BuildConfig
import com.auria.music.data.remote.jamendo.JamendoApi
import com.auria.music.data.remote.jamendo.JamendoResponse
import com.auria.music.data.remote.jamendo.toAppError
import com.auria.music.data.remote.jamendo.toDomain
import com.auria.music.data.remote.safeApiCall
import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Album
import com.auria.music.domain.model.Artist
import com.auria.music.domain.model.OnlinePlaylist
import com.auria.music.domain.model.SearchResults
import com.auria.music.domain.model.Track
import com.auria.music.domain.model.StreamQuality
import com.auria.music.domain.repository.CatalogRepository
import com.auria.music.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Singleton
class CatalogRepositoryImpl @Inject constructor(
    private val api: JamendoApi,
    private val settings: SettingsRepository,
) : CatalogRepository {

    /** Jamendo's name for the quality the user chose in Settings: mp31 = 96 kbps MP3, mp32 = high-quality MP3, flac = lossless. */
    private suspend fun audioFormat(): String = when (settings.preferences.first().streamQuality) {
        StreamQuality.DataSaver -> "mp31"
        StreamQuality.Standard -> "mp32"
        StreamQuality.Lossless -> "flac"
    }


    // ---- Home ----

    override suspend fun trendingTracks(limit: Int): Outcome<List<Track>> =
        request({ api.tracks(audioFormat = audioFormat(), limit = limit, order = "popularity_week") }) { it.toDomain() }

    override suspend fun newReleases(limit: Int): Outcome<List<Track>> =
        request({ api.tracks(audioFormat = audioFormat(), limit = limit, order = "releasedate_desc") }) { it.toDomain() }

    /** "Recommended" = tracks hand-picked by the Jamendo team, ordered by monthly popularity. */
    override suspend fun recommendedTracks(limit: Int): Outcome<List<Track>> =
        request({ api.tracks(audioFormat = audioFormat(), limit = limit, order = "popularity_month", featured = "true") }) { it.toDomain() }

    override suspend fun popularArtists(limit: Int): Outcome<List<Artist>> =
        request({ api.artists(limit = limit, order = "popularity_week", hasImage = "true") }) { it.toDomain() }

    // ---- Search ----

    override suspend fun search(query: String, limit: Int): SearchResults = coroutineScope {
        val tracks = async {
            request({ api.tracks(audioFormat = audioFormat(), limit = limit, order = "relevance", search = query) }) { it.toDomain() }
        }
        val artists = async {
            request({ api.artists(limit = limit, order = "popularity_total", nameSearch = query) }) { it.toDomain() }
        }
        val albums = async<Outcome<List<Album>>> {
            request({ api.albums(limit = limit, order = "popularity_total", nameSearch = query) }) { it.toDomain() }
        }
        val playlists = async<Outcome<List<OnlinePlaylist>>> {
            request({ api.playlists(limit = limit, order = "creationdate_desc", nameSearch = query) }) { it.toDomain() }
        }
        SearchResults(
            tracks = tracks.await(),
            artists = artists.await(),
            albums = albums.await(),
            playlists = playlists.await(),
        )
    }

    override suspend fun searchArtists(query: String, limit: Int): Outcome<List<Artist>> =
        request({ api.artists(limit = limit, order = "popularity_total", nameSearch = query) }) { it.toDomain() }

    // ---- Explore ----

    override suspend fun tracksByTag(tag: String, limit: Int): Outcome<List<Track>> =
        request({ api.tracks(audioFormat = audioFormat(), limit = limit, order = "popularity_week", tags = tag) }) { it.toDomain() }

    override suspend fun topTracks(limit: Int): Outcome<List<Track>> =
        request({ api.tracks(audioFormat = audioFormat(), limit = limit, order = "popularity_month") }) { it.toDomain() }

    // ---- Shared plumbing ----

    /**
     * Runs one API call and maps its items to domain models. Fails fast, without touching
     * the network, when the API key is missing; reports Jamendo-level errors (headers.code != 0).
     */
    private suspend fun <D, T> request(
        call: suspend () -> JamendoResponse<D>,
        map: (D) -> T?,
    ): Outcome<List<T>> {
        if (BuildConfig.JAMENDO_CLIENT_ID.isBlank()) {
            return Outcome.Failure(AppError.MissingApiKey("JAMENDO_CLIENT_ID"))
        }
        return when (val outcome = safeApiCall { call() }) {
            is Outcome.Failure -> outcome
            is Outcome.Success -> {
                val response = outcome.value
                val error = response.headers.toAppError()
                if (error != null) Outcome.Failure(error) else Outcome.Success(response.results.mapNotNull(map))
            }
        }
    }
}
