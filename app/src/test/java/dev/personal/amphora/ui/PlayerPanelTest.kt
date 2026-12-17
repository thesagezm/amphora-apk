//
//  PlayerPanelTest.kt
//  app
//
//  The player's flexible region and the curve it rides on.
//

package dev.personal.amphora.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerPanelTest {

    @Test
    fun theRideLastsFourHundredAndTwentyMilliseconds() {
        assertEquals(420, PlayerPanel.ANIMATION_MS)
    }

    @Test
    fun theArtworkSinksToNinetySixPercent() {
        assertEquals(0.96f, PlayerPanel.ARTWORK_SCALE, 0f)
    }

    @Test
    fun theChromeFadesOverAQuarterSecond() {
        assertEquals(250, PlayerPanel.CHROME_FADE_MS)
    }

    @Test
    fun theCoverOwnsTheRegionWhenNoPanelIsOpen() {
        assertEquals(
            PlayerRegion.Artwork,
            PlayerPanel.region(isShowingLyrics = false, isShowingQueue = false),
        )
    }

    @Test
    fun thePanelsAreExclusive() {
        assertEquals(
            PlayerRegion.Lyrics,
            PlayerPanel.region(isShowingLyrics = true, isShowingQueue = false),
        )
        assertEquals(
            PlayerRegion.Queue,
            PlayerPanel.region(isShowingLyrics = false, isShowingQueue = true),
        )
        // The lyrics win when both are asked for: the region's face is
        // one at a time, never two.
        assertEquals(
            PlayerRegion.Lyrics,
            PlayerPanel.region(isShowingLyrics = true, isShowingQueue = true),
        )
    }

    @Test
    fun theCurveIsTheIosTimingCurve() {
        // The control points are (0.215, 0.61) and (0.355, 1); the
        // curve runs from (0, 0) to (1, 1) and climbs early.
        assertEquals(0f, PlayerPanel.Easing.transform(0f), 0.0001f)
        assertEquals(1f, PlayerPanel.Easing.transform(1f), 0.0001f)
        assertEquals(0.60f, PlayerPanel.Easing.transform(0.25f), 0.01f)
        assertEquals(0.875f, PlayerPanel.Easing.transform(0.5f), 0.01f)
    }
}
