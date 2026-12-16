//
//  MiniPlayer.kt
//  app
//
//  Port of Amphora/UI/MiniPlayer.swift — the compact player card
//  floating above the tab bar while something plays: rounded surface, a
//  progress hairline along its top edge, artwork, title/artist, play
//  and skip. The full-player sheet is owned by MainTabView (one
//  instance for the whole shell), so tab switches never tear it down —
//  the card itself only reports taps through `onOpen`.
//
//  Port deltas (documented per AGENTS.md):
//  - The AirPlay route picker is out of scope (AGENTS.md deprioritizes
//    the output picker; system output switching first). The route
//    *awareness* is ported: when the audio is going to an external
//    output, the card's second line names it (the iOS caption rule)
//    with the speaker glyph beside it.
//  - SF Symbols map to Material glyphs (speaker = the radio tile's
//    fallback stays in RadioStationArtwork).
//  - The card's drag detector is written by hand rather than with
//    `detectDragGestures`: the open button inside the card consumes the
//    pointer-up, and the detector has to see the release anyway. The
//    tap inside the card therefore checks the travelled distance
//    before it opens the player (the iOS gesture cancels the button's
//    tap once it recognises).
//

package dev.personal.amphora.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.personal.amphora.store.AmphoraStore
import dev.personal.amphora.support.rememberHaptics
import pandoracore.isRadio
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * The pill's edge fade — BitChord's `fadeOverflow` instead of a
 * marquee: white until 88 % of the width, then out to nothing. The
 * mask is drawn over the text column, so a short title never reaches
 * the slope; only the layout's own edge does.
 */
private val textFadeMask = Brush.horizontalGradient(
    0f to Color.White,
    TEXT_FADE_START to Color.White,
    1f to Color.Transparent,
)

