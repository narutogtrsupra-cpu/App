package com.auria.music.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Database migrations. The SQL must match the entities exactly (Room checks it when the
 * database opens), so edit the entities and the matching migration together.
 */
object Migrations {

    /** Version 2 (Phase 10) adds liked songs and playlists. Existing search history is kept. */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `favorite_tracks` (" +
                    "`trackId` TEXT NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, " +
                    "`artistId` TEXT, `album` TEXT, `artworkUrl` TEXT, `durationMs` INTEGER NOT NULL, " +
                    "`streamUrl` TEXT, `webUrl` TEXT, `source` TEXT NOT NULL, `addedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`trackId`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `playlists` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `playlist_tracks` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `playlistId` INTEGER NOT NULL, " +
                    "`position` INTEGER NOT NULL, `trackId` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                    "`artist` TEXT NOT NULL, `artistId` TEXT, `album` TEXT, `artworkUrl` TEXT, " +
                    "`durationMs` INTEGER NOT NULL, `streamUrl` TEXT, `webUrl` TEXT, " +
                    "`source` TEXT NOT NULL, `addedAt` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_playlist_tracks_playlistId_trackId` " +
                    "ON `playlist_tracks` (`playlistId`, `trackId`)",
            )
        }
    }
}
