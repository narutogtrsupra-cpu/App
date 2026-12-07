package com.auria.music.data.repository

import com.auria.music.BuildConfig
import com.auria.music.data.remote.jamendo.JamendoApi
import com.auria.music.data.remote.jamendo.toAppError
import com.auria.music.data.remote.safeApiCall
import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Track
import com.auria.music.domain.model.TrackSource
import com.auria.music.domain.repository.LyricsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/**
 * Lyrics come only from Jamendo's own API (text the artists supplied). Songs from other sources,
 * such as files on the device, have no licensed lyrics service here, so they report "no lyrics"
 * instead of guessing.
 */
@Singleton
class LyricsRepositoryImpl @Inject constructor(
    private val api: JamendoApi,
) : LyricsRepository {

    override suspend fun lyricsFor(track: Track): Outcome<String?> {
        if (track.source != TrackSource.Jamendo) return Outcome.Success(null)
        if (BuildConfig.JAMENDO_CLIENT_ID.isBlank()) {
            return Outcome.Failure(AppError.MissingApiKey("JAMENDO_CLIENT_ID"))
        }
        val id = track.id.removePrefix("jamendo:")
        return when (val outcome = safeApiCall { api.trackLyrics(id) }) {
            is Outcome.Failure -> outcome
            is Outcome.Success -> {
                val error = outcome.value.headers.toAppError()
                if (error != null) {
                    Outcome.Failure(error)
                } else {
                    Outcome.Success(outcome.value.results.firstOrNull()?.lyrics.asLyricsText())
                }
            }
        }
    }

    /** Only a plain, non-empty JSON string counts as lyrics; anything else is treated as "none". */
    private fun JsonElement?.asLyricsText(): String? {
        val primitive = this as? JsonPrimitive ?: return null
        if (!primitive.isString) return null
        return primitive.content.replace("\r\n", "\n").trim().ifBlank { null }
    }
}
