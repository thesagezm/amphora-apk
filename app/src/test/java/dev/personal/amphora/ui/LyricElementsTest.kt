//
//  LyricElementsTest.kt
//  app
//
//  The lyric list's rows: the instrumental gaps between the lines, and
//  the dots that fill as the gap passes.
//

package dev.personal.amphora.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pandoracore.LyricLine
import pandoracore.Lyrics

class LyricElementsTest {

    @Test
    fun aShortGapIsNotAnInstrumentalBreak() {
        val lyrics = Lyrics(
            lines = listOf(
                LyricLine(timestamp = 10.0, text = "one"),
                LyricLine(timestamp = 16.0, text = "two"),
            ),
        )
        val rows = LyricElements.elements(lyrics)
        assertEquals(2, rows.size)
        assertTrue(rows.all { it is LyricElement.Line })
    }

    @Test
    fun aLongGapDrawsItsOwnRow() {
        val lyrics = Lyrics(
            lines = listOf(
                LyricLine(timestamp = 10.0, text = "one"),
                LyricLine(timestamp = 30.0, text = "two"),
            ),
        )
        val rows = LyricElements.elements(lyrics)
        assertEquals(3, rows.size)
        val gap = rows[1] as LyricElement.Gap
        assertEquals(10.0, gap.start, 0.0001)
        assertEquals(30.0, gap.end, 0.0001)
        // The gap comes before the line that follows it.
        assertEquals(1, (rows[2] as LyricElement.Line).index)
    }

    @Test
    fun everyLineKeepsItsPlace() {
        val lyrics = Lyrics(
            lines = listOf(
                LyricLine(timestamp = 10.0, text = "one"),
                LyricLine(timestamp = 30.0, text = "two"),
                LyricLine(timestamp = 34.0, text = "three"),
            ),
        )
        val rows = LyricElements.elements(lyrics)
        val lines = rows.filterIsInstance<LyricElement.Line>()
        assertEquals(listOf(0, 1, 2), lines.map { it.index })
    }

    @Test
    fun theRowsHaveDistinctIdentities() {
        val lyrics = Lyrics(
            lines = listOf(
                LyricLine(timestamp = 10.0, text = "one"),
                LyricLine(timestamp = 30.0, text = "two"),
            ),
        )
        val ids = LyricElements.elements(lyrics).map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun theGapFillsAcrossItsWindow() {
        assertEquals(0.0, LyricElements.gapProgress(now = 10.0, start = 10.0, end = 30.0), 0.0001)
        assertEquals(0.5, LyricElements.gapProgress(now = 20.0, start = 10.0, end = 30.0), 0.0001)
        assertEquals(1.0, LyricElements.gapProgress(now = 30.0, start = 10.0, end = 30.0), 0.0001)
        // Outside the window the fill stays at its ends.
        assertEquals(0.0, LyricElements.gapProgress(now = 0.0, start = 10.0, end = 30.0), 0.0001)
        assertEquals(1.0, LyricElements.gapProgress(now = 90.0, start = 10.0, end = 30.0), 0.0001)
    }

    @Test
    fun theDotsRestUntilTheirThirdArrives() {
        // At the start every dot rests at a quarter.
        assertEquals(0.25f, LyricElements.dotOpacity(0.0, index = 0), 0.0001f)
        assertEquals(0.25f, LyricElements.dotOpacity(0.0, index = 2), 0.0001f)
        // A sixth of the way through, the first dot is half filled.
        assertEquals(0.5f, LyricElements.dotOpacity(1.0 / 6.0, index = 0), 0.0001f)
        // A third of the way through, the first dot is saturated and
        // the second has begun.
        assertEquals(1f, LyricElements.dotOpacity(1.0 / 3.0, index = 0), 0.0001f)
        assertEquals(0.25f, LyricElements.dotOpacity(1.0 / 3.0, index = 1), 0.0001f)
        // At the end all three are saturated.
        assertEquals(1f, LyricElements.dotOpacity(1.0, index = 0), 0.0001f)
        assertEquals(1f, LyricElements.dotOpacity(1.0, index = 2), 0.0001f)
    }
}
