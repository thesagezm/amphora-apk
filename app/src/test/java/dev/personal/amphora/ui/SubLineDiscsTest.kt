//
//  SubLineDiscsTest.kt
//  app
//
//  The lyrics panel's sub-line discs: the translation disc's mode for
//  each translation state, the romanization disc's earned place, and
//  the translation's visibility rule.
//

package dev.personal.amphora.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import dev.personal.amphora.store.LyricsTranslationState
import pandoracore.LyricLine
import pandoracore.Lyrics

class SubLineDiscsTest {

    @Test
    fun theTranslationDiscAsksForTheTranslation() {
        assertEquals(
            TranslationDiscMode.Request,
            SubLineDiscs.translationMode(LyricsTranslationState.None),
        )
    }

    @Test
    fun aFailedTranslationAsksAgain() {
        assertEquals(
            TranslationDiscMode.Request,
            SubLineDiscs.translationMode(LyricsTranslationState.Failed("offline")),
        )
    }

    @Test
    fun theTranslationDiscSpinsWhileTheRequestIsInFlight() {
        assertEquals(
            TranslationDiscMode.Loading,
            SubLineDiscs.translationMode(LyricsTranslationState.Translating),
        )
    }

    @Test
    fun theTranslationDiscTogglesOnceTheTranslationIsHere() {
        assertEquals(
            TranslationDiscMode.Toggle,
            SubLineDiscs.translationMode(LyricsTranslationState.Translated),
        )
    }

    @Test
    fun thereIsNoDiscWhenTheLyricsAreAlreadyEnglish() {
        assertEquals(
            TranslationDiscMode.Hidden,
            SubLineDiscs.translationMode(LyricsTranslationState.AlreadyEnglish),
        )
    }

    @Test
    fun theRomanizationDiscEarnsItsPlaceOnlyWithARomanization() {
        assertFalse(SubLineDiscs.romanizationAvailable(null))
        assertFalse(
            SubLineDiscs.romanizationAvailable(
                Lyrics(lines = listOf(LyricLine(timestamp = 1.0, text = "one"))),
            ),
        )
        assertTrue(
            SubLineDiscs.romanizationAvailable(
                Lyrics(
                    lines = listOf(
                        LyricLine(timestamp = 1.0, text = "one"),
                        LyricLine(timestamp = 2.0, text = "two", romanization = "ni"),
                    ),
                ),
            ),
        )
    }

    @Test
    fun theTranslationShowsOnlyWhenItHasArrivedAndIsNotHidden() {
        assertTrue(
            SubLineDiscs.isTranslationShown(
                LyricsTranslationState.Translated,
                isVisible = true,
            ),
        )
        assertFalse(
            SubLineDiscs.isTranslationShown(
                LyricsTranslationState.Translated,
                isVisible = false,
            ),
        )
        assertFalse(
            SubLineDiscs.isTranslationShown(
                LyricsTranslationState.None,
                isVisible = true,
            ),
        )
    }
}
