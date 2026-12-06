package com.auria.music.playback

import androidx.media3.common.C
import org.junit.Assert.assertEquals
import org.junit.Test

class FadeVolumeTest {

    private val song = 200_000L
    private val fade = 5_000L

    private fun volume(position: Long, duration: Long = song, fadeMs: Long = fade) =
        FadeController.fadeVolume(position, duration, fadeMs)

    @Test fun startsSilentAndRisesLinearly() {
        assertEquals(0f, volume(0), 0.0001f)
        assertEquals(0.5f, volume(2_500), 0.0001f)
        assertEquals(1f, volume(5_000), 0.0001f)
    }

    @Test fun staysFullInTheMiddle() {
        assertEquals(1f, volume(100_000), 0.0001f)
    }

    @Test fun fallsToSilenceAtTheEnd() {
        assertEquals(0.5f, volume(song - 2_500), 0.0001f)
        assertEquals(0f, volume(song), 0.0001f)
    }

    @Test fun fadeOffMeansFullVolume() {
        assertEquals(1f, volume(0, fadeMs = 0))
        assertEquals(1f, volume(song, fadeMs = 0))
    }

    @Test fun unknownOrZeroDurationIsNeverFaded() {
        assertEquals(1f, volume(0, duration = C.TIME_UNSET))
        assertEquals(1f, volume(0, duration = 0))
    }

    @Test fun shortSongFadeIsLimitedToHalfItsLength() {
        // 4 s song with a 10 s fade: effective fade is 2 s, so the middle is the loudest point.
        assertEquals(1f, FadeController.fadeVolume(2_000, 4_000, 10_000), 0.0001f)
        assertEquals(0.5f, FadeController.fadeVolume(1_000, 4_000, 10_000), 0.0001f)
    }

    @Test fun outOfRangePositionsAreClamped() {
        assertEquals(0f, volume(-500), 0.0001f)
        assertEquals(0f, volume(song + 1_000), 0.0001f)
    }
}
