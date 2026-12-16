//
//  LyricScrollTest.kt
//  app
//
//  BitChord's lyric scroll engine: the run-up (the panel scrolls to
//  the line that will sing within the lead window) and the browse
//  resume.
//

package dev.personal.amphora.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pandoracore.LyricLine
import pandoracore.Lyrics

class LyricScrollTest {

    private val lyrics = Lyrics(
        lines = listOf(
            LyricLine(timestamp = 10.0, text = "one"),
            LyricLine(timestamp = 14.0, text = "two"),
            LyricLine(timestamp = 18.0, text = "three"),
        ),
    )

    @Test
    fun theRunUpIsShort() {
        assertEquals(0.45, LyricScroll.LEAD_SECONDS, 0.0001)
    }

    @Test
    fun theBrowseResumesAfterFiveIdleSeconds() {
        assertEquals(5_000L, LyricScroll.RESUME_AFTER_MS)
    }

    @Test
    fun thePanelScrollsToTheLineThatIsAboutToSing() {
        // At 9.7 s nothing has sung yet, but the first line is only
        // 0.3 s away — the panel is already moving to it.
        assertEquals(0, LyricScroll.leadIndex(lyrics, at = 9.7))
    }

    @Test
    fun thePanelWaitsWhileTheNextLineIsFarAway() {
        // At 11 s the first line is sung; the second is still 3 s
        // away, so the panel stays put.
        assertEquals(0, LyricScroll.leadIndex(lyrics, at = 11.0))
        // At 13.6 s the second line is 0.4 s away — the panel moves on.
        assertEquals(1, LyricScroll.leadIndex(lyrics, at = 13.6))
    }

    @Test
    fun thereIsNoLeadLineWithoutLyrics() {
        assertNull(LyricScroll.leadIndex(null, at = 10.0))
    }

    @Test
    fun plainLyricsDoNotScroll() {
        val plain = Lyrics(plainText = "one\ntwo")
        assertNull(LyricScroll.leadIndex(plain, at = 10.0))
    }
}
