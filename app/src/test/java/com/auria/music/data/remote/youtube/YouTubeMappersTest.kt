package com.auria.music.data.remote.youtube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeMappersTest {

    @Test fun parsesIsoDurations() {
        assertEquals(253_000L, parseIsoDurationMs("PT4M13S"))
        assertEquals(3_600_000L, parseIsoDurationMs("PT1H"))
        assertEquals(45_000L, parseIsoDurationMs("PT45S"))
    }

    @Test fun unreadableOrMissingDurationIsZero() {
        assertEquals(0L, parseIsoDurationMs(null))
        assertEquals(0L, parseIsoDurationMs(""))
        assertEquals(0L, parseIsoDurationMs("not a duration"))
        assertEquals(0L, parseIsoDurationMs("P0D")) // live streams report zero
    }

    @Test fun picksTheLargestThumbnailAvailable() {
        val thumbs = YouTubeThumbnailsDto(
            default = YouTubeThumbnailDto("d"),
            medium = YouTubeThumbnailDto("m"),
            high = YouTubeThumbnailDto("h"),
        )
        assertEquals("h", thumbs.bestUrl())
        assertEquals("m", thumbs.copy(high = null).bestUrl())
        assertEquals("d", thumbs.copy(high = null, medium = null).bestUrl())
        assertNull(YouTubeThumbnailsDto().bestUrl())
        assertNull((null as YouTubeThumbnailsDto?).bestUrl())
    }
}
