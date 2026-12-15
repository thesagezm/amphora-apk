//
//  SweptLyricLine.kt
//  app
//
//  Port of Amphora/UI/SweptLyricLine.swift — BitChord's swept lyric
//  line, Compose-adapted and wrap-safe. The line is a flow of words;
//  each word carries the three-copy treatment:
//
//    1. a dim copy — the unsung remainder,
//    2. a blurred glow copy, alive only while the wavefront crosses
//       the word,
//    3. a bright copy revealed as the wavefront crosses.
//
//  Where the wavefront is inside each word is the core's math, not
//  ours: `LyricSweep.wordStates` follows word-exact timings when the
//  provider carries them (rich sync) and otherwise interpolates across
//  the line weighted by word length.
//
//  While the wavefront is inside a word, all three copies render
//  per-letter: each letter's progress comes from
//  `LyricSweep.letterProgress`, the bright letter swells
//  `1 + 0.07·sin(π·p)` (a transform-only scale — it rises and settles
//  without any layout ripple), the glow letter's opacity follows the
//  same curve so the glow rides the wavefront like a comet, and the
//  per-letter fade *is* the feather. The letter stacks are built
//  identically (spacing 0) so the copies stay aligned; at sung 0 or 1
//  the word falls back to the static three-copy `Text` rendering, so
//  per-frame cost stays bounded to the crossing word's letters.
//
//  Each word's highlight lives in its own bounds, so wrapping never
//  shifts it — the row-aware clipping BitChord needed falls out of
//  the per-word structure here. The sung word lifts 2 dp as it is
//  sung.
//
//  Port deltas (documented per AGENTS.md):
//  - SwiftUI's `WordFlow` layout becomes Compose's `FlowRow` (words
//    wrap, each word keeps its own bounds, 6 dp between words and
//    between rows — the iOS spacing).
//  - SwiftUI's `.blur(radius: 5)` becomes `Modifier.blur`, which
//    needs Android 12 (API 31) for the real blur; below that the
//    glow copy is drawn without the blur (the sweep itself is
//    unchanged).
//  - The clock is the app's interpolated `LyricClock` (the iOS
//    `TimelineView` clock), read from the state the panel already
//    keeps.
//

package dev.personal.amphora.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import pandoracore.LyricSweep
import pandoracore.LyricWord

/**
 * The swept line's own math — the word's rise, the bright letter's
 * swell and the glow letter's opacity.
 *
 * Pure, so it is testable without a device.
 */
object SweptWord {

    /** The glow copy's base opacity. */
    const val GLOW_OPACITY: Double = 0.62

    /** How far the bright letter swells past its natural size. */
    const val SWELL: Double = 0.07

    /** How far the sung word lifts, in dp. */
    const val RISE: Double = 2.0

    /**
     * The word's lift: it rises as the wavefront enters it and stays
     * lifted for the rest of the line (iOS's rule).
     */
    fun rise(sung: Double): Float =
        (-RISE * min(sung * 3.0, 1.0)).toFloat()

    /** The bright letter's scale at `progress` (0…1) — a transform, so
     *  the layout never moves. */
    fun swell(progress: Double): Float =
        (1.0 + SWELL * sin(PI * progress.coerceIn(0.0, 1.0))).toFloat()

    /** The glow letter's opacity at `progress` — the glow rides the
     *  wavefront like a comet and settles as it passes. */
    fun glowOpacity(progress: Double): Float =
        (GLOW_OPACITY * sin(PI * progress.coerceIn(0.0, 1.0))).toFloat()
}

/**
 * The lyric line the wavefront sweeps across.
 *
 * [clock] is the interpolated lyrics clock (the app's `LyricClock`).
 * It is read here, not in the panel: only the active line recomposes
 * as the clock moves.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SweptLyricLine(
    clock: State<Double>,
    text: String,
    words: List<LyricWord>?,
    start: Double,
    end: Double,
    style: TextStyle,
    color: Color,
) {
    val now = clock.value
    val states = LyricSweep.wordStates(
        words = words,
        text = text,
        now = now,
        window = start..end,
    )
    FlowRow(
        modifier = Modifier.semantics {
            // The word flow carries the line three times over (dim,
            // glow, bright) — the screen reader reads the line once.
            contentDescription = text
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (state in states) {
            SweptWordView(state = state, style = style, color = color)
        }
    }
}

/**
 * One word, three copies.
 *
 * The static word (the wavefront is outside it) is a plain text; the
 * crossing word is drawn per-letter, so the wavefront can be inside
 * it.
 */
