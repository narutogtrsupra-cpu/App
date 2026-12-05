package com.auria.music.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * The app's single Room database. Later phases add tables (playlists, favorites,
 * listening history, local files) by adding entities here and bumping [version] with a migration.
 * The schema is exported to app/schemas so migrations can be tested.
 */
@Database(
    entities = [SearchHistoryEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AuriaDatabase : RoomDatabase() {
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        const val NAME = "auria.db"
    }
}
