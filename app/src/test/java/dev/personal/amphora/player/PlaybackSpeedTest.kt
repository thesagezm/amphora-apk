//
//  PlaybackSpeedTest.kt
//  app
//
//  The playback-speed rules (iOS's `setPlaybackRate` /
//  `applyPlaybackRate`), covered without a player.
//

package dev.personal.amphora.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackSpeedTest {

    @Test
    fun rateIsClampedIntoTheRenderableRange() {
        assertEquals(0.5f, PlaybackSpeed.clamp(0.1f), 0.0001f)
        assertEquals(2f, PlaybackSpeed.clamp(3f), 0.0001f)
        assertEquals(1.25f, PlaybackSpeed.clamp(1.25f), 0.0001f)
    }

    @Test
    fun aLiveStreamIsPinnedToNormalSpeed() {
        assertEquals(1f, PlaybackSpeed.effective(1.5f, isRadio = true), 0.0001f)
        assertEquals(1f, PlaybackSpeed.effective(0.5f, isRadio = true), 0.0001f)
    }

    @Test
    fun aSongPlaysAtTheStoredRate() {
        assertEquals(1.5f, PlaybackSpeed.effective(1.5f, isRadio = false), 0.0001f)
        // Even an out-of-range stored rate is clamped before it reaches
        // the engine.
        assertEquals(2f, PlaybackSpeed.effective(4f, isRadio = false), 0.0001f)
    }

    @Test
    fun theOfferedRatesAreTheOnesIOSOffers() {
        assertEquals(
            listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f),
            PlaybackSpeed.rates,
        )
    }

    @Test
    fun theRateReadsAsTheUserExpects() {
        assertEquals("1×", PlaybackSpeed.label(1f))
        assertEquals("2×", PlaybackSpeed.label(2f))
        assertEquals("1.25×", PlaybackSpeed.label(1.25f))
        assertEquals("0.75×", PlaybackSpeed.label(0.75f))
    }
}
