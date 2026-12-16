//
//  LyricsSkeleton.kt
//  app
//
//  Port of Amphora/UI/LyricsPanel.swift's skeleton — BitChord's honest
//  "something is coming": plausible lyric-width bars with a soft
//  highlight sweeping each bar, instead of a spinner that says nothing
//  about what is arriving and never claims "no lyrics" prematurely.
//
//  The sweep runs on the 1.4 s period, each bar staggered by 0.12 s.
//  With the system animations turned off (Reduce Motion), the bars
//  pulse gently in place instead of sweeping.
//

package dev.personal.amphora.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * The lyrics panel's loading state: the bars.
 */
@Composable
internal fun LyricsSkeleton(modifier: Modifier = Modifier) {
    val reduceMotion = rememberReduceMotion()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp)
            .semantics { contentDescription = "Looking up lyrics" },
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        for ((index, width) in SKELETON_WIDTHS.withIndex()) {
            SkeletonBar(
                width = width,
                index = index,
                reduceMotion = reduceMotion,
            )
        }
    }
}

/**
 * One bar: the resting slab and the highlight that sweeps across it.
 */
@Composable
private fun SkeletonBar(
    width: Int,
    index: Int,
    reduceMotion: Boolean,
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val density = LocalDensity.current
    val barWidthPx = with(density) { width.dp.toPx() }

    if (reduceMotion) {
        // The bars pulse gently in place — no sweeping.
        val pulse by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = SHIMMER_PERIOD_MS,
                    easing = FastOutSlowInEasing,
                ),
                initialStartOffset = StartOffset(index * SHIMMER_STAGGER_MS),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulse",
        )
        Box(
            modifier = Modifier
                .width(width.dp)
                .height(BAR_HEIGHT_DP.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = BAR_ALPHA))
                .graphicsLayer { alpha = pulse },
        )
        return
    }

    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = SHIMMER_PERIOD_MS,
                easing = LinearEasing,
            ),
            initialStartOffset = StartOffset(index * SHIMMER_STAGGER_MS),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweep",
    )
    // The highlight is the bar's own gradient, translated across the
    // bar: it enters from the left and leaves to the right.
    val travel = (progress * 2f - 1f) * barWidthPx
    Box(
        modifier = Modifier
            .width(width.dp)
            .height(BAR_HEIGHT_DP.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = BAR_ALPHA)),
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(travel.roundToInt(), 0) }
                .width(width.dp)
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color.White.copy(alpha = 0f),
                            0.5f to Color.White.copy(alpha = SHIMMER_ALPHA),
                            1f to Color.White.copy(alpha = 0f),
                        ),
                    ),
                ),
        )
    }
}

/** The bars' widths, in dp — the iOS skeleton's widths. */
internal val SKELETON_WIDTHS: List<Int> = listOf(240, 270, 190, 260, 150, 230, 90)

/** The bars' height, in dp. */
internal const val BAR_HEIGHT_DP = 26

/** The bars' resting opacity. */
private const val BAR_ALPHA = 0.10f

/** The highlight's peak opacity. */
private const val SHIMMER_ALPHA = 0.16f

/** The sweep's period, in milliseconds. */
internal const val SHIMMER_PERIOD_MS = 1_400

/** How far each bar trails the one before it, in milliseconds. */
internal const val SHIMMER_STAGGER_MS = 120
