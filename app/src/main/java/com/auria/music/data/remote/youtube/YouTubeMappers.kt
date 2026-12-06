package com.auria.music.data.remote.youtube

import androidx.core.text.HtmlCompat
import com.auria.music.domain.model.YouTubeVideo
import java.time.Duration

/** YouTube search titles contain HTML entities such as &amp; and &#39;. */
internal fun String.decodeHtml(): String =
    HtmlCompat.fromHtml(this, HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()

internal fun YouTubeThumbnailsDto?.bestUrl(): String? =
    this?.high?.url ?: this?.medium?.url ?: this?.default?.url

/** Parses an ISO 8601 duration such as PT4M13S. Returns 0 for live streams or anything unreadable. */
internal fun parseIsoDurationMs(value: String?): Long =
    try {
        if (value.isNullOrBlank()) 0L else Duration.parse(value).toMillis()
    } catch (e: Exception) {
        0L
    }

internal fun YouTubeSearchItemDto.toDomain(durationMs: Long): YouTubeVideo? {
    val videoId = id?.videoId ?: return null
    val details = snippet ?: return null
    return YouTubeVideo(
        id = videoId,
        title = details.title.decodeHtml(),
        channelTitle = details.channelTitle.decodeHtml(),
        thumbnailUrl = details.thumbnails.bestUrl(),
        durationMs = durationMs,
    )
}
