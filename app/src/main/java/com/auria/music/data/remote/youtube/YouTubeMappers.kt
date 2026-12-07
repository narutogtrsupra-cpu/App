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
        channelTitle = cleanChannelName(details.channelTitle.decodeHtml()),
        thumbnailUrl = details.thumbnails.bestUrl(),
        durationMs = durationMs,
    )
}

/**
 * YouTube's auto-generated music channels are named "Artist - Topic". The artist is the part before it,
 * so that is what is shown. Real channel names (including ones that merely contain "Topic") are kept.
 */
internal fun cleanChannelName(name: String): String {
    val suffix = " - Topic"
    val trimmed = name.trim()
    return if (trimmed.endsWith(suffix, ignoreCase = true) && trimmed.length > suffix.length) {
        trimmed.dropLast(suffix.length).trim()
    } else {
        trimmed
    }
}

/**
 * True when the embedded player is expected to be able to play this video for a viewer in [region]
 * (a two-letter country code, or null when unknown, in which case no region check is made).
 * Videos that are not embeddable, not public, still processing, or blocked in the region are not shown,
 * because they would only open as "Video unavailable".
 */
internal fun YouTubeVideoDto.isPlayableIn(region: String?): Boolean {
    if (status?.embeddable == false) return false
    status?.privacyStatus?.let { if (it != "public") return false }
    status?.uploadStatus?.let { if (it != "processed") return false }
    val country = region?.uppercase()
    val restriction = contentDetails?.regionRestriction
    if (country != null && restriction != null) {
        if (restriction.blocked?.any { it.uppercase() == country } == true) return false
        val allowed = restriction.allowed
        if (allowed != null && allowed.none { it.uppercase() == country }) return false
    }
    return true
}
