//
//  SubLineBar.kt
//  app
//
//  Port of Amphora/UI/LyricsPanel.swift's translationBar — BitChord's
//  frosted discs: the romanization toggle, the translation disc and the
//  timing disc. Each is a 34 dp circle riding a 44 dp hit target (the
//  iOS disc is below the touch-target floor, so the target is larger
//  than the disc). A disc is accent-filled while its content is on
//  screen; the translation disc shows a spinner while its request is in
//  flight.
//
//  The state text sits on the left; the discs sit on the right. The
//  romanization disc earns its place only when some line carries a
//  romanization, and the translation disc disappears entirely when the
//  lyrics are already English — there is nothing to ask for.
//
//  The disc's own rules are pure, so they are testable without a
//  device: `SubLineDiscs`.
//

package dev.personal.amphora.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.personal.amphora.store.AmphoraStore
import dev.personal.amphora.store.LyricsTranslationState
import dev.personal.amphora.support.rememberHaptics
import pandoracore.Lyrics

/**
 * What the translation disc is doing — the iOS switch over the
 * translation state, without the view.
 */
enum class TranslationDiscMode {
    /** Nothing to ask for: the lyrics are already English. */
    Hidden,

    /** Something to ask for (or to retry after a failure). */
    Request,

    /** A request is in flight — the spinner is the whole message. */
    Loading,

    /** The translation is here — the disc toggles its visibility. */
    Toggle,
}

/**
 * The sub-line discs' rules.
 *
 * Pure, so they are testable without a device.
 */
object SubLineDiscs {

    /** The translation disc's mode for the current translation state. */
    fun translationMode(state: LyricsTranslationState): TranslationDiscMode = when (state) {
        is LyricsTranslationState.None -> TranslationDiscMode.Request
        is LyricsTranslationState.Failed -> TranslationDiscMode.Request
        is LyricsTranslationState.Translating -> TranslationDiscMode.Loading
        is LyricsTranslationState.Translated -> TranslationDiscMode.Toggle
        is LyricsTranslationState.AlreadyEnglish -> TranslationDiscMode.Hidden
    }

    /**
     * Whether any line carries a romanization — the disc earns its
     * place only when there is something to toggle.
     */
    fun romanizationAvailable(lyrics: Lyrics?): Boolean =
        lyrics?.lines?.any { !it.romanization.isNullOrEmpty() } == true

    /**
     * The English text under each line: on screen only when the
     * translation exists and the disc has not hidden it.
     */
    fun isTranslationShown(
        state: LyricsTranslationState,
        isVisible: Boolean,
    ): Boolean = state is LyricsTranslationState.Translated && isVisible
}

/**
 * The sub-line control bar: the status text on the left, the discs on
 * the right.
 */
@Composable
fun SubLineBar(
    store: AmphoraStore,
    lyrics: Lyrics,
    accent: Color,
    isRomanizationVisible: Boolean,
    onToggleRomanization: () -> Unit,
    isTranslationVisible: Boolean,
    onToggleTranslation: () -> Unit,
    onShowOffset: () -> Unit,
) {
    val theme = Theme.tokens()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp)
            .padding(bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SubLineStatus(state = store.lyricsTranslationState)
        Spacer(modifier = Modifier.weight(1f))
        if (SubLineDiscs.romanizationAvailable(lyrics)) {
            SubLineDisc(
                symbol = Icons.Rounded.Public,
                isActive = isRomanizationVisible,
                isLoading = false,
                label = if (isRomanizationVisible) {
                    "Hide romanization"
                } else {
                    "Show romanization"
                },
                accent = accent,
                onClick = onToggleRomanization,
            )
        }
        TranslationDisc(
            store = store,
            isVisible = isTranslationVisible,
            onToggle = onToggleTranslation,
            accent = accent,
        )
        // The timing disc (iOS): accent while an offset is applied, so
        // "why are the lyrics weird?" has a visible answer.
        SubLineDisc(
            symbol = Icons.Rounded.Schedule,
            isActive = store.lyricsOffset != 0.0,
            isLoading = false,
            label = "Adjust lyrics timing",
            accent = accent,
            onClick = onShowOffset,
        )
    }
}

/**
 * The status text on the left of the bar: what the translation request
 * is doing. Silent when there is nothing to say.
 */
