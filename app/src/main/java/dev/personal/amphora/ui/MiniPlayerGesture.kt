//
//  MiniPlayerGesture.kt
//  app
//
//  Port of Amphora/UI/MiniPlayer.swift's `cardGesture` — one drag
//  detector for both of the pill's axes, decided at release: a
//  deliberate leftward swipe skips to the next track (never on radio),
//  an upward pull opens the full player.
//
//  The pill also rides the finger upward while it is being pulled, on
//  a damped rubber-band curve, and springs home on release.
//
//  The rules are pure, so they are testable without a device.
//

package dev.personal.amphora.ui

import kotlin.math.abs
import kotlin.math.min

/**
 * The mini-player's drag rules — the iOS thresholds, in density-
 * independent pixels.
 */
object MiniPlayerGesture {

    /** The drag's own threshold (iOS's `minimumDistance`). */
    const val MINIMUM_DISTANCE: Float = 15f

    /** How far left the pill must travel to skip (iOS's 72 pt). */
    const val SKIP_DISTANCE: Float = 72f

    /** How far up the pill must travel to open the player (60 pt). */
    const val OPEN_DISTANCE: Float = 60f

    /** The rubber-band's own scale (iOS's `72`). */
    const val PULL_SCALE: Float = 72f

    /** How much of the pull the pill actually travels (iOS's 0.6). */
    const val PULL_FACTOR: Float = 0.6f

    /** What a released drag means. */
    enum class Action {
        /** Nothing — the drag was too small, or the wrong way. */
        None,

        /** A leftward swipe: skip to the next track. */
        Skip,

        /** An upward pull: open the full player. */
        Open,
    }

    /**
     * The pill's live lift while the finger is on it: the pull is
     * damped so the pill never runs away with the finger. The value
     * is negative — the pill rides upward.
     */
    fun liftOffset(vertical: Float): Float {
        val pull = min(0f, vertical)
        return pull * PULL_FACTOR * PULL_SCALE / (PULL_SCALE + abs(pull))
    }

    /**
     * What a released drag means. The horizontal axis wins when it is
     * the longer of the two; a swipe never skips on radio, but an
     * upward pull always opens the player.
     */
    fun action(horizontal: Float, vertical: Float, isRadio: Boolean): Action {
        if (abs(horizontal) > abs(vertical)) {
            if (isRadio || horizontal >= -SKIP_DISTANCE) return Action.None
            return Action.Skip
        }
        if (vertical >= -OPEN_DISTANCE) return Action.None
        return Action.Open
    }
}
