//
//  LyricsIdleTest.kt
//  app
//
//  The lyrics mode's idle clock: how long the chrome waits, and when
//  it is allowed to fade.
//

package dev.personal.amphora.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsIdleTest {

    @Test
    fun theChromeWaitsFiveSeconds() {
        assertEquals(5_000L, LyricsIdle.IDLE_AFTER_MS)
    }

    @Test
    fun outsideTheLyricsTheChromeIsAlwaysThere() {
        assertTrue(
            LyricsIdle.controlsVisible(isShowingLyrics = false, areControlsHidden = true),
        )
        assertTrue(
            LyricsIdle.controlsVisible(isShowingLyrics = false, areControlsHidden = false),
        )
    }

    @Test
    fun insideTheLyricsTheChromeFollowsTheIdleClock() {
        assertTrue(
            LyricsIdle.controlsVisible(isShowingLyrics = true, areControlsHidden = false),
        )
        assertFalse(
            LyricsIdle.controlsVisible(isShowingLyrics = true, areControlsHidden = true),
        )
    }
}
