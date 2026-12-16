//
//  MiniPlayerGestureTest.kt
//  app
//
//  The mini-player's drag rules: the swipe that skips, the pull that
//  opens, and the rubber-band the card rides on while it is pulled.
//

package dev.personal.amphora.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class MiniPlayerGestureTest {

    @Test
    fun aLeftwardSwipeSkips() {
        assertEquals(
            MiniPlayerGesture.Action.Skip,
            MiniPlayerGesture.action(horizontal = -80f, vertical = -4f, isRadio = false),
        )
    }

    @Test
    fun aShortSwipeDoesNothing() {
        assertEquals(
            MiniPlayerGesture.Action.None,
            MiniPlayerGesture.action(horizontal = -60f, vertical = -4f, isRadio = false),
        )
    }

    @Test
    fun aRightwardSwipeDoesNothing() {
        assertEquals(
            MiniPlayerGesture.Action.None,
            MiniPlayerGesture.action(horizontal = 120f, vertical = 0f, isRadio = false),
        )
    }

    @Test
    fun aRadioStreamIsNeverSkipped() {
        assertEquals(
            MiniPlayerGesture.Action.None,
            MiniPlayerGesture.action(horizontal = -120f, vertical = 0f, isRadio = true),
        )
    }

    @Test
    fun anUpwardPullOpensThePlayer() {
        assertEquals(
            MiniPlayerGesture.Action.Open,
            MiniPlayerGesture.action(horizontal = 0f, vertical = -70f, isRadio = false),
        )
    }

    @Test
    fun aRadioStreamStillOpensOnAPull() {
        assertEquals(
            MiniPlayerGesture.Action.Open,
            MiniPlayerGesture.action(horizontal = 0f, vertical = -70f, isRadio = true),
        )
    }

    @Test
    fun aShortPullDoesNothing() {
        assertEquals(
            MiniPlayerGesture.Action.None,
            MiniPlayerGesture.action(horizontal = 0f, vertical = -40f, isRadio = false),
        )
    }

    @Test
    fun theLongerAxisDecides() {
        // Mostly vertical: the pull opens the player.
        assertEquals(
            MiniPlayerGesture.Action.Open,
            MiniPlayerGesture.action(horizontal = -40f, vertical = -70f, isRadio = false),
        )
        // Mostly horizontal, but not far enough to skip: nothing.
        assertEquals(
            MiniPlayerGesture.Action.None,
            MiniPlayerGesture.action(horizontal = -70f, vertical = -40f, isRadio = false),
        )
    }

    @Test
    fun theCardRidesUpWithTheFinger() {
        // A pull of 72 lifts the card by 0.6 × 72 ÷ 2.
        assertEquals(-21.6f, MiniPlayerGesture.liftOffset(-72f), 0.001f)
        // A short pull lifts it by barely anything.
        assertEquals(-0.59f, MiniPlayerGesture.liftOffset(-1f), 0.01f)
    }

    @Test
    fun thePullIsDamped() {
        // The lift never runs away with the finger: it approaches
        // 0.6 × 72 as the pull grows.
        val short = MiniPlayerGesture.liftOffset(-100f)
        val long = MiniPlayerGesture.liftOffset(-1000f)
        assertEquals(true, long < short)
        assertEquals(true, long > -43.2f)
    }

    @Test
    fun aDownwardDragLiftsNothing() {
        assertEquals(0f, MiniPlayerGesture.liftOffset(40f), 0.0001f)
    }
}