@Composable
fun MiniPlayer(
    store: AmphoraStore,
    flight: ArtworkFlightCoordinator? = null,
    onOpen: () -> Unit,
) {
    val theme = Theme.tokens()
    val haptics = rememberHaptics()
    val track by store.player.currentTrack.collectAsState()
    val isPlaying by store.player.state.collectAsState()
    val elapsed by store.player.elapsed.collectAsState()
    val duration by store.player.duration.collectAsState()
    // Where the audio is going (iOS `outputRouteName`): the card's
    // second line names the external output while the audio is routed
    // away from the phone's own speaker.
    val route by store.player.outputRouteName.collectAsState()

    val current = track
    val playing = isPlaying == dev.personal.amphora.player.PlaybackState.playing ||
        isPlaying == dev.personal.amphora.player.PlaybackState.buffering
    val isRadioStream = current?.isRadio == true
    // What the play button shows (the iOS `ZStack`): while the stream
    // is still resolving, a spinner — the play glyph would be a lie.
    // The footprint never changes, so the slot never shifts.
    val playbackGlyph = MiniGlyph.of(isPlaying)

    // The card's gesture bookkeeping (iOS's `@GestureState pull` plus
    // the drag detector's own travel). Plain fields, not Compose state:
    // the gesture reads them on every pointer event and nothing in the
    // card's layout depends on them.
    val drag = remember { MiniPlayerDrag() }
    // The pull's target — the card rides the finger upward on a
    // damped curve, then springs home on release.
    val pullTarget = remember { mutableFloatStateOf(0f) }
    val lift by animateFloatAsState(
        targetValue = pullTarget.floatValue,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "mini-pull",
    )

    Column(
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .padding(bottom = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(Theme.radiusCard),
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.35f),
                )
                .background(theme.surface, RoundedCornerShape(Theme.radiusCard))
                // The pill rides the finger upward while it is pulled.
                .offset { IntOffset(0, lift.roundToInt()) }
                // One detector for both axes, decided at release (the
                // iOS `cardGesture`): a leftward swipe skips, an upward
                // pull opens the full player.
                .pointerInput(isRadioStream) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        drag.reset()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null) break
                            if (change.changedToUpIgnoreConsumed()) {
                                // Released: the travel decides.
                                val action = MiniPlayerGesture.action(
                                    horizontal = drag.horizontal,
                                    vertical = drag.vertical,
                                    isRadio = isRadioStream,
                                )
                                pullTarget.floatValue = 0f
                                when (action) {
                                    MiniPlayerGesture.Action.Skip -> {
                                        haptics.medium()
                                        store.send(AmphoraStore.Intent.SkipToNext)
                                    }

                                    MiniPlayerGesture.Action.Open -> {
                                        haptics.light()
                                        onOpen()
                                    }

                                    MiniPlayerGesture.Action.None -> Unit
                                }
                                break
                            }
                            val delta = change.positionChange()
                            if (delta != Offset.Zero) {
                                drag.horizontal += delta.x
                                drag.vertical += delta.y
                                drag.distance = hypot(drag.horizontal, drag.vertical)
                                if (drag.distance >= MiniPlayerGesture.MINIMUM_DISTANCE) {
                                    // The gesture has claimed the
                                    // drag: the card follows the
                                    // finger up, and the tap inside
                                    // the card is no longer a tap.
                                    change.consume()
                                    pullTarget.floatValue =
                                        MiniPlayerGesture.liftOffset(drag.vertical)
                                }
                            }
                        }
                    }
                },
        ) {
            // The card's content: the open button, then the transport.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                // A drag that the card's gesture
                                // claimed is not a tap: the swipe
                                // skips, the pull opens.
                                if (drag.distance < MiniPlayerGesture.MINIMUM_DISTANCE) {
                                    onOpen()
                                }
                            },
                        )
                        .semantics { contentDescription = "Open now playing" },
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // A radio stream has no album art — it has a
                    // favicon, which is usually a 16×16 icon or missing
                    // entirely. The generated station tile covers both
                    // cases.
                    //
                    // The cover reports its place on screen: it is the
                    // artwork flight's origin (iOS's `WindowFrameProbe`).
                    val coverModifier = Modifier
                        .size(44.dp)
                        .let { base ->
                            if (flight == null) {
                                base
                            } else {
                                base.onGloballyPositioned { coordinates ->
                                    flight.reportMiniCover(coordinates.screenRect())
                                }
                            }
                        }
                    if (isRadioStream) {
                        RadioStationArtwork(
                            stationName = current.title,
                            faviconURL = current.artworkUrl,
                            cornerRadius = Theme.radiusS + 2.dp,
                            minimumArtworkPixels = 64,
                            modifier = coverModifier,
                        )
                    } else {
                        CachedArtwork(
                            urlString = current?.artworkUrl,
                            cornerRadius = Theme.radiusS + 2.dp,
                            modifier = coverModifier,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            // BitChord's `fadeOverflow` instead of a
                            // marquee: the text runs out into the
                            // fade rather than an ellipsis. The mask
                            // is on the *column*, so a short title
                            // never touches the slope — only the
                            // layout's own edge does.
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = textFadeMask,
                                    blendMode = BlendMode.DstIn,
                                )
                            },
                    ) {
                        Text(
                            text = current?.title.orEmpty(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = labelColor(theme),
                            maxLines = 1,
                        )
                        // The second line: the artist normally, the name
                        // of the device the music is playing on while the
                        // audio is routed somewhere else (iOS's caption
                        // rule — the route wins over the artist).
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
                        ) {
                            if (route != null) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = theme.accentText,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                            Text(
                                text = route ?: current?.artist.orEmpty(),
                                fontSize = 11.sp,
                                color = if (route != null) theme.accentText else secondaryColor(theme),
                                maxLines = 1,
                            )
                        }
                    }
                }
                MiniTransportButton(
                    circled = true,
                    label = if (playing) "Pause" else "Play",
                    onClick = {
                        haptics.light()
                        store.send(AmphoraStore.Intent.TogglePlayback)
                    },
                ) {
                    Crossfade(
                        targetState = playbackGlyph,
                        animationSpec = tween(durationMillis = 200),
                        label = "mini-glyph",
                    ) { glyph ->
                        when (glyph) {
                            MiniGlyph.Buffering -> CircularProgressIndicator(
                                modifier = Modifier.size(17.dp),
                                color = theme.accentGlyph.copy(alpha = 0.85f),
                                strokeWidth = 2.dp,
                            )

                            MiniGlyph.Playing -> TransportGlyph(
                                kind = TransportGlyphKind.pause,
                                size = 17.dp,
                                color = theme.accentGlyph.copy(alpha = 0.85f),
                            )

                            MiniGlyph.Paused -> TransportGlyph(
                                kind = TransportGlyphKind.play,
                                size = 17.dp,
                                color = theme.accentGlyph.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
                MiniTransportButton(
                    circled = false,
                    // A radio stream has no next track — the button
                    // stops it instead.
                    label = if (isRadioStream) "Stop radio" else "Next track",
                    onClick = {
                        haptics.medium()
                        if (isRadioStream) {
                            store.send(AmphoraStore.Intent.StopRadio)
                        } else {
                            store.send(AmphoraStore.Intent.SkipToNext)
                        }
                    },
                ) {
                    TransportGlyph(
                        kind = if (isRadioStream) {
                            TransportGlyphKind.stop
                        } else {
                            TransportGlyphKind.next
                        },
                        size = 17.dp,
                        color = labelColor(theme),
                    )
                }
            }
            // The progress hairline along the card's top edge (the port
            // of MiniPlayerProgress; the accent gradient from iOS).
            MiniPlayerProgress(
                elapsed = elapsed,
                duration = duration,
                accent = theme.accent,
                accentSecondary = theme.accentSecondary,
                progressTrack = theme.progressTrack,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

/**
 * The card's gesture bookkeeping: how far the finger has travelled, and
 * in which direction. Plain fields — the gesture writes them on every
 * pointer event, and nothing in the card's layout reads them.
 */
private class MiniPlayerDrag {
    /** The horizontal travel of the current drag. */
    var horizontal: Float = 0f

    /** The vertical travel of the current drag. */
    var vertical: Float = 0f

    /** The straight-line distance the finger has travelled. */
    var distance: Float = 0f

    /** A fresh drag: the travel starts at nothing again. */
    fun reset() {
        horizontal = 0f
        vertical = 0f
        distance = 0f
    }
}

/**
 * The card's top-edge progress hairline. Deliberately its own view: the
 * per-tick `elapsed` read re-renders only this 2.5 dp strip, never the
 * card's content (the iOS @Observable per-property tracking, kept by
 * isolating the flow reads here).
 */
@Composable
private fun MiniPlayerProgress(
    elapsed: Double,
    duration: Double,
    accent: Color,
    accentSecondary: Color,
    progressTrack: Color,
    modifier: Modifier = Modifier,
) {
    val fraction = if (duration > 0) {
        (elapsed / duration).coerceIn(0.0, 1.0)
    } else {
        0.0
    }
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.5.dp),
    ) {
        // iOS clips the strip to the card's rounded shape; the two
        // rounded ends are drawn here instead (same effect, cheap).
        drawRoundRect(
            color = progressTrack,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f),
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(accent, accentSecondary)),
            size = androidx.compose.ui.geometry.Size(size.width * fraction.toFloat(), size.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f),
        )
    }
}

/** One 44dp transport control around a glyph (the PressableButtonStyle
 *  port; the play variant carries the 34dp accent circle behind the
 *  glyph, as iOS does for both glyph states). */
@Composable
private fun MiniTransportButton(
    circled: Boolean,
    label: String,
    onClick: () -> Unit,
    glyph: @Composable () -> Unit,
) {
    val theme = Theme.tokens()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) Pressable.pressedScale else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.55f,
            stiffness = Pressable.springStiffness,
        ),
        label = "mini-press-scale",
    )
    val opacity by animateFloatAsState(
        targetValue = if (isPressed) Pressable.pressedOpacity else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.55f,
            stiffness = Pressable.springStiffness,
        ),
        label = "mini-press-opacity",
    )

    Box(
        modifier = Modifier
            // 48 dp touch target (AGENTS.md's accessibility floor); the
            // visible accent circle stays 34 dp, so the iOS look is
            // untouched.
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = opacity
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (circled) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(theme.accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) { glyph() }
        } else {
            glyph()
        }
    }
}
