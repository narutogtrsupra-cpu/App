package com.auria.music.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One remembered search. The query is the key, so searching again only refreshes its timestamp. */
@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long,
)
