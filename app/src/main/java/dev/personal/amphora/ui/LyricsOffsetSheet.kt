//
//  LyricsOffsetSheet.kt
//  app
//
//  Port of Amphora/UI/LyricsOffsetSheet.swift — BitChord's offset
//  sheet: a provider's sync can run slightly ahead of or behind the
//  audio, and singers notice half-second drift that no provider call
//  can fix. The slider nudges the lyrics clock live (the lines follow
//  every step in memory); the offset is persisted once, on dismissal,
//  through the store's intent — the volume slider's pattern.
//
//  The offset rides the lyrics only: the audio is never touched.
//

package dev.personal.amphora.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.personal.amphora.store.AmphoraStore
import dev.personal.amphora.store.ArtworkThemeController
import kotlin.math.abs
import kotlin.math.round

/** BitChord's range: five seconds is generous for sync drift. */
private const val OFFSET_MIN = -5.0
private const val OFFSET_MAX = 5.0

/** The slider's step: a tenth of a second (iOS's rounding). */
private const val OFFSET_STEP = 0.1

/**
 * The lyrics-timing sheet: the live offset, the slider and the reset.
 */
@Composable
fun LyricsOffsetSheet(store: AmphoraStore, onDismiss: () -> Unit) {
    val theme = Theme.tokens()
    val accent = ArtworkThemeController.colors.accent.asColor()
    // The sheet's own draft while dragging — the store's live value
    // follows every step, the disk write happens once via the intent.
    var draft by remember { mutableStateOf(store.lyricsOffset) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Lyrics Timing",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = labelColor(theme),
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = {
                // Persist exactly where the slider rests.
                store.setLyricsOffsetLive(draft)
                store.send(AmphoraStore.Intent.SetLyricsOffset(draft))
                onDismiss()
            }) {
                Text("Done", color = theme.accentText)
            }
        }
        // The live value, big enough to read while singing.
        Text(
            text = offsetLabel(draft),
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = labelColor(theme),
        )
        Slider(
            value = draft.toFloat(),
            onValueChange = {
                val stepped = (round(it.toDouble() / OFFSET_STEP) * OFFSET_STEP)
                draft = stepped.coerceIn(OFFSET_MIN, OFFSET_MAX)
                store.setLyricsOffsetLive(draft)
            },
            onValueChangeFinished = {
                store.send(AmphoraStore.Intent.SetLyricsOffset(draft))
            },
            valueRange = OFFSET_MIN.toFloat()..OFFSET_MAX.toFloat(),
            // 0.1 s steps over a 10 s range: 100 intervals.
            steps = 99,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = theme.progressTrack,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "Lyrics timing offset"
                    stateDescription = offsetLabel(draft)
                },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("−5 s", fontSize = 12.sp, color = secondaryColor(theme))
            Text("0", fontSize = 12.sp, color = secondaryColor(theme))
            Text("+5 s", fontSize = 12.sp, color = secondaryColor(theme))
        }
        Text(
            text = "Slide right if the lyrics run behind the song, left if they run " +
                "ahead. The timing is remembered for every song.",
            fontSize = 13.sp,
            color = secondaryColor(theme),
            textAlign = TextAlign.Center,
        )
        if (draft != 0.0) {
            Button(
                onClick = {
                    draft = 0.0
                    store.setLyricsOffsetLive(0.0)
                    store.send(AmphoraStore.Intent.SetLyricsOffset(0.0))
                },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(Theme.radiusM),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.copy(alpha = 0.16f),
                    contentColor = accent,
                ),
            ) {
                Text("Reset to 0")
            }
        }
    }
}

/** "+1.2 s" — the sign is the point. */
private fun offsetLabel(value: Double): String {
    val sign = when {
        value > 0.0 -> "+"
        value < 0.0 -> "−"
        else -> ""
    }
    return "$sign${round(abs(value) * 10.0) / 10.0} s"
}
