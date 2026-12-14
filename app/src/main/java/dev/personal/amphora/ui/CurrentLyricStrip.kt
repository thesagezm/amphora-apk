//
//  CurrentLyricStrip.kt
//  app
//
//  Port of Amphora/UI/CurrentLyricStrip.swift — BitChord's strip: the
//  single sung line riding above the scrubber while the lyrics panel is
//  closed — the reader sees the words without leaving the player.
//  Clock-driven on the same interpolated playhead the panel scrolls on
//  (`LyricClock`), so it follows the song continuously; tapping it
//  opens the lyrics. Radio's identified song works like any track —
//  its synthetic-track lyrics ride the same store path — and nothing
//  shows while lyrics are unavailable or the song has none.
//

package dev.personal.amphora.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.personal.amphora.store.AmphoraStore
import dev.personal.amphora.support.rememberHaptics

/**
 * The sung line, above the scrubber. Nothing renders without
 * synchronised lyrics.
 */
@Composable
fun CurrentLyricStrip(store: AmphoraStore, onOpenLyrics: () -> Unit) {
    val lyrics = store.lyrics?.takeIf { it.isSynced } ?: return
    val theme = Theme.tokens()
    val haptics = rememberHaptics()
    val index by rememberActiveLyricLine(store, lyrics)
    val line = index?.let { lyrics.lines.getOrNull(it)?.text }

    // A fixed strip: the scrubber never shifts when a line ends and the
    // next has not started yet.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 16.dp)
            .clickable {
                haptics.light()
                onOpenLyrics()
            }
            .semantics {
                contentDescription = if (line != null) {
                    "Current lyric line: $line"
                } else {
                    "Current lyric line"
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (line != null) {
            Text(
                text = line,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = secondaryColor(theme),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }
}
