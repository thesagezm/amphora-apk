//
//  LyricsSkeletonTest.kt
//  app
//
//  The lyrics panel's skeleton: the bars' widths and the sweep's
//  rhythm (the iOS values).
//

package dev.personal.amphora.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsSkeletonTest {

    @Test
    fun theBarsAreTheOnesTheIosDraws() {
        assertEquals(
            listOf(240, 270, 190, 260, 150, 230, 90),
            SKELETON_WIDTHS,
        )
    }

    @Test
    fun theBarsAreLyricHeight() {
        assertEquals(26, BAR_HEIGHT_DP)
    }

    @Test
    fun theSweepRunsOnTheOnPointFourSecondPeriod() {
        assertEquals(1_400, SHIMMER_PERIOD_MS)
    }

    @Test
    fun eachBarTrailsTheOneBeforeIt() {
        assertEquals(120, SHIMMER_STAGGER_MS)
    }
}
