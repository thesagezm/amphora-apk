//
//  PlayerSleeve.kt
//  app
//
//  Port of Amphora/UI/NowPlayingView.swift's artwork sleeve — BitChord's
//  cover that follows the finger, settles smaller while paused, and
//  answers two gestures when it is released: a leftward fling skips to
//  the next track, a downward drag collapses the artwork into the queue
//  panel.
//
//  The rules are pure, so they are testable without a device.
//

package dev.personal.amphora.ui

import kotlin.math.abs

/**
 * The player's artwork sleeve — the iOS thresholds and the damped
 * follow.
 */
object PlayerSleeve {

    /** The cover settles this much smaller while paused (iOS 0.88). */
    const val PAUSED_SCALE: Float = 0.88f

    /** The cover shrinks a touch while the finger is on it (0.94). */
    const val HELD_SCALE: Float = 0.94f

    /** How much of the finger's travel the sleeve follows (0.35). */
    const val FOLLOW: Float = 0.35f

    /** The sleeve never rides up further than this (iOS -40 pt). */
    const val MAX_UP: Float = -40f

    /** The sleeve never rides down further than this (iOS 120 pt). */
    const val MAX_DOWN: Float = 120f

    /** How far left the cover must travel to skip (iOS 72 pt). */
    const val SKIP_DISTANCE: Float = 72f

    /** How far down the cover must travel to collapse (iOS 90 pt). */
    const val COLLAPSE_DISTANCE: Float = 90f

    /** The gesture's own threshold (iOS's `minimumDistance`). */
    const val MINIMUM_DISTANCE: Float = 12f

    /** The pause-shrink's ride (the iOS 500 ms curve). */
    const val SLEEVE_ANIMATION_MS: Int = 500

    /** What a released sleeve drag means. */
    enum class Action {
        /** Nothing — the travel was too small, or the wrong way. */
        None,

        /** A leftward fling: skip to the next track. */
        Skip,

        /** A downward drag: collapse the artwork into the queue panel. */
        Collapse,
    }

    /** Where the sleeve rides while the finger is on it. */
    data class Follow(val x: Float, val y: Float)

    /**
     * The sleeve's damped follow: it tracks the finger at a third of
     * the travel, on the longer axis only. The vertical travel is
     * clamped — the sleeve never rides up into the header, nor far
     * down with the finger.
     */
    fun follow(horizontal: Float, vertical: Float): Follow =
        if (abs(horizontal) > abs(vertical)) {
            Follow(x = horizontal * FOLLOW, y = 0f)
        } else {
            Follow(x = 0f, y = vertical.coerceIn(MAX_UP, MAX_DOWN) * FOLLOW)
        }

    /**
     * What a released drag means. The horizontal axis wins when it is
     * the longer of the two. A live stream has no next track and no
     * queue, so neither gesture fires on one.
     */
    fun action(horizontal: Float, vertical: Float, isRadio: Boolean): Action {
        if (abs(horizontal) > abs(vertical)) {
            if (isRadio || horizontal >= -SKIP_DISTANCE) return Action.None
            return Action.Skip
        }
        if (isRadio || vertical <= COLLAPSE_DISTANCE) return Action.None
        return Action.Collapse
    }

    /**
     * The sleeve's resting scale: full size while the cover is playing
     * and while it is in flight, twelve percent smaller while paused.
     * The flight holds it at full size — a shrunken sleeve would make
     * every measurement twelve percent small.
     */
    fun scale(isPlaying: Boolean, isFlying: Boolean): Float =
        if (isFlying || isPlaying) 1f else PAUSED_SCALE
}
