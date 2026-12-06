package com.auria.music.domain.repository

import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Track

/** Music files stored on the device itself. They play offline and never touch the network. */
interface LocalMusicRepository {
    /**
     * Reads the device's media index and returns the songs found, sorted by title.
     * Needs the audio permission; without it the result is a failure, not a crash.
     */
    suspend fun scan(): Outcome<List<Track>>
}
