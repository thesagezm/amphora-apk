//
//  PlayerSleeveTest.kt
//  app
//
//  The player's artwork sleeve: the damped follow, the pause-shrink,
//  and the two gestures the cover answers when it is released.
//

package dev.personal.amphora.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerSleeveTest {

    @Test
    fun aLeftwardFlingSkips() {
        assertEquals(
            PlayerSleeve.Action.Skip,
            PlayerSleeve.action(horizontal = -80f, vertical = -4f, isRadio = false),
        )
    }

    @Test
    fun aShortSwipeDoesNothing() {
        assertEquals(
            PlayerSleeve.Action.None,
            PlayerSleeve.action(horizontal = -60f, vertical = -4f, isRadio = false),
        )
    }

    @Test
    fun aDownwardDragCollapsesIntoTheQueue() {
        assertEquals(
            PlayerSleeve.Action.Collapse,
            PlayerSleeve.action(horizontal = 0f, vertical = 100f, isRadio = false),
        )
    }

    @Test
    fun aShortDownwardDragDoesNothing() {
        assertEquals(
            PlayerSleeve.Action.None,
            PlayerSleeve.action(horizontal = 0f, vertical = 80f, isRadio = false),
        )
    }

    @Test
    fun aRadioStreamHasNeitherNextTrackNorQueue() {
        assertEquals(
            PlayerSleeve.Action.None,
            PlayerSleeve.action(horizontal = -120f, vertical = 0f, isRadio = true),
        )
        assertEquals(
            PlayerSleeve.Action.None,
            PlayerSleeve.action(horizontal = 0f, vertical = 120f, isRadio = true),
        )
    }

    @Test
    fun theLongerAxisDecides() {
        // Mostly horizontal: the swipe's rule, and too short to skip.
        assertEquals(
            PlayerSleeve.Action.None,
            PlayerSleeve.action(horizontal = -70f, vertical = -40f, isRadio = false),
        )
        // Mostly vertical: the collapse's rule.
        assertEquals(
            PlayerSleeve.Action.Collapse,
            PlayerSleeve.action(horizontal = -40f, vertical = 100f, isRadio = false),
        )
    }

    @Test
    fun theCoverFollowsAtAThirdOfTheTravel() {
        val follow = PlayerSleeve.follow(horizontal = -60f, vertical = 0f)
        assertEquals(-21f, follow.x, 0.001f)
        assertEquals(0f, follow.y, 0.001f)
    }

    @Test
    fun theFollowStaysOnTheLongerAxis() {
        val follow = PlayerSleeve.follow(horizontal = -10f, vertical = 80f)
        assertEquals(0f, follow.x, 0.001f)
        assertEquals(28f, follow.y, 0.001f)
    }

    @Test
    fun theCoverNeverRidesUpIntoTheHeader() {
        // A big upward drag is clamped at -40 before the third.
        val follow = PlayerSleeve.follow(horizontal = 0f, vertical = -300f)
        assertEquals(-14f, follow.y, 0.001f)
    }

    @Test
    fun theCoverNeverRunsAwayDownward() {
        val follow = PlayerSleeve.follow(horizontal = 0f, vertical = 1000f)
        assertEquals(42f, follow.y, 0.001f)
    }

    @Test
    fun aPausedCoverSettlesSmaller() {
        assertEquals(0.88f, PlayerSleeve.scale(isPlaying = false, isFlying = false), 0.0001f)
    }

    @Test
    fun aPlayingCoverIsFullSize() {
        assertEquals(1f, PlayerSleeve.scale(isPlaying = true, isFlying = false), 0.0001f)
    }

    @Test
    fun theFlightHoldsTheCoverFullSize() {
        // A paused cover in flight stays full size: a shrunken sleeve
        // would make every measurement twelve percent small.
        assertEquals(1f, PlayerSleeve.scale(isPlaying = false, isFlying = true), 0.0001f)
    }

    @Test
    fun theCoverShrinksATouchWhileHeld() {
        assertTrue(PlayerSleeve.HELD_SCALE < 1f)
        assertTrue(PlayerSleeve.HELD_SCALE > PlayerSleeve.PAUSED_SCALE)
    }
}
