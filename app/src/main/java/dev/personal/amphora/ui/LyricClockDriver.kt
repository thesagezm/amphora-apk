//
//  LyricClockDriver.kt
//  app
//
//  The Compose side of the iOS `LyricClock`: the frame-driven
//  playhead the lyrics surfaces ride. The player's position reading
//  advances in half-second steps; the driver interpolates between the
//  readings on the frame clock, so the active line changes when the
//  line changes — not half a second later.
//
//  The driver publishes the *index* of the active line, not the raw
//  position: a frame that lands inside the same line costs nothing
//  downstream (the iOS comment's reason for keeping the lyric rows
//  outside the clock). The swept line needs the raw time, so the
//  clock itself is published too — a screen that needs both rides
//  one clock, not two.
//

package dev.personal.amphora.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import dev.personal.amphora.player.LyricClock
import dev.personal.amphora.player.PlaybackState
import dev.personal.amphora.store.AmphoraStore
import pandoracore.Lyrics

/**
 * The lyrics clock: the interpolated playhead, published as a state.
 *
 * The clock moves every frame while the audio runs and freezes while
 * it is paused. The state is passed down rather than read at the top
 * of a screen: only the surfaces that read it recompose as it moves.
 */
@Composable
fun rememberLyricClock(store: AmphoraStore): State<Double> {
    val elapsed by store.player.elapsed.collectAsState()
    val sampledAt by store.player.elapsedSampledAt.collectAsState()
    val playbackState by store.player.state.collectAsState()
    val offset = store.lyricsOffset

    val playing = playbackState == PlaybackState.playing ||
        playbackState == PlaybackState.buffering
    val clock = remember { mutableStateOf(0.0) }

    // The latest readings, read by the frame loop without restarting it.
    val currentElapsed by rememberUpdatedState(elapsed)
    val currentSampledAt by rememberUpdatedState(sampledAt)
    val currentOffset by rememberUpdatedState(offset)

    // Playing: the frame clock, interpolating between the readings.
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        while (true) {
            withFrameNanos {
                clock.value = LyricClock.elapsed(
                    now = System.nanoTime() / 1_000_000,
                    elapsed = currentElapsed,
                    sampledAt = currentSampledAt,
                    isPlaying = true,
                    offset = currentOffset,
                )
            }
        }
    }
    // Paused: the last reading is the position — recomputed whenever
    // the reading or the offset changes.
    LaunchedEffect(elapsed, offset, playing) {
        if (playing) return@LaunchedEffect
        clock.value = elapsed + offset
    }
    return clock
}

/**
 * The active line of the synchronised lyrics, tracked on the clock.
 * `null` while there are no synchronised lyrics (plain text,
 * instrumental, or nothing found yet).
 */
@Composable
fun rememberActiveLyricLine(store: AmphoraStore, lyrics: Lyrics?): State<Int?> {
    val clock = rememberLyricClock(store)
    return rememberActiveLyricLine(clock, lyrics)
}

/**
 * The active line, derived from a clock the caller owns — so a screen
 * that needs the raw time (the swept line) and the index (the list's
 * highlight) rides one clock, not two.
 *
 * The index is *derived*: a frame that lands inside the same line
 * costs nothing downstream.
 */
@Composable
fun rememberActiveLyricLine(clock: State<Double>, lyrics: Lyrics?): State<Int?> {
    val synced = lyrics?.takeIf { it.isSynced }
    return remember(synced, clock) {
        derivedStateOf { synced?.activeLineIndex(at = clock.value) }
    }
}

/**
 * The line the panel *scrolls* to: the one that will sing within the
 * run-up window, so the scroll lands as the line begins instead of
 * chasing it (iOS's scroll lead).
 *
 * Derived, like the active index: a frame inside the same line costs
 * nothing downstream.
 */
@Composable
fun rememberLeadLyricLine(clock: State<Double>, lyrics: Lyrics?): State<Int?> {
    val synced = lyrics?.takeIf { it.isSynced }
    return remember(synced, clock) {
        derivedStateOf { LyricScroll.leadIndex(synced, at = clock.value) }
    }
}
