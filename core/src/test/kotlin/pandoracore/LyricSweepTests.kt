//
//  LyricSweepTests.kt
//  pandoracore
//
//  Port of PandoraCoreTests/LyricSweepTests.swift — the swept line's
//  math: word-exact windows, the interpolated fallback (byte-for-byte
//  the division the UI's first sweep used), and the per-letter progress
//  the swell rides.
//

package pandoracore

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricSweepTests {

    private fun assertClose(expected: Double, actual: Double) {
        assertEquals(expected, actual, 0.0001)
    }

    // MARK: - Word-exact regime

    @Test
    fun exactWordsCrossingWordIsPartial() {
        // Words at 10.0, 12.0, 14.0 within a line window 10.0...16.0.
        val words = listOf(
            LyricWord(timestamp = 10.0, text = "one"),
            LyricWord(timestamp = 12.0, text = "two"),
            LyricWord(timestamp = 14.0, text = "three"),
        )
        val states = LyricSweep.wordStates(
            words = words,
            text = "one two three",
            now = 12.5,
            window = 10.0..16.0,
        )
        assertEquals(3, states.size)
        // The first word is long done.
        assertEquals(1.0, states[0].sungFraction, 0.0)
        // The second word is halfway through its 12→14 window.
        assertClose(0.25, states[1].sungFraction)
        // The third has not begun.
        assertEquals(0.0, states[2].sungFraction, 0.0)
        assertEquals("two", states[1].text)
    }

    @Test
    fun exactWordsLastWordRunsToWindowEnd() {
        val words = listOf(
            LyricWord(timestamp = 10.0, text = "one"),
            LyricWord(timestamp = 12.0, text = "two"),
        )
        val states = LyricSweep.wordStates(
            words = words,
            text = "one two",
            now = 14.0,
            window = 10.0..16.0,
        )
        // The last word owns 12→16 and is 50% crossed at 14.
        assertClose(0.5, states[1].sungFraction)
    }

    @Test
    fun exactWordsBeforeFirstWord() {
        val words = listOf(LyricWord(timestamp = 10.0, text = "one"))
        val states = LyricSweep.wordStates(
            words = words,
            text = "one",
            now = 5.0,
            window = 10.0..14.0,
        )
        assertEquals(0.0, states[0].sungFraction, 0.0)
    }

    @Test
    fun exactWordsDegenerateWindowCompletesOnReach() {
        // Equal timestamps (a doubled word) — no span for the first
        // word, so it is complete the moment its moment arrives. The
        // last word still owns its window to the line's end and has
        // not begun.
        val words = listOf(
            LyricWord(timestamp = 10.0, text = "one"),
            LyricWord(timestamp = 10.0, text = "one"),
        )
        val states = LyricSweep.wordStates(
            words = words,
            text = "one one",
            now = 10.0,
            window = 10.0..14.0,
        )
        assertEquals(1.0, states[0].sungFraction, 0.0)
        assertEquals(0.0, states[1].sungFraction, 0.0)
    }

    @Test
    fun exactWordsNeverEscapeTheLineWindow() {
        // A word stamped before the line's window starts (bad data) is
        // clamped to the window — the wavefront never runs backwards.
        val words = listOf(LyricWord(timestamp = 8.0, text = "one"))
        val states = LyricSweep.wordStates(
            words = words,
            text = "one",
            now = 9.0,
            window = 10.0..14.0,
        )
        assertEquals(0.0, states[0].sungFraction, 0.0)
    }

    // MARK: - Interpolated fallback

    @Test
    fun interpolatedFallbackMatchesTheOriginalDivision() {
        // "hello world": tokens ["hello", "world"] with weights 5 and
        // 5 over 10 — the line window divides evenly across the words,
        // exactly what the UI's first sweep did.
        val states = LyricSweep.wordStates(
            words = null,
            text = "hello world",
            now = 5.0,
            window = 0.0..10.0,
        )
        assertEquals(2, states.size)
        assertEquals("hello", states[0].text)
        // The boundary lands exactly at the half: the first word is
        // done, the second has not begun.
        assertClose(1.0, states[0].sungFraction)
        assertEquals("world", states[1].text)
        assertClose(0.0, states[1].sungFraction)
    }

    @Test
    fun interpolatedFallbackSeparatorTokenOnDoubleSpace() {
        // Consecutive separators leave an empty token; it is rendered
        // as a space and owns a character-weighted slice like any
        // other token — the mapping the UI's first sweep applied.
        val states = LyricSweep.wordStates(
            words = null,
            text = "hello  world",
            now = 0.0,
            window = 0.0..11.0,
        )
        assertEquals(3, states.size)
        assertEquals(" ", states[1].text)
        assertClose(0.0, states[1].sungFraction)
        assertEquals("world", states[2].text)
    }

    @Test
    fun interpolatedFallbackMidWord() {
        // Weights 5 and 5 over a 10 s window: "world" occupies
        // 0.5→1.0. At 7.5 s it is halfway crossed.
        val states = LyricSweep.wordStates(
            words = null,
            text = "hello world",
            now = 7.5,
            window = 0.0..10.0,
        )
        assertClose(0.5, states[1].sungFraction)
    }

    @Test
    fun interpolatedFallbackLongWordsHoldTheWavefront() {
        // "aaaaaaaaaa b" — the long token owns 10/11 of the window.
        val states = LyricSweep.wordStates(
            words = null,
            text = "aaaaaaaaaa b",
            now = 5.0,
            window = 0.0..11.0,
        )
        assertClose(0.5, states[0].sungFraction)
        assertEquals(0.0, states[1].sungFraction, 0.0)
    }

    @Test
    fun nilAndEmptyWordsBothFallBack() {
        val line = "one two"
        val a = LyricSweep.wordStates(words = null, text = line, now = 1.0, window = 0.0..2.0)
        val b = LyricSweep.wordStates(words = emptyList(), text = line, now = 1.0, window = 0.0..2.0)
        assertEquals(a, b)
    }

    // MARK: - Letters

    @Test
    fun letterProgressReachesAcrossTheWord() {
        // Five letters: at word-sung 0.5 the third letter is halfway.
        val progress = LyricSweep.letterProgress(wordSung = 0.5, letterIndex = 2, letterCount = 5)
        assertClose(0.5, progress)
    }

    @Test
    fun letterProgressClamps() {
        assertEquals(
            0.0,
            LyricSweep.letterProgress(wordSung = 0.0, letterIndex = 1, letterCount = 5),
            0.0,
        )
        assertEquals(
            1.0,
            LyricSweep.letterProgress(wordSung = 1.0, letterIndex = 0, letterCount = 5),
            0.0,
        )
        // Out-of-range letters never swell.
        assertEquals(
            0.0,
            LyricSweep.letterProgress(wordSung = 1.0, letterIndex = 5, letterCount = 5),
            0.0,
        )
        assertEquals(
            0.0,
            LyricSweep.letterProgress(wordSung = 0.5, letterIndex = -1, letterCount = 5),
            0.0,
        )
    }

    // MARK: - Model round trip

    @Test
    fun lyricLineWithWordsRoundTrips() {
        val line = LyricLine(
            timestamp = 10.0,
            text = "one two",
            words = listOf(
                LyricWord(timestamp = 10.0, text = "one"),
                LyricWord(timestamp = 11.0, text = "two"),
            ),
        )
        val json = Json
        val encoded = json.encodeToString(LyricLine.serializer(), line)
        val decoded = json.decodeFromString(LyricLine.serializer(), encoded)
        assertEquals(line, decoded)
        assertEquals(2, decoded.words?.size)
    }

    @Test
    fun lyricLinePayloadWithoutWordsDecodesAsNull() {
        // A cached payload written before `words` existed must decode.
        val decoded = Json.decodeFromString(
            LyricLine.serializer(),
            """{"timestamp":10.0,"text":"one two"}""",
        )
        assertNull(decoded.words)
    }
}
