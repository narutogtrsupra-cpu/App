package com.auria.music.domain.model

import com.auria.music.domain.common.Outcome

/**
 * Results of one search. Each category carries its own [Outcome] so a failure in one
 * request (for example playlists) does not hide the categories that worked.
 */
data class SearchResults(
    val tracks: Outcome<List<Track>>,
    val artists: Outcome<List<Artist>>,
    val albums: Outcome<List<Album>>,
    val playlists: Outcome<List<OnlinePlaylist>>,
)
