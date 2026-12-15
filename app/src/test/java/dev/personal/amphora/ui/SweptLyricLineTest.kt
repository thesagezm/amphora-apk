//
//  SweptLyricLineTest.kt
//  app
//
//  The swept line's math (iOS's `SweptWord`): the word's rise, the
//  bright letter's swell, the glow letter's opacity, the letters
//  themselves, and the sweep window's end.
//

package dev.personal.amphora.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pandoracore.LyricLine
import pandoracore.Lyrics

class SweptLyricLineTest {

    @Test
    fun anUnsungWordDoesNotRise() {
        assertEquals(0f, SweptWord.rise(sung = 0.0), 0.0001f)
    }

    @Test
    fun theWordLiftsAsTheWavefrontEntersIt() {
        // A third of the way through the word, the word is fully
        // lifted — it stays lifted for the rest of the line.
        assertEquals(-1f, SweptWord.rise(sung = 1.0 / 6.0), 0.0001f)
        assertEquals(-2f, SweptWord.rise(sung = 1.0 / 3.0), 0.0001f)
        assertEquals(-2f, SweptWord.rise(sung = 1.0), 0.0001f)
    }

    @Test
    fun theBrightLetterSwellIsTransformOnly() {
        // At the start and at the end the letter is its natural size.
        assertEquals(1f, SweptWord.swell(progress = 0.0), 0.0001f)
        assertEquals(1f, SweptWord.swell(progress = 1.0), 0.0001f)
        // At the peak it is 7% bigger.
        assertEquals(1.07f, SweptWord.swell(progress = 0.5), 0.0001f)
    }

    @Test
    fun theGlowRidesTheWavefront() {
        // The glow is strongest in the middle of a letter's crossing
        // and gone at either end — a comet, not a lamp.
        assertEquals(0f, SweptWord.glowOpacity(progress = 0.0), 0.0001f)
        assertEquals(0.62f, SweptWord.glowOpacity(progress = 0.5), 0.0001f)
        assertEquals(0f, SweptWord.glowOpacity(progress = 1.0), 0.0001f)
    }

    @Test
    fun theLettersAreGraphemeClusters() {
        assertEquals(listOf("a", "b"), graphemes("ab"))
        // A combining mark belongs to the letter it follows.
        assertEquals(listOf("é"), graphemes("é"))
        // A flag is one letter, not two code points.
        assertEquals(listOf("🇯🇵"), graphemes("🇯🇵"))
        // A joined emoji sequence is one letter.
        assertEquals(listOf("👨‍👩‍👦"), graphemes("👨‍👩‍👦"))
    }

    @Test
    fun anEmptyWordHasNoLetters() {
        assertTrue(graphemes("").isEmpty())
    }

    @Test
    fun theSweepWindowEndsAtTheNextLine() {
        val lyrics = Lyrics(
            lines = listOf(
                LyricLine(timestamp = 10.0, text = "one"),
                LyricLine(timestamp = 14.0, text = "two"),
            ),
        )
        assertEquals(14.0, nextLineStart(lyrics, after = 0), 0.0001)
    }

    @Test
    fun theLastLineHoldsForFourSeconds() {
        val lyrics = Lyrics(
            lines = listOf(
                LyricLine(timestamp = 10.0, text = "one"),
                LyricLine(timestamp = 14.0, text = "two"),
            ),
        )
        assertEquals(18.0, nextLineStart(lyrics, after = 1), 0.0001)
    }

    @Test
    fun aRepeatedTimestampHoldsForFourSeconds() {
        val lyrics = Lyrics(
            lines = listOf(
                LyricLine(timestamp = 10.0, text = "one"),
                LyricLine(timestamp = 10.0, text = "one"),
            ),
        )
        assertEquals(14.0, nextLineStart(lyrics, after = 0), 0.0001)
    }
}
