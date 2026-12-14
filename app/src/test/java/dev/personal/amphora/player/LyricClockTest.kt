//
//  LyricClockTest.kt
//  app
//
//  The interpolated lyrics clock (iOS's `LyricClock`), covered without
//  a player: the reading, the drift, the clamp and the offset.
//

package dev.personal.amphora.player

import org.junit.Assert.assertEquals
import org.junit.Test

class LyricClockTest {

    @Test
    fun aPausedPlayerHoldsItsReading() {
        assertEquals(
            12.0,
            LyricClock.elapsed(now = 5_000L, elapsed = 12.0, sampledAt = 1_000L, isPlaying = false),
            0.0001,
        )
    }

    @Test
    fun aPlayingPlayerSpreadsTheReadingAcrossTheFrames() {
        // The reading was taken 200 ms ago: the clock is 200 ms ahead
        // of it, so the line changes when the line changes.
        assertEquals(
            12.2,
            LyricClock.elapsed(now = 1_200L, elapsed = 12.0, sampledAt = 1_000L, isPlaying = true),
            0.0001,
        )
    }

    @Test
    fun aStaleReadingNeverRacesAheadOfTheAudio() {
        // Ten seconds since the reading: the clock holds at one second
        // of drift (the app was suspended, or playback stalled).
        assertEquals(
            13.0,
            LyricClock.elapsed(now = 11_000L, elapsed = 12.0, sampledAt = 1_000L, isPlaying = true),
            0.0001,
        )
    }

    @Test
    fun aClockThatMovedBackNeverRewindsTheLyrics() {
        assertEquals(
            12.0,
            LyricClock.elapsed(now = 500L, elapsed = 12.0, sampledAt = 1_000L, isPlaying = true),
            0.0001,
        )
    }

    @Test
    fun aReadingWithoutAStampIsTakenAsIs() {
        assertEquals(
            12.0,
            LyricClock.elapsed(now = 9_000L, elapsed = 12.0, sampledAt = 0L, isPlaying = true),
            0.0001,
        )
    }

    @Test
    fun theOffsetRidesTheLyricsOnly() {
        // A provider whose sync runs ahead: the offset delays the
        // lyrics (the audio is untouched — it never reaches this seam).
        assertEquals(
            13.2,
            LyricClock.elapsed(
                now = 1_200L,
                elapsed = 12.0,
                sampledAt = 1_000L,
                isPlaying = true,
                offset = 1.0,
            ),
            0.0001,
        )
        assertEquals(
            11.2,
            LyricClock.elapsed(
                now = 1_200L,
                elapsed = 12.0,
                sampledAt = 1_000L,
                isPlaying = true,
                offset = -1.0,
            ),
            0.0001,
        )
    }
}
