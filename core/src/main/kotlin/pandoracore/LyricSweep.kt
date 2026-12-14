//
//  LyricSweep.kt
//  pandoracore
//
//  Port of PandoraCore/LyricSweep.swift — the pure math behind the swept
//  lyric line: where the wavefront is inside each word (and each letter)
//  at a moment. No UI, no platform types — the app renders the states.
//
//  Two regimes, chosen by the data:
//
//  - **Word-exact** — the line carries `LyricWord`s (a rich-sync
//    source): each word's window is its own timestamp to the next
//    word's start, and the wavefront follows real timings.
//  - **Interpolated** — line-timed data only: the line's window is
//    divided across the words weighted by character counts, so longer
//    words hold the wavefront longer. The division is identical to
//    what the UI's first sweep did, down to the separator-space
//    tokens, so the fallback looks the same as it always did.
//
//  In both regimes, letters inside a word are interpolated across the
//  word's own progress (a provider that carries sub-word timings can
//  replace this later without touching the UI).
//

package pandoracore

import kotlin.math.max
import kotlin.math.min

/** The sweep math of the lyric line. */
object LyricSweep {

    /**
     * One word of the line: its display text and how far the wavefront
     * has crossed it (0…1).
     */
    data class WordState(
        val text: String,
        val sungFraction: Double,
    )

    /**
     * The per-word sweep states at `now` inside the line's window
     * (`window` spans the line's start to the next line's start).
     * Words before `now` are fully sung, words after it not begun.
     * Word-exact timings win whenever the line carries them;
     * line-timed data interpolates.
     */
    fun wordStates(
        words: List<LyricWord>?,
        text: String,
        now: Double,
        window: ClosedRange<Double>,
    ): List<WordState> {
        if (words != null && words.isNotEmpty()) {
            return exactStates(words = words, now = now, window = window)
        }
        return interpolatedStates(text = text, now = now, window = window)
    }

    /**
     * The word-exact regime. Each word's window runs from its own
     * timestamp to the next word's start (the line's window end for
     * the last word); a degenerate window (equal timestamps) reads as
     * "complete once reached".
     */
    private fun exactStates(
        words: List<LyricWord>,
        now: Double,
        window: ClosedRange<Double>,
    ): List<WordState> = words.mapIndexed { index, word ->
        val start = max(word.timestamp, window.start)
        val end = if (index + 1 < words.size) {
            words[index + 1].timestamp
        } else {
            window.endInclusive
        }
        val span = end - start
        val sung: Double = if (span <= 0) {
            if (now >= start) 1.0 else 0.0
        } else {
            min(1.0, max(0.0, (now - start) / span))
        }
        return@mapIndexed WordState(
            text = if (word.text.isEmpty()) " " else word.text,
            sungFraction = sung,
        )
    }

    /**
     * The interpolated regime — line-timed data. The line's window is
     * divided across the space-separated tokens weighted by character
     * counts (`max(count, 1)` so separator spaces still own a slice),
     * the same division the UI's first sweep used.
     */
    private fun interpolatedStates(
        text: String,
        now: Double,
        window: ClosedRange<Double>,
    ): List<WordState> {
        // Split keeping the empty tokens: a double space leaves one.
        val tokens = text.split(" ")
        val weights = tokens.map { max(it.length, 1).toDouble() }
        val total = max(weights.sum(), 1.0)
        val progress = min(
            1.0,
            max(0.0, (now - window.start) / max(window.endInclusive - window.start, 0.3)),
        )

        var before = 0.0
        return tokens.map { token ->
            val weight = max(token.length, 1).toDouble()
            val start = before / total
            before += weight
            val end = before / total
            val sung = min(
                1.0,
                max(0.0, (progress - start) / max(end - start, 0.001)),
            )
            WordState(
                text = if (token.isEmpty()) " " else token,
                sungFraction = sung,
            )
        }
    }

    /**
     * How far the wavefront has crossed letter `letterIndex` of a word
     * whose own sweep is at `wordSung` (0…1) — letters divide the
     * word's progress equally, so the letter swell pops in reading
     * order. 0 before the letter's slice, 1 after it.
     */
    fun letterProgress(
        wordSung: Double,
        letterIndex: Int,
        letterCount: Int,
    ): Double {
        if (letterCount <= 0 || letterIndex < 0 || letterIndex >= letterCount) return 0.0
        val width = 1.0 / letterCount
        val start = letterIndex * width
        return min(1.0, max(0.0, (wordSung - start) / width))
    }
}
