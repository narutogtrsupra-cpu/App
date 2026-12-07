package com.auria.music.data.remote.youtube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeAvailabilityTest {

    private fun video(
        embeddable: Boolean? = true,
        privacy: String? = "public",
        upload: String? = "processed",
        restriction: YouTubeRegionRestrictionDto? = null,
    ) = YouTubeVideoDto(
        id = "abcdefghijk",
        contentDetails = YouTubeContentDetailsDto(duration = "PT3M", regionRestriction = restriction),
        status = YouTubeStatusDto(embeddable = embeddable, privacyStatus = privacy, uploadStatus = upload),
    )

    @Test fun normalPublicEmbeddableVideoIsPlayable() {
        assertTrue(video().isPlayableIn("IN"))
        assertTrue(video().isPlayableIn(null))
    }

    @Test fun notEmbeddablePrivateOrUnprocessedAreHidden() {
        assertFalse(video(embeddable = false).isPlayableIn("IN"))
        assertFalse(video(privacy = "private").isPlayableIn("IN"))
        assertFalse(video(privacy = "unlisted").isPlayableIn("IN"))
        assertFalse(video(upload = "uploaded").isPlayableIn("IN"))
    }

    @Test fun missingStatusFieldsDoNotHideAVideo() {
        assertTrue(video(embeddable = null, privacy = null, upload = null).isPlayableIn("IN"))
        assertTrue(YouTubeVideoDto(id = "x").isPlayableIn("IN"))
    }

    @Test fun blockedRegionIsHiddenOnlyThere() {
        val blocked = YouTubeRegionRestrictionDto(blocked = listOf("DE", "in"))
        assertFalse(video(restriction = blocked).isPlayableIn("IN"))
        assertFalse(video(restriction = blocked).isPlayableIn("de"))
        assertTrue(video(restriction = blocked).isPlayableIn("US"))
    }

    @Test fun allowedListHidesEverywhereElse() {
        val allowed = YouTubeRegionRestrictionDto(allowed = listOf("US", "GB"))
        assertTrue(video(restriction = allowed).isPlayableIn("us"))
        assertFalse(video(restriction = allowed).isPlayableIn("IN"))
    }

    @Test fun unknownRegionSkipsTheRegionCheck() {
        val blocked = YouTubeRegionRestrictionDto(blocked = listOf("IN"))
        assertTrue(video(restriction = blocked).isPlayableIn(null))
    }

    @Test fun topicSuffixIsRemovedFromChannelNames() {
        assertEquals("Cavetown", cleanChannelName("Cavetown - Topic"))
        assertEquals("Cavetown", cleanChannelName("Cavetown - topic"))
        assertEquals("Cavetown", cleanChannelName("  Cavetown - Topic  "))
    }

    @Test fun realChannelNamesAreKept() {
        assertEquals("Topic Records", cleanChannelName("Topic Records"))
        assertEquals("- Topic", cleanChannelName("- Topic"))
        assertEquals("Arctic Monkeys", cleanChannelName("Arctic Monkeys"))
    }

    @Test fun cacheReturnsFreshEntriesAndExpiresOldOnes() {
        var now = 0L
        val cache = TimedCache<String, Int>(maxSize = 5, ttlMs = 1_000, clock = { now })
        assertNull(cache.get("a"))
        cache.put("a", 1)
        now = 999
        assertEquals(1, cache.get("a"))
        now = 1_000
        assertNull(cache.get("a"))
    }

    @Test fun cacheDropsTheLeastRecentlyUsedEntryWhenFull() {
        val cache = TimedCache<String, Int>(maxSize = 2, ttlMs = 10_000, clock = { 0L })
        cache.put("a", 1)
        cache.put("b", 2)
        cache.get("a") // "b" is now the least recently used
        cache.put("c", 3)
        assertEquals(1, cache.get("a"))
        assertNull(cache.get("b"))
        assertEquals(3, cache.get("c"))
    }
}
