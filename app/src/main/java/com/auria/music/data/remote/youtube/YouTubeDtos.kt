package com.auria.music.data.remote.youtube

import kotlinx.serialization.Serializable

@Serializable
data class YouTubeSearchDto(val items: List<YouTubeSearchItemDto> = emptyList())

@Serializable
data class YouTubeSearchItemDto(
    val id: YouTubeIdDto? = null,
    val snippet: YouTubeSnippetDto? = null,
)

@Serializable
data class YouTubeIdDto(val videoId: String? = null)

@Serializable
data class YouTubeSnippetDto(
    val title: String = "",
    val channelTitle: String = "",
    val thumbnails: YouTubeThumbnailsDto? = null,
)

@Serializable
data class YouTubeThumbnailsDto(
    val default: YouTubeThumbnailDto? = null,
    val medium: YouTubeThumbnailDto? = null,
    val high: YouTubeThumbnailDto? = null,
)

@Serializable
data class YouTubeThumbnailDto(val url: String? = null)

@Serializable
data class YouTubeVideosDto(val items: List<YouTubeVideoDto> = emptyList())

@Serializable
data class YouTubeVideoDto(
    val id: String = "",
    val contentDetails: YouTubeContentDetailsDto? = null,
    val status: YouTubeStatusDto? = null,
)

@Serializable
data class YouTubeContentDetailsDto(
    val duration: String? = null,
    val regionRestriction: YouTubeRegionRestrictionDto? = null,
)

/** Countries where a video is allowed or blocked. At most one of the two lists is present. */
@Serializable
data class YouTubeRegionRestrictionDto(
    val allowed: List<String>? = null,
    val blocked: List<String>? = null,
)

@Serializable
data class YouTubeStatusDto(
    val embeddable: Boolean? = null,
    val privacyStatus: String? = null,
    val uploadStatus: String? = null,
)

@Serializable
data class YouTubeChannelsDto(val items: List<YouTubeChannelDto> = emptyList())

@Serializable
data class YouTubeChannelDto(val snippet: YouTubeSnippetDto? = null)
