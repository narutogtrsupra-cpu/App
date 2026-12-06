package com.auria.music.data.local.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Builds a version 1 database by hand (only the search_history table existed then), opens it with the
 * real [AuriaDatabase] and [Migrations.MIGRATION_1_2], and checks that old data survives. Room itself
 * validates the migrated tables against the entities when the database opens, so a SQL mismatch fails here.
 *
 * Written without MigrationTestHelper because that needs exported schema JSON files, which are not
 * committed to the repository.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "migration-test.db"

    @Before fun setUp() {
        context.deleteDatabase(name)
    }

    @After fun tearDown() {
        context.deleteDatabase(name)
    }

    private fun createVersion1() {
        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `search_history` (`query` TEXT NOT NULL, `searchedAt` INTEGER NOT NULL, PRIMARY KEY(`query`))")
                db.execSQL("INSERT INTO search_history (`query`, searchedAt) VALUES ('jazz', 100)")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(callback).build(),
        )
        helper.writableDatabase.close()
        helper.close()
    }

    @Test fun migrationFrom1To2KeepsHistoryAndAddsLibraryTables() = runBlocking {
        createVersion1()

        val db = Room.databaseBuilder(context, AuriaDatabase::class.java, name)
            .addMigrations(Migrations.MIGRATION_1_2)
            .build()
        try {
            // Opening and querying triggers the migration and Room's schema validation.
            val history = db.query("SELECT `query` FROM search_history", null)
            history.use {
                assertEquals(1, it.count)
                it.moveToFirst()
                assertEquals("jazz", it.getString(0))
            }
            assertEquals(emptyList<FavoriteTrackEntity>(), db.libraryDao().observeFavorites().first())
            assertEquals(emptyList<PlaylistRow>(), db.libraryDao().observePlaylists().first())
        } finally {
            db.close()
        }
    }
}
