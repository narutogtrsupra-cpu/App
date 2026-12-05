package com.auria.music.domain.model

data class Artist(
    val id: String,
    val name: String,
    val imageUrl: String? = null,
    val webUrl: String? = null,
    val source: TrackSource,
)
