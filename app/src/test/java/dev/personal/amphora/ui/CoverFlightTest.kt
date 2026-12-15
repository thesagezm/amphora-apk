//
//  CoverFlightTest.kt
//  app
//
//  The artwork flight's math (iOS's `coverFlightTransform`,
//  `coverCornerRadius` and `coverOpacity`), covered without a device:
//  the cover's travel, its size, its radius and its fade.
//

package dev.personal.amphora.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverFlightTest {

    /** The pill's cover: 44 px wide, near the bottom of the screen. */
    private val origin = ScreenRect(left = 16f, top = 700f, right = 60f, bottom = 744f)

    /** The player's cover: 300 px wide, up in the player. */
    private val destination = ScreenRect(left = 30f, top = 100f, right = 330f, bottom = 400f)

    @Test
    fun atTheStartTheCoverSitsOnThePill() {
        val transform = CoverFlight.transform(progress = 0f, origin = origin, destination = destination)
        // The cover is the pill's size...
        assertEquals(44f / 300f, transform.scale, 0.0001f)
        // ...and its center is the pill's center.
        assertEquals(origin.midX - destination.midX, transform.dx, 0.0001f)
        assertEquals(origin.midY - destination.midY, transform.dy, 0.0001f)
    }

    @Test
    fun atTheEndTheCoverIsExactlyWhereItBelongs() {
        val transform = CoverFlight.transform(progress = 1f, origin = origin, destination = destination)
        assertEquals(1f, transform.scale, 0.0001f)
        assertEquals(0f, transform.dx, 0.0001f)
        assertEquals(0f, transform.dy, 0.0001f)
    }

    @Test
    fun halfwayTheCoverIsHalfway() {
        val transform = CoverFlight.transform(progress = 0.5f, origin = origin, destination = destination)
        val width = 44f + (300f - 44f) * 0.5f
        assertEquals(width / 300f, transform.scale, 0.0001f)
        assertEquals((origin.midX + destination.midX) / 2f - destination.midX, transform.dx, 0.0001f)
        assertEquals((origin.midY + destination.midY) / 2f - destination.midY, transform.dy, 0.0001f)
    }

    @Test
    fun aMissingFrameMeansNoFlight() {
        val transform = CoverFlight.transform(progress = 0f, origin = null, destination = destination)
        assertEquals(1f, transform.scale, 0.0001f)
        assertEquals(0f, transform.dx, 0.0001f)
        assertEquals(0f, transform.dy, 0.0001f)
    }

    @Test
    fun aFrameTooSmallToFlyFromIsNoFrame() {
        val tiny = ScreenRect(left = 0f, top = 0f, right = 1f, bottom = 1f)
        val transform = CoverFlight.transform(progress = 0f, origin = tiny, destination = destination)
        assertEquals(1f, transform.scale, 0.0001f)
    }

    @Test
    fun theRadiusTravelsFromThePillToThePlayer() {
        // At the start the cover wears the pill's radius — 12 px drawn
        // in a cover that is scaled down, so the radius is divided by
        // the scale.
        val scale = 44f / 300f
        assertEquals(
            12f / scale,
            CoverFlight.cornerRadius(
                progress = 0f,
                scale = scale,
                pillRadius = 12f,
                fullRadius = 28f,
            ),
            0.0001f,
        )
        // At the end it is the player's radius, unscaled.
        assertEquals(
            28f,
            CoverFlight.cornerRadius(
                progress = 1f,
                scale = 1f,
                pillRadius = 12f,
                fullRadius = 28f,
            ),
            0.0001f,
        )
    }

    @Test
    fun aCollapsedScaleKeepsThePlayersRadius() {
        assertEquals(
            28f,
            CoverFlight.cornerRadius(
                progress = 0.5f,
                scale = 0.01f,
                pillRadius = 12f,
                fullRadius = 28f,
            ),
            0.0001f,
        )
    }

    @Test
    fun theCoverFadesInOverTheFirstQuarter() {
        assertEquals(0f, CoverFlight.opacity(progress = 0f), 0.0001f)
        assertEquals(0.5f, CoverFlight.opacity(progress = 0.125f), 0.0001f)
        assertEquals(1f, CoverFlight.opacity(progress = 0.25f), 0.0001f)
        assertEquals(1f, CoverFlight.opacity(progress = 1f), 0.0001f)
    }

    @Test
    fun aProgressOutsideTheFlightIsClamped() {
        val before = CoverFlight.transform(progress = -1f, origin = origin, destination = destination)
        val after = CoverFlight.transform(progress = 2f, origin = origin, destination = destination)
        assertTrue(before.scale < after.scale)
        assertEquals(1f, after.scale, 0.0001f)
    }
}
