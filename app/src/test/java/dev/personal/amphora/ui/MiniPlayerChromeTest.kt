//
//  MiniPlayerChromeTest.kt
//  app
//
//  The mini-player's chrome rules: the play button's glyph, and where
//  the text's edge fade begins.
//

package dev.personal.amphora.ui

import dev.personal.amphora.player.PlaybackState
import org.junit.Assert.assertEquals
import org.junit.Test

class MiniPlayerChromeTest {

    @Test
    fun aResolvingStreamShowsASpinner() {
        assertEquals(MiniGlyph.Buffering, MiniGlyph.of(PlaybackState.buffering))
    }

    @Test
    fun playingShowsThePauseGlyph() {
        assertEquals(MiniGlyph.Playing, MiniGlyph.of(PlaybackState.playing))
    }

    @Test
    fun pausedShowsThePlayGlyph() {
        assertEquals(MiniGlyph.Paused, MiniGlyph.of(PlaybackState.paused))
    }

    @Test
    fun anIdlePlayerShowsThePlayGlyph() {
        assertEquals(MiniGlyph.Paused, MiniGlyph.of(PlaybackState.idle))
    }

    @Test
    fun aFailedEngineShowsThePlayGlyph() {
        assertEquals(MiniGlyph.Paused, MiniGlyph.of(PlaybackState.failed))
    }

    @Test
    fun theTextFadesOverTheLastTwelvePercent() {
        assertEquals(0.88f, TEXT_FADE_START, 0.0001f)
    }
}
