package com.auria.music.domain.model

/**
 * A playlist published by a catalog provider. Not to be confused with the user's own
 * local playlists, which are added in Phase 10.
 */
data class OnlinePlaylist(
    val id: String,
    val name: String,
    val creator: String,
    val webUrl: String? = null,
    val source: TrackSource,
)
