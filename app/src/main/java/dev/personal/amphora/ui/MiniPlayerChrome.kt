//
//  MiniPlayerChrome.kt
//  app
//
//  The mini-player's two small rules: what the play button shows, and
//  where the text's edge fade begins. Both are pure, so they are
//  testable without a device.
//

package dev.personal.amphora.ui

import dev.personal.amphora.player.PlaybackState

/**
 * What the pill's play button shows.
 */
internal enum class MiniGlyph {
    /** The stream is still resolving — a spinner, not a glyph. */
    Buffering,

    /** Playing — the pause glyph. */
    Playing,

    /** Paused — the play glyph. */
    Paused;

    companion object {
        /**
         * The glyph for a playback state. While the stream is still
         * resolving the spinner takes the slot: the play glyph would
         * be a lie (the iOS `ZStack`).
         */
        fun of(state: PlaybackState): MiniGlyph = when (state) {
            PlaybackState.buffering -> Buffering
            PlaybackState.playing -> Playing
            else -> Paused
        }
    }
}

/**
 * Where the pill's text fade begins — the iOS mask holds white until
 * 88 % of the width, then runs out to nothing over the last 12 %.
 */
internal const val TEXT_FADE_START: Float = 0.88f
