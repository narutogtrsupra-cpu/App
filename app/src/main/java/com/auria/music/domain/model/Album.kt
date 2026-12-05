package com.auria.music.domain.model

data class Album(
    val id: String,
    val name: String,
    val artist: String,
    val artworkUrl: String? = null,
    val webUrl: String? = null,
    val source: TrackSource,
)
