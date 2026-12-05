package com.auria.music.domain.repository

import kotlinx.coroutines.flow.Flow

/** Remembers what the user searched for. Database failures never propagate: they degrade to "no history". */
interface SearchHistoryRepository {
    /** Most recent searches first. */
    fun observeRecent(limit: Int = 10): Flow<List<String>>

    /** Recent searches starting with [prefix], for typing suggestions. */
    suspend fun matching(prefix: String, limit: Int = 4): List<String>

    suspend fun add(query: String)
    suspend fun remove(query: String)
    suspend fun clear()
}
