package com.auria.music.domain.model

/** Where a track comes from. Decides which playback engine handles it (Phase 8). */
enum class TrackSource { Jamendo, Local, YouTube }

data class Track(
    /** Globally unique: "<source>:<sourceId>", for example "jamendo:1234". */
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String? = null,
    val album: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    /** Direct audio URL for Media3, when the source permits streaming. */
    val streamUrl: String? = null,
    /** Page for this track on the provider's site (used for attribution links). */
    val webUrl: String? = null,
    /**
     * Provider's own download link, set only when the artist allows downloads. It is opened in the
     * browser; the app never downloads or caches the file itself.
     */
    val downloadUrl: String? = null,
    val source: TrackSource,
)
