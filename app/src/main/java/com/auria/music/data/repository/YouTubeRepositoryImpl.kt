package com.auria.music.data.repository

import com.auria.music.BuildConfig
import com.auria.music.data.remote.youtube.YouTubeApi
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
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

@Singleton
class YouTubeRepositoryImpl @Inject constructor(
    private val api: YouTubeApi,
) : YouTubeRepository {

    override suspend fun searchVideos(query: String): Outcome<List<YouTubeVideo>> {
        if (BuildConfig.YOUTUBE_API_KEY.isBlank()) {
            return Outcome.Failure(AppError.MissingApiKey("YOUTUBE_API_KEY"))
        }
        return call {
            val found = api.search(
                query = query,
                part = "snippet",
                type = "video",
                categoryId = MUSIC_CATEGORY_ID,
                embeddable = "true", // only videos the owner allows to be embedded
                safeSearch = "moderate",
                maxResults = RESULT_COUNT,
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
                    details != null && (detail == null || detail.status?.embeddable == false) -> null
                    else -> item.toDomain(parseIsoDurationMs(detail?.contentDetails?.duration))
                }
            }
        }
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
        return if (code() == 403 && body.contains("quotaExceeded")) {
            AppError.QuotaExceeded
        } else {
            AppError.Api("HTTP ${code()}")
        }
    }

    private companion object {
        const val MUSIC_CATEGORY_ID = "10"
        const val RESULT_COUNT = 20
    }
}
