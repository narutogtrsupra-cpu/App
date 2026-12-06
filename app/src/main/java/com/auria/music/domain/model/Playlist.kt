package com.auria.music.domain.model

/** A user-made playlist as shown in lists. [coverUrl] is the artwork of its first song, if any. */
data class Playlist(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val coverUrl: String?,
)