@Composable
private fun SweptWordView(
    state: LyricSweep.WordState,
    style: TextStyle,
    color: Color,
) {
    val sung = state.sungFraction
    val rise by animateDpAsState(
        targetValue = SweptWord.rise(sung).dp,
        animationSpec = spring(
            dampingRatio = 0.75f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "word-rise",
    )
    Box(modifier = Modifier.offset(y = rise)) {
        if (sung > 0.0 && sung < 1.0) {
            // The wavefront is inside the word: all three copies
            // per-letter, identically laid out so they align.
            val letters = graphemes(state.text)
            LetterStack(letters, style) { letter, _ ->
                Text(
                    text = letter,
                    style = style,
                    color = color.copy(alpha = 0.45f),
                )
            }
            LetterStack(
                letters = letters,
                style = style,
                // The glow: one blurred bright copy whose letters ride
                // the wavefront — the opacity follows the swell curve,
                // so the crossing letter glows hardest and the comet
                // settles as it passes. One blur on the whole copy,
                // not per letter.
                modifier = Modifier.blur(
                    radius = 5.dp,
                    edgeTreatment = BlurredEdgeTreatment.Unbounded,
                ),
            ) { _, index ->
                val progress = LyricSweep.letterProgress(
                    wordSung = sung,
                    letterIndex = index,
                    letterCount = letters.size,
                )
                Text(
                    text = letters[index],
                    style = style,
                    color = color,
                    modifier = Modifier.graphicsLayer {
                        alpha = SweptWord.glowOpacity(progress)
                    },
                )
            }
            LetterStack(letters, style) { _, index ->
                val progress = LyricSweep.letterProgress(
                    wordSung = sung,
                    letterIndex = index,
                    letterCount = letters.size,
                )
                Text(
                    text = letters[index],
                    style = style,
                    color = color,
                    modifier = Modifier.graphicsLayer {
                        alpha = progress.toFloat()
                        val swell = SweptWord.swell(progress)
                        scaleX = swell
                        scaleY = swell
                    },
                )
            }
        } else {
            // A static word — the three-copy text rendering.
            Text(
                text = state.text,
                style = style,
                color = color.copy(alpha = 0.45f),
            )
            if (sung >= 1.0) {
                Text(
                    text = state.text,
                    style = style,
                    color = color,
                )
            }
        }
    }
}

/**
 * The identical letter layout all three copies share: spacing 0,
 * every letter fixed to its width — identical structure, so the
 * stacked copies stay aligned.
 */
@Composable
private fun LetterStack(
    letters: List<String>,
    style: TextStyle,
    modifier: Modifier = Modifier,
    content: @Composable (String, Int) -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = androidx.compose.ui.Alignment.Top,
    ) {
        for ((index, letter) in letters.withIndex()) {
            content(letter, index)
        }
    }
}

/**
 * The word's letters as grapheme clusters — combining marks and emoji
 * sequences stay one letter (SwiftUI's `Character`).
 *
 * The rules are the Unicode ones the eye reads: a combining mark
 * belongs to the letter it follows, a zero-width joiner binds the
 * characters around it, and a pair of regional indicators is one flag.
 */
internal fun graphemes(text: String): List<String> {
    if (text.isEmpty()) return emptyList()
    val letters = mutableListOf<String>()
    val current = StringBuilder()
    var previous = 0
    var index = 0
    while (index < text.length) {
        val codePoint = text.codePointAt(index)
        val chunk = String(Character.toChars(codePoint))
        val isJoiner = codePoint == ZERO_WIDTH_JOINER
        val isCombining = when (Character.getType(codePoint).toInt()) {
            Character.NON_SPACING_MARK.toInt(),
            Character.COMBINING_SPACING_MARK.toInt(),
            Character.ENCLOSING_MARK.toInt(),
            -> true
            else -> false
        }
        val joinsPrevious = current.isNotEmpty() && !isJoiner && !isCombining &&
            (
                previous == ZERO_WIDTH_JOINER ||
                    (isRegionalIndicator(codePoint) && isRegionalIndicator(previous))
                )
        // A joiner or a combining mark always belongs to the letter it
        // follows; a character after a joiner does too.
        val attaches = isJoiner || isCombining || joinsPrevious
        if (current.isNotEmpty() && !attaches) {
            letters.add(current.toString())
            current.clear()
        }
        current.append(chunk)
        previous = codePoint
        index += chunk.length
    }
    if (current.isNotEmpty()) letters.add(current.toString())
    return letters
}

/** The zero-width joiner: it binds the characters around it. */
private const val ZERO_WIDTH_JOINER = 0x200D

/** The regional indicators: a pair of them is one flag. */
private fun isRegionalIndicator(codePoint: Int): Boolean =
    codePoint in 0x1F1E6..0x1F1FF
