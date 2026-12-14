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
//  outside the clock).
//

package dev.personal.amphora.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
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
 * The active line of the synchronised lyrics, tracked on the frame
 * clock. `null` while there are no synchronised lyrics (plain text,
 * instrumental, or nothing found yet).
 */
@Composable
fun rememberActiveLyricLine(store: AmphoraStore, lyrics: Lyrics?): State<Int?> {
    val elapsed by store.player.elapsed.collectAsState()
    val sampledAt by store.player.elapsedSampledAt.collectAsState()
    val playbackState by store.player.state.collectAsState()
    val offset = store.lyricsOffset

    val playing = playbackState == PlaybackState.playing ||
        playbackState == PlaybackState.buffering
    val synced = lyrics?.takeIf { it.isSynced }
    val index = remember { mutableStateOf<Int?>(null) }

    // The latest readings, read by the frame loop without restarting it.
    val currentElapsed by rememberUpdatedState(elapsed)
    val currentSampledAt by rememberUpdatedState(sampledAt)
    val currentOffset by rememberUpdatedState(offset)
    val currentSynced by rememberUpdatedState(synced)

    // Playing: the frame clock, interpolating between the readings.
    LaunchedEffect(synced, playing) {
        if (!playing) return@LaunchedEffect
        while (true) {
            withFrameNanos {
                val clock = LyricClock.elapsed(
                    now = System.nanoTime() / 1_000_000,
                    elapsed = currentElapsed,
                    sampledAt = currentSampledAt,
                    isPlaying = true,
                    offset = currentOffset,
                )
                val next = currentSynced?.activeLineIndex(at = clock)
                if (next != index.value) index.value = next
            }
        }
    }
    // Paused: the last reading is the position — recomputed whenever
    // the reading, the offset or the lyrics change.
    LaunchedEffect(elapsed, offset, synced, playing) {
        if (playing) return@LaunchedEffect
        index.value = synced?.activeLineIndex(at = elapsed + offset)
    }
    return index
}