@Composable
private fun SubLineStatus(state: LyricsTranslationState) {
    val theme = Theme.tokens()
    when (state) {
        is LyricsTranslationState.Translating -> {
            Text(
                text = "Translating…",
                fontSize = 13.sp,
                color = secondaryColor(theme),
            )
        }
        is LyricsTranslationState.AlreadyEnglish -> {
            Text(
                text = "Already in English",
                fontSize = 13.sp,
                color = secondaryColor(theme),
            )
        }
        is LyricsTranslationState.Failed -> {
            Text(
                text = state.message,
                fontSize = 13.sp,
                color = Color(0xFFFFD60A),
                maxLines = 2,
            )
        }
        // Nothing asked for, or the translation is here (the disc says
        // so) — the text stays quiet.
        is LyricsTranslationState.None, is LyricsTranslationState.Translated -> {}
    }
}

/**
 * The translation disc: it asks for the translation, shows the spinner
 * while the request is in flight, and toggles the translation once it
 * has arrived.
 */
@Composable
private fun TranslationDisc(
    store: AmphoraStore,
    isVisible: Boolean,
    onToggle: () -> Unit,
    accent: Color,
) {
    val haptics = rememberHaptics()
    when (SubLineDiscs.translationMode(store.lyricsTranslationState)) {
        TranslationDiscMode.Hidden -> {}
        TranslationDiscMode.Loading -> {
            SubLineDisc(
                symbol = Icons.Rounded.Translate,
                isActive = false,
                isLoading = true,
                label = "Translating",
                accent = accent,
                onClick = {},
            )
        }
        TranslationDiscMode.Request -> {
            val failed = store.lyricsTranslationState is LyricsTranslationState.Failed
            SubLineDisc(
                symbol = Icons.Rounded.Translate,
                isActive = false,
                isLoading = false,
                label = if (failed) {
                    "Retry the translation"
                } else {
                    "Translate the lyrics into English"
                },
                accent = accent,
                onClick = {
                    haptics.light()
                    store.send(AmphoraStore.Intent.TranslateLyrics)
                },
            )
        }
        TranslationDiscMode.Toggle -> {
            SubLineDisc(
                symbol = Icons.Rounded.Translate,
                isActive = isVisible,
                isLoading = false,
                label = if (isVisible) {
                    "Hide the translation"
                } else {
                    "Show the translation"
                },
                accent = accent,
                onClick = {
                    haptics.light()
                    onToggle()
                },
            )
        }
    }
}

/**
 * One frosted disc: a 34 dp circle on a 44 dp hit target. The resting
 * disc is the player's frosted surface; the active disc is filled with
 * the accent and its glyph takes the accent's readable colour.
 */
@Composable
private fun SubLineDisc(
    symbol: ImageVector,
    isActive: Boolean,
    isLoading: Boolean,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    val theme = Theme.tokens()
    Box(
        modifier = Modifier.size(44.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (isActive) accent else theme.playerSurface)
                .clickable(enabled = !isLoading, onClick = onClick)
                .semantics {
                    contentDescription = label
                    if (isActive) {
                        stateDescription = "Selected"
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = labelColor(theme),
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp),
                )
            } else {
                Icon(
                    imageVector = symbol,
                    contentDescription = null,
                    tint = if (isActive) theme.accentGlyph else labelColor(theme),
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

/**
 * The sub-line motion: a 540 ms rise-and-fade when a translation or a
 * romanization toggles (iOS's curve).
 */
internal val subLineEasing = androidx.compose.animation.core.CubicBezierEasing(
    0.215f,
    0.61f,
    0.355f,
    1f,
)

/** The sub-line transition's duration, in milliseconds. */
internal const val SUB_LINE_ANIMATION_MS: Int = 540

/**
 * The sub-line's entry: a 540 ms rise-and-fade (iOS's curve) — the
 * line settles down into place as it fades in.
 */
@Composable
internal fun subLineEnter(): EnterTransition {
    val offset = with(LocalDensity.current) { SUB_LINE_OFFSET.dp.toPx() }.toInt()
    return fadeIn(tween(SUB_LINE_ANIMATION_MS, easing = subLineEasing)) +
        slideInVertically(
            animationSpec = tween(SUB_LINE_ANIMATION_MS, easing = subLineEasing),
        ) { -offset }
}

/**
 * The sub-line's exit: the same rise-and-fade, running backwards.
 */
@Composable
internal fun subLineExit(): ExitTransition {
    val offset = with(LocalDensity.current) { SUB_LINE_OFFSET.dp.toPx() }.toInt()
    return fadeOut(tween(SUB_LINE_ANIMATION_MS, easing = subLineEasing)) +
        slideOutVertically(
            animationSpec = tween(SUB_LINE_ANIMATION_MS, easing = subLineEasing),
        ) { -offset }
}

/** How far the sub-line rises as it appears, in dp (iOS's 6 points). */
private val SUB_LINE_OFFSET = 6
