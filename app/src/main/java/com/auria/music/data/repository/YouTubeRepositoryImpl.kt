package com.auria.music.data.repository

import com.auria.music.BuildConfig
import com.auria.music.data.remote.youtube.TimedCache
import com.auria.music.data.remote.youtube.YouTubeApi
import com.auria.music.data.remote.youtube.classifyYouTubeError
import com.auria.music.data.remote.youtube.isPlayableIn
import com.auria.music.data.remote.youtube.bestUrl
import com.auria.music.data.remote.youtube.decodeHtml
import com.auria.music.data.remote.youtube.parseIsoDurationMs
import com.auria.music.data.remote.youtube.toDomain
import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.YouTubeChannel
import com.auria.music.domain.model.YouTubeVideo
import com.auria.music.domain.repository.YouTubeRepository
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

@Singleton
class YouTubeRepositoryImpl @Inject constructor(
    private val api: YouTubeApi,
) : YouTubeRepository {

    /** Successful searches only, kept for a few minutes so repeating a search costs no quota. */
    private val cache = TimedCache<String, List<YouTubeVideo>>(maxSize = 20, ttlMs = CACHE_TTL_MS)

    override suspend fun searchVideos(query: String): Outcome<List<YouTubeVideo>> {
        if (BuildConfig.YOUTUBE_API_KEY.isBlank()) {
            return Outcome.Failure(AppError.MissingApiKey("YOUTUBE_API_KEY"))
        }
        val region = Locale.getDefault().country.takeIf { it.length == 2 }
        val cacheKey = "${query.trim().lowercase()}|$region"
        cache.get(cacheKey)?.let { return Outcome.Success(it) }
        val result = call<List<YouTubeVideo>> {
            val found = api.search(
                query = query,
                part = "snippet",
                type = "video",
                categoryId = MUSIC_CATEGORY_ID,
                embeddable = "true", // only videos the owner allows to be embedded
                safeSearch = "moderate",
                maxResults = RESULT_COUNT,
                regionCode = region,
            ).items.filter { it.id?.videoId != null }
            if (found.isEmpty()) return@call emptyList()

            // One cheap extra request (1 quota unit) for durations and a second embeddable check.
            // If it fails the results are still shown, just without durations.
            val details = try {
                api.videos(ids = found.joinToString(",") { it.id?.videoId.orEmpty() }, part = "contentDetails,status")
                    .items.associateBy { it.id }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }

            found.mapNotNull { item ->
                val detail = details?.get(item.id?.videoId)
                when {
                    // Gone, private, not embeddable or blocked in this country: it would only show "unavailable".
                    details != null && (detail == null || !detail.isPlayableIn(region)) -> null
                    else -> item.toDomain(parseIsoDurationMs(detail?.contentDetails?.duration))
                }
            }
        }
        if (result is Outcome.Success) cache.put(cacheKey, result.value)
        return result
    }

    override suspend fun fetchMyChannel(accessToken: String): Outcome<YouTubeChannel?> = call {
        val snippet = api.myChannel(
            authorization = "Bearer $accessToken",
            part = "snippet",
            mine = true,
        ).items.firstOrNull()?.snippet
        snippet?.let { YouTubeChannel(title = it.title.decodeHtml(), thumbnailUrl = it.thumbnails.bestUrl()) }
    }

    private suspend fun <T> call(block: suspend () -> T): Outcome<T> =
        try {
            Outcome.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Outcome.Failure(AppError.NoInternet)
        } catch (e: HttpException) {
            Outcome.Failure(e.toAppError())
        } catch (e: SerializationException) {
            Outcome.Failure(AppError.Api("Unexpected response"))
        } catch (e: Exception) {
            Outcome.Failure(AppError.Unknown(e.message))
        }

    private fun HttpException.toAppError(): AppError {
        // Retrofit has already buffered error bodies, so reading this does no network I/O.
        val body = try {
            response()?.errorBody()?.string().orEmpty()
        } catch (e: Exception) {
            ""
        }
        return classifyYouTubeError(code(), body)
    }

    private companion object {
        const val MUSIC_CATEGORY_ID = "10"
        const val RESULT_COUNT = 20
        const val CACHE_TTL_MS = 10 * 60 * 1000L
    }
}
