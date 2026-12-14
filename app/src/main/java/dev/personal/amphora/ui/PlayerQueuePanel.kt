//
//  PlayerQueuePanel.kt
//  app
//
//  Port of Amphora/UI/PlayerQueuePanel.swift — BitChord's queue panel,
//  read-only. Pandora's station queue is server-driven: the server
//  decides what comes next and the client cannot reorder it, so the
//  rows are the Pithos-style "Up Next" rows in a frosted panel. The
//  panel rides in the player's flexible region in place of the artwork;
//  the header, scrubber and transport stay live underneath, because
//  playback continues while the queue is open.
//
//  Port delta: iOS's `.regularMaterial` is a blur of what is behind the
//  panel; Android's frosted look is a translucent white surface over
//  the player's ambient backdrop (`Theme.playerSurface`), with the
//  same hairline stroke.
//

package dev.personal.amphora.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.personal.amphora.store.AmphoraStore
import pandoracore.Track

/**
 * The frosted "Up Next" panel. The rows are read-only — the queue is
 * the server's — and the list scrolls inside the panel while the
 * playback continues underneath.
 */
@Composable
fun PlayerQueuePanel(store: AmphoraStore, modifier: Modifier = Modifier) {
    val upcoming by store.player.upcomingTracks.collectAsState()
    val shape = RoundedCornerShape(Theme.radiusCard)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Theme.tokens().playerSurface)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .semantics {
                contentDescription = if (upcoming.isEmpty()) {
                    "Nothing queued"
                } else {
                    "Up next: ${upcoming.joinToString(", ") { it.title }}"
                }
            },
    ) {
        if (upcoming.isEmpty()) {
            QueueEmptyState()
        } else {
            QueueHeader(firstTitle = upcoming.first().title)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 20.dp,
                    vertical = 8.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(upcoming, key = { _, track -> track.trackToken }) { index, track ->
                    QueueRow(track = track, position = index + 1)
                }
            }
        }
    }
}

/** "Up Next" with the immediate title — the header the collapsed
 *  disclosure carried, kept so nothing is lost in the swap. */
@Composable
private fun QueueHeader(firstTitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Up Next",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
        Text(
            text = firstTitle,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.45f),
            maxLines = 1,
        )
    }
}

/** One queued track: its place, its cover, its credit. */
@Composable
private fun QueueRow(track: Track, position: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$position",
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            color = Color.White.copy(alpha = 0.35f),
            modifier = Modifier.width(18.dp),
        )
        CachedArtwork(
            urlString = track.artworkUrl,
            cornerRadius = 6.dp,
            modifier = Modifier.size(40.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontSize = 15.sp,
                color = Color.White,
                maxLines = 1,
            )
            Text(
                text = track.artist,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.6f),
                maxLines = 1,
            )
        }
        if (track.isAdvertisement) {
            Text(
                text = "AD",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFD60A),
            )
        }
    }
}

/** "Nothing queued" — the panel's empty state (iOS's
 *  `ContentUnavailableView`). */
@Composable
private fun QueueEmptyState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = "Nothing queued",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
            Text(
                text = "The station's next tracks will appear here.",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.6f),
            )
        }
    }
}
