//
//  LyricsIdle.kt
//  app
//
//  Port of Amphora/UI/NowPlayingView.swift's lyrics idle clock —
//  BitChord's five-second stillness: while the lyrics are up, the
//  chrome (the scrubber and the transport) fades away after five
//  seconds without a touch, and comes back on the next one.
//
//  The rule is pure, so it is testable without a device.
//

package dev.personal.amphora.ui

/**
 * The lyrics mode's idle clock.
 */
object LyricsIdle {

    /** How long the chrome waits, untouched, before it fades (5 s). */
    const val IDLE_AFTER_MS: Long = 5_000L

    /**
     * Whether the chrome should render: outside the lyrics mode it is
     * always there; inside it, it depends on whether the reader has
     * been still for too long.
     */
    fun controlsVisible(isShowingLyrics: Boolean, areControlsHidden: Boolean): Boolean =
        !isShowingLyrics || !areControlsHidden
}
