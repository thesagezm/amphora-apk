//
//  LyricElements.kt
//  app
//
//  Port of Amphora/UI/LyricsPanel.swift's lyric elements — the rows of
//  the lyric list: the lines of words, and the instrumental gaps
//  between them. A gap longer than eight seconds is a break in the
//  song, and the panel draws three dots there that fill as the window
//  passes, so the silence is visible instead of a jump.
//
//  The rules are pure, so they are testable without a device.
//

package dev.personal.amphora.ui

import pandoracore.Lyrics

/**
 * One row of the lyric list: a line of words, or the instrumental gap
 * between two lines.
 */
sealed interface LyricElement {

    /** A line of the lyrics — [index] is its place in the song. */
    data class Line(val index: Int) : LyricElement

    /** An instrumental gap: the window between two lines. */
    data class Gap(val start: Double, val end: Double) : LyricElement

    /** The row's identity — the list's key. */
    val id: String
        get() = when (this) {
            is Line -> "line-$index"
            is Gap -> "gap-$start-$end"
        }
}

/**
 * The lyric list's rows and the gap dots' fill.
 */
object LyricElements {

    /** The shortest gap that counts as an instrumental break. */
    const val MINIMUM_GAP_SECONDS: Double = 8.0

    /** How many dots an instrumental gap draws. */
    const val DOT_COUNT: Int = 3

    /**
     * The list's rows: every line, with the long gaps between them
     * drawn as their own rows.
     */
    fun elements(lyrics: Lyrics): List<LyricElement> {
        val rows = mutableListOf<LyricElement>()
        var previous: LyricElement.Line? = null
        for ((index, line) in lyrics.lines.withIndex()) {
            val last = previous
            if (last != null) {
                val gap = line.timestamp - lyrics.lines[last.index].timestamp
                if (gap > MINIMUM_GAP_SECONDS) {
                    rows.add(
                        LyricElement.Gap(
                            start = lyrics.lines[last.index].timestamp,
                            end = line.timestamp,
                        ),
                    )
                }
            }
            val row = LyricElement.Line(index)
            rows.add(row)
            previous = row
        }
        return rows
    }

    /**
     * How far the gap has filled at [now] — 0 at the start of the
     * window, 1 at its end.
     */
    fun gapProgress(now: Double, start: Double, end: Double): Double {
        val span = maxOf(end - start, 0.001)
        return minOf(maxOf((now - start) / span, 0.0), 1.0)
    }

    /**
     * The dot at [index]'s opacity: it rests at a quarter and fills as
     * its third of the window arrives, saturating as the next line
     * begins.
     */
    fun dotOpacity(progress: Double, index: Int): Float {
        val filled = progress * DOT_COUNT - index
        return maxOf(0.25, minOf(filled, 1.0)).toFloat()
    }
}
