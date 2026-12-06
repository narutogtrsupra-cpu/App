package com.auria.music.data.remote.jamendo

import com.auria.music.domain.model.TrackSource
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JamendoMappersTest {

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }

    private fun track(
        id: String = "7",
        audio: String = "https://example.com/a.mp3",
        allowed: Boolean = true,
    ) = JamendoTrackDto(
        id = id, name = "Song", duration = 125, artistId = "9", artistName = "Band",
        albumName = "Album", image = "https://example.com/i.jpg", audio = audio,
        shareurl = "https://www.jamendo.com/track/7", audiodownload = "https://example.com/d.mp3",
        audioDownloadAllowed = allowed,
    )

    @Test fun mapsAllFields() {
        val t = track().toDomain()!!
        assertEquals("jamendo:7", t.id)
        assertEquals("Song", t.title)
        assertEquals("Band", t.artist)
        assertEquals(125_000L, t.durationMs)
        assertEquals(TrackSource.Jamendo, t.source)
        assertEquals("https://example.com/d.mp3", t.downloadUrl)
    }

    @Test fun dropsTracksThatCannotBePlayed() {
        assertNull(track(audio = "").toDomain())
        assertNull(track(id = "").toDomain())
    }

    @Test fun downloadLinkOnlyWhenArtistAllowsIt() {
        assertNull(track(allowed = false).toDomain()!!.downloadUrl)
    }

    @Test fun blankNamesGetFallbacks() {
        val t = track().copy(name = "", artistName = "").toDomain()!!
        assertEquals("Unknown title", t.title)
        assertEquals("Unknown artist", t.artist)
    }

    @Test fun parsesARealShapedResponseWithMissingAndExtraFields() {
        val body = """
            {"headers":{"status":"success","code":0,"warnings":"","extra":1},
             "results":[{"id":"1","name":"A","duration":60,"audio":"https://x/a.mp3","unknown_field":true},
                        {"id":"2","name":"B","audio":null}]}
        """.trimIndent()
        val parsed = json.decodeFromString<JamendoResponse<JamendoTrackDto>>(body)
        assertEquals(0, parsed.headers.code)
        assertEquals(2, parsed.results.size)
        // The second song has audio = null, which coerces to "" and is therefore dropped.
        assertEquals(listOf("jamendo:1"), parsed.results.mapNotNull { it.toDomain()?.id })
    }
}
