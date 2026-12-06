package com.auria.music.data.local.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryDaoTest {

    private lateinit var db: AuriaDatabase
    private lateinit var dao: LibraryDao

    @Before fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AuriaDatabase::class.java).build()
        dao = db.libraryDao()
    }

    @After fun tearDown() = db.close()

    private fun favorite(id: String, at: Long = 1L) = FavoriteTrackEntity(
        trackId = id, title = "T$id", artist = "A", artistId = null, album = null, artworkUrl = null,
        durationMs = 1000, streamUrl = "https://x/$id", webUrl = null, source = "Jamendo", addedAt = at,
    )

    private fun playlistTrack(id: String) = PlaylistTrackEntity(
        playlistId = 0, position = 0, trackId = id, title = "T$id", artist = "A", artistId = null,
        album = null, artworkUrl = "art-$id", durationMs = 1000, streamUrl = "https://x/$id",
        webUrl = null, source = "Jamendo", addedAt = 1L,
    )

    @Test fun toggleFavoriteAddsThenRemoves() = runBlocking {
        assertTrue(dao.toggleFavorite(favorite("1")))
        assertEquals(listOf("1"), dao.observeFavoriteIds().first())
        assertFalse(dao.toggleFavorite(favorite("1")))
        assertEquals(emptyList<String>(), dao.observeFavoriteIds().first())
    }

    @Test fun favoritesAreNewestFirst() = runBlocking {
        dao.insertFavorite(favorite("old", at = 1))
        dao.insertFavorite(favorite("new", at = 2))
        assertEquals(listOf("new", "old"), dao.observeFavorites().first().map { it.trackId })
    }

    @Test fun appendTracksNumbersPositionsAndSkipsDuplicates() = runBlocking {
        val id = dao.insertPlaylist(PlaylistEntity(name = "Mix", createdAt = 1, updatedAt = 1))
        assertEquals(2, dao.appendTracks(id, listOf(playlistTrack("a"), playlistTrack("b")), now = 5))
        // "b" is already there, "c" is new.
        assertEquals(1, dao.appendTracks(id, listOf(playlistTrack("b"), playlistTrack("c")), now = 6))

        val rows = dao.observePlaylistTracks(id).first()
        assertEquals(listOf("a", "b", "c"), rows.map { it.trackId })
        assertEquals(listOf(0, 1, 2), rows.map { it.position })

        val overview = dao.observePlaylist(id).first()!!
        assertEquals(3, overview.trackCount)
        assertEquals("art-a", overview.coverUrl)
    }

    @Test fun removingATrackKeepsTheRestInOrder() = runBlocking {
        val id = dao.insertPlaylist(PlaylistEntity(name = "Mix", createdAt = 1, updatedAt = 1))
        dao.appendTracks(id, listOf(playlistTrack("a"), playlistTrack("b"), playlistTrack("c")), now = 2)
        dao.removeTrack(id, "b", now = 3)
        assertEquals(listOf("a", "c"), dao.observePlaylistTracks(id).first().map { it.trackId })
    }

    @Test fun deletingAPlaylistDeletesItsTracks() = runBlocking {
        val id = dao.insertPlaylist(PlaylistEntity(name = "Mix", createdAt = 1, updatedAt = 1))
        dao.appendTracks(id, listOf(playlistTrack("a")), now = 2)
        dao.deletePlaylist(id)
        assertEquals(emptyList<PlaylistTrackEntity>(), dao.observePlaylistTracks(id).first())
        assertEquals(emptyList<Long>(), dao.observePlaylistIdsContaining("a").first())
    }
}
