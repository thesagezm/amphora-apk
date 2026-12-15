//
//  LyricFalloffTest.kt
//  app
//
//  BitChord's falloff from the sung line: the rows around it dim and
//  soften, so the eye lands on the line being sung.
//

package dev.personal.amphora.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LyricFalloffTest {

    @Test
    fun theSungLineIsUntouched() {
        assertEquals(1f, LyricFalloff.alpha(distance = 0, isActive = true), 0.0001f)
        assertEquals(0f, LyricFalloff.blur(distance = 0, isActive = true), 0.0001f)
    }

    @Test
    fun theNearFieldDimsAndSoftens() {
        assertEquals(0.8f, LyricFalloff.alpha(distance = 1, isActive = false), 0.0001f)
        assertEquals(0.7f, LyricFalloff.alpha(distance = 2, isActive = false), 0.0001f)
        assertEquals(1f, LyricFalloff.blur(distance = 1, isActive = false), 0.0001f)
        assertEquals(1f, LyricFalloff.blur(distance = 2, isActive = false), 0.0001f)
    }

    @Test
    fun theMiddleFieldBlursMore() {
        assertEquals(0.58f, LyricFalloff.alpha(distance = 3, isActive = false), 0.0001f)
        assertEquals(1.7f, LyricFalloff.blur(distance = 3, isActive = false), 0.0001f)
        assertEquals(0.46f, LyricFalloff.alpha(distance = 4, isActive = false), 0.0001f)
        assertEquals(2.4f, LyricFalloff.blur(distance = 4, isActive = false), 0.0001f)
    }

    @Test
    fun theFarFieldIsDimButSharpAgain() {
        assertEquals(0.35f, LyricFalloff.alpha(distance = 9, isActive = false), 0.0001f)
        assertEquals(0f, LyricFalloff.blur(distance = 9, isActive = false), 0.0001f)
    }

    @Test
    fun withoutASungLineEveryRowRests() {
        assertEquals(0.35f, LyricFalloff.alpha(distance = null, isActive = false), 0.0001f)
        assertEquals(0f, LyricFalloff.blur(distance = null, isActive = false), 0.0001f)
    }
}
