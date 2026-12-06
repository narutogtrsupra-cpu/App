package com.auria.music.domain.repository

import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Track

interface LyricsRepository {
    /**
     * Plain-text lyrics for [track] from a licensed source, or Success(null) when there are none
     * (or the song's source has no lyrics service). Never throws for ordinary failures.
     */
    suspend fun lyricsFor(track: Track): Outcome<String?>
}
