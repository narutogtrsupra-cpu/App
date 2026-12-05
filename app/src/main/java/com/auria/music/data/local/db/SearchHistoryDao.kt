package com.auria.music.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchHistoryDao {

    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SearchHistoryEntity>>

    /** Recent searches that start with [prefix] (case-insensitive), newest first. */
    @Query(
        "SELECT * FROM search_history WHERE `query` LIKE :prefix || '%' ESCAPE '\\' " +
            "ORDER BY searchedAt DESC LIMIT :limit",
    )
    suspend fun findByPrefix(prefix: String, limit: Int): List<SearchHistoryEntity>

    @Upsert
    suspend fun upsert(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE `query` = :query")
    suspend fun delete(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clear()
}
