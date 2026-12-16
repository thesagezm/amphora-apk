//
//  LyricScroll.kt
//  app
//
//  BitChord's lyric scroll engine: the run-up (the panel scrolls to
//  the line that will sing within a short window, so the scroll lands
//  as the line begins) and the browse resume (a drag stands the
//  auto-scroll down; it resumes — snapping back to the live line —
//  after five idle seconds).
//
//  The rules are pure, so they are testable without a device.
//

package dev.personal.amphora.ui

import pandoracore.Lyrics

/**
 * The lyric scroll engine's rules.
 */
object LyricScroll {

    /**
     * The run-up: the panel scrolls to the line that will sing within
     * this window, so the scroll lands as the line begins instead of
     * chasing it.
     */
    const val LEAD_SECONDS: Double = 0.45

    /** Drag-to-browse resumes to the live line after this much idle. */
    const val RESUME_AFTER_MS: Long = 5_000L

    /**
     * The line the panel scrolls to at [at]: the one that will sing
     * within the lead window.
     */
    fun leadIndex(lyrics: Lyrics?, at: Double): Int? =
        lyrics?.takeIf { it.isSynced }?.activeLineIndex(at = at + LEAD_SECONDS)
}
