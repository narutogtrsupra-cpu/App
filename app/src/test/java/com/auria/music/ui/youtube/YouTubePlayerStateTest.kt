package com.auria.music.ui.youtube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class YouTubePlayerStateTest {

    private fun run(vararg events: PlayerEvent): PlayerState =
        events.fold(PlayerState.Loading as PlayerState, ::reducePlayerState)

    @Test fun startsLoadingThenBecomesReady() {
        assertEquals(PlayerState.Ready, run(PlayerEvent.Ready))
    }

    @Test fun documentedErrorCodesMapToFailures() {
        assertEquals(PlayerFailure.InvalidVideo, failureForErrorCode(2))
        assertEquals(PlayerFailure.PlayerError, failureForErrorCode(5))
        assertEquals(PlayerFailure.Unavailable, failureForErrorCode(100)) // removed or private
        assertEquals(PlayerFailure.EmbeddingRestricted, failureForErrorCode(101))
        assertEquals(PlayerFailure.EmbeddingRestricted, failureForErrorCode(150)) // also region restrictions
        assertEquals(PlayerFailure.MissingReferrer, failureForErrorCode(153))
        assertEquals(PlayerFailure.PlayerError, failureForErrorCode(999)) // unknown codes never crash
    }

    @Test fun unavailableVideoShowsFailureNotLoading() {
        assertEquals(PlayerState.Failed(PlayerFailure.Unavailable), run(PlayerEvent.Error(100)))
        assertEquals(PlayerState.Failed(PlayerFailure.EmbeddingRestricted), run(PlayerEvent.Error(150)))
    }

    @Test fun pageLoadFailureBeforeReadyIsAFailure() {
        assertEquals(PlayerState.Failed(PlayerFailure.LoadFailed), run(PlayerEvent.PageLoadFailed))
    }

    @Test fun lateLoadErrorsDoNotCoverWorkingVideo() {
        assertEquals(PlayerState.Ready, run(PlayerEvent.Ready, PlayerEvent.PageLoadFailed))
        assertEquals(PlayerState.Ready, run(PlayerEvent.Ready, PlayerEvent.TimedOut))
    }

    @Test fun timeoutOnlyAppliesWhileLoading() {
        assertEquals(PlayerState.Failed(PlayerFailure.Timeout), run(PlayerEvent.TimedOut))
        assertEquals(
            PlayerState.Failed(PlayerFailure.Unavailable),
            run(PlayerEvent.Error(100), PlayerEvent.TimedOut),
        )
    }

    @Test fun retryReturnsToLoadingOnlyFromFailure() {
        assertEquals(PlayerState.Loading, run(PlayerEvent.Error(5), PlayerEvent.Retry))
        assertEquals(PlayerState.Ready, run(PlayerEvent.Ready, PlayerEvent.Retry))
        assertEquals(PlayerState.Ready, run(PlayerEvent.Error(5), PlayerEvent.Retry, PlayerEvent.Ready))
    }

    @Test fun readyAfterFailureIsIgnoredUntilRetry() {
        assertEquals(PlayerState.Failed(PlayerFailure.Unavailable), run(PlayerEvent.Error(100), PlayerEvent.Ready))
    }

    @Test fun videoIdsAreValidated() {
        assertTrue(VideoIdPattern.matches("dQw4w9WgXcQ"))
        assertFalse(VideoIdPattern.matches("short"))
        assertFalse(VideoIdPattern.matches("abc'def<ghi"))
    }

    @Test fun playerHtmlUsesOnlyTheOfficialIframeApiAndRejectsUnsafeInput() {
        val html = playerHtml("dQw4w9WgXcQ", "com.auria.music")
        assertTrue(html.contains("https://www.youtube.com/iframe_api"))
        assertTrue(html.contains("videoId: 'dQw4w9WgXcQ'"))
        assertTrue(html.contains("origin: 'https://com.auria.music'"))
        assertTrue(html.contains("fs: 0"))
        try {
            playerHtml("x'+alert(1)+'", "com.auria.music")
            fail("expected rejection")
        } catch (e: IllegalArgumentException) {
            // expected
        }
        try {
            playerHtml("dQw4w9WgXcQ", "com.x';alert(1);'")
            fail("expected rejection")
        } catch (e: IllegalArgumentException) {
            // expected
        }
    }
}
