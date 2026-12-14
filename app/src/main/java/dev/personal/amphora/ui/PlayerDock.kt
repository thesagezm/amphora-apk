//
//  PlayerDock.kt
//  app
//
//  Port of Amphora/UI/PlayerDock.swift — the player's frosted dock row
//  (BitChord's PlayerActionRow): the secondary toggles under the
//  transport — the lyrics panel, the queue panel, the sleep timer — as
//  frosted discs, so the toolbar above stays ellipsis + Done. The
//  active states are carried by the discs themselves: the panel that is
//  open, the timer that is running.
//
//  Pandora variations: a live radio stream has no queue (its disc is
//  not offered) and no lyrics unless the station's current song has
//  been identified; the sleep timer always applies.
//
//  Port delta: iOS's fourth disc is the AirPlay route picker. The
//  Android port keeps the route as a caption (the "Car Audio" capsule)
//  and the system output switcher — AGENTS.md deprioritizes a custom
//  output picker — so the dock carries three discs.
//

package dev.personal.amphora.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.personal.amphora.store.ArtworkThemeController
import dev.personal.amphora.support.rememberHaptics

/**
 * The player's dock row: the lyrics, queue and sleep-timer discs.
 *
 * The discs are exclusive — opening the queue closes the lyrics, and
 * the other way round (iOS's rule): the player's flexible region shows
 * one panel at a time.
 */
@Composable
fun PlayerDock(
    isShowingLyrics: Boolean,
    isShowingQueue: Boolean,
    showsLyrics: Boolean,
    showsQueue: Boolean,
    sleepTimerLabel: String?,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onSleepTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val accent = ArtworkThemeController.colors.accent.asColor()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showsLyrics) {
            DockDisc(
                symbol = Icons.Rounded.FormatQuote,
                label = if (isShowingLyrics) "Hide lyrics" else "Show lyrics",
                isActive = isShowingLyrics,
                accent = accent,
                onClick = {
                    haptics.light()
                    onToggleLyrics()
                },
            )
        }
        if (showsQueue) {
            DockDisc(
                symbol = Icons.Rounded.QueueMusic,
                label = if (isShowingQueue) "Hide queue" else "Show queue",
                isActive = isShowingQueue,
                accent = accent,
                onClick = {
                    haptics.light()
                    onToggleQueue()
                },
            )
        }
        DockDisc(
            symbol = Icons.Rounded.Bedtime,
            label = if (sleepTimerLabel == null) {
                "Sleep Timer…"
            } else {
                "Sleep Timer ($sleepTimerLabel)…"
            },
            isActive = sleepTimerLabel != null,
            accent = accent,
            onClick = {
                haptics.light()
                onSleepTimer()
            },
        )
    }
}

/**
 * One frosted disc: the glyph, the hairline ring and — when it is the
 * open panel or the running timer — the accent tint that says so.
 */
@Composable
private fun DockDisc(
    symbol: ImageVector,
    label: String,
    isActive: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Theme.tokens().playerSurface)
            .border(
                width = 1.dp,
                color = if (isActive) {
                    accent.copy(alpha = 0.45f)
                } else {
                    Color.White.copy(alpha = 0.08f)
                },
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = label
                if (isActive) {
                    stateDescription = "Selected"
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = symbol,
            contentDescription = null,
            tint = if (isActive) accent else Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}
