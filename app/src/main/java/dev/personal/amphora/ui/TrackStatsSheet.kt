//
//  TrackStatsSheet.kt
//  app
//
//  Port of Amphora/UI/TrackStatsSheet.swift — BitChord's "stats for
//  nerds" sheet, adapted to what Pandora actually exposes: the stream
//  variant the player is really using (bitrate, encoding — the same
//  chip data the header carries, now with the full story), the track's
//  length, its album and station, where the audio is going, and what
//  the lyrics lookup found. Every row is honest data from the store —
//  nothing invented for the sake of the aesthetic (the protocol has no
//  bit depth or sample rate to report; a live stream has no length).
//

package dev.personal.amphora.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.personal.amphora.store.AmphoraStore
import dev.personal.amphora.support.TimeFormat
import pandoracore.Track
import pandoracore.isRadio

/**
 * The stats sheet: what is playing, how it is being streamed, where
 * the audio is going and what the lyrics lookup found.
 */
@Composable
fun TrackStatsSheet(store: AmphoraStore, onDismiss: () -> Unit) {
    val theme = Theme.tokens()
    val track by store.player.currentTrack.collectAsState()
    val route by store.player.outputRouteName.collectAsState()
    val lyrics = store.lyrics

    // The station behind the track: a radio stream names the station
    // the user picked, a Pandora track names its station.
    val stationName = if (track?.isRadio == true) {
        store.currentRadioStation?.name ?: track?.title
    } else {
        store.currentStation?.name
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Track Stats",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = labelColor(theme),
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text("Done", color = theme.accentText)
            }
        }
        SectionHeader("Playback")
        val current = track
        if (current != null) {
            StatsRow("Title", current.title)
            StatsRow("Artist", current.artist)
            if (!current.isRadio && current.album.isNotEmpty()) {
                StatsRow("Album", current.album)
            }
            StatsRow(
                "Length",
                if (current.isRadio) "Live" else TimeFormat.string(current.duration.toDouble()),
            )
            StatsRow("Quality", qualityDescription(current))
        } else {
            StatsRow("State", "Nothing playing")
        }
        if (stationName != null) {
            StatsRow("Station", stationName)
        }
        StatsRow("Output", route ?: "Phone speaker")

        if (lyrics != null) {
            SectionHeader("Lyrics")
            StatsRow("Source", lyricsSource(lyrics))
            if (store.lyricsOffset != 0.0) {
                StatsRow("Timing offset", offsetLabel(store.lyricsOffset))
            }
        }
    }
}

/** One section's title (iOS's `Section("Playback")`). */
@Composable
private fun SectionHeader(title: String) {
    val theme = Theme.tokens()
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = secondaryColor(theme),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 4.dp),
    )
}

/** One row: the label and the honest value behind it. */
@Composable
private fun StatsRow(label: String, value: String) {
    val theme = Theme.tokens()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = labelColor(theme),
            modifier = Modifier.width(104.dp),
        )
        Text(
            text = value,
            fontSize = 15.sp,
            color = secondaryColor(theme),
            maxLines = 2,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * The variant the player streams, spelled out — "128 kbps · MP3". A
 * live stream reports itself honestly: the directory does not carry a
 * guaranteed bitrate.
 */
private fun qualityDescription(track: Track): String {
    if (track.isRadio) return "Live stream"
    val variant = track.preferredVariant ?: return "—"
    val encoding = when (variant.encoding.lowercase()) {
        "mp3" -> "MP3"
        "aacplus" -> "AAC+"
        "aac" -> "AAC"
        else -> variant.encoding.uppercase()
    }
    return "${variant.bitrate} kbps · $encoding"
}

/** What the lyrics lookup found — the same wording the lyrics panel
 *  uses. */
private fun lyricsSource(lyrics: pandoracore.Lyrics): String = when {
    lyrics.isSynced -> "Synchronised · ${lyrics.lines.size} lines"
    !lyrics.plainText.isNullOrEmpty() -> "Plain text"
    lyrics.instrumental -> "Instrumental"
    else -> "None found"
}

/** The timing offset as the stats sheet spells it: "+1.2 s". */
private fun offsetLabel(value: Double): String =
    String.format(java.util.Locale.US, "%+.1f s", value)
