//
//  PlayerPanel.kt
//  app
//
//  Port of Amphora/UI/PlayerDock.swift's `panelAnimation` and of
//  Amphora/UI/NowPlayingView.swift's `mainRegion` transitions — the
//  player's flexible region rides between the artwork, the lyrics and
//  the Up Next panel on one curve: the panels rise from the bottom
//  while the artwork sinks away.
//
//  The values are pure, so they are testable without a device.
//

package dev.personal.amphora.ui

import androidx.compose.animation.core.CubicBezierEasing

/**
 * The player's flexible region and the curve it rides on.
 */
object PlayerPanel {

    /** The ride's length (the iOS `panelAnimation`, 420 ms). */
    const val ANIMATION_MS: Int = 420

    /** The artwork shrinks to this much as it sinks away (0.96). */
    const val ARTWORK_SCALE: Float = 0.96f

    /**
     * Which panel owns the flexible region (the iOS's `mainRegion`):
     * the cover, the lyrics or the queue — one at a time.
     */
    fun region(isShowingLyrics: Boolean, isShowingQueue: Boolean): PlayerRegion = when {
        isShowingLyrics -> PlayerRegion.Lyrics
        isShowingQueue -> PlayerRegion.Queue
        else -> PlayerRegion.Artwork
    }

    /**
     * The chrome's fade on the way out (the iOS `isCoverReturning`):
     * the cover flies back to the mini player while the room, the
     * title and the controls fade away — 0.25 s, ease-out.
     */
    const val CHROME_FADE_MS: Int = 250

    /**
     * The curve the panels ride on (the iOS timing curve
     * 0.215, 0.61, 0.355, 1).
     */
    val Easing = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1f)
}

/**
 * The flexible region's three faces (the iOS's `mainRegion`): the
 * cover, the lyrics panel and the queue panel.
 */
enum class PlayerRegion {
    /** The cover — the region's own face. */
    Artwork,

    /** The lyrics panel. */
    Lyrics,

    /** The queue panel ("Up Next"). */
    Queue,
}
