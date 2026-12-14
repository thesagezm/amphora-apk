//
//  MeshBackdrop.kt
//  app
//
//  Port of Amphora/UI/MeshBackdrop.swift — the full player's backdrop:
//  an artwork-driven mesh scene (iOS's `MeshGradient`). The design: a
//  dark room lit by the current cover — the palette's deep stops carry
//  the floor, the accent pools as the light, corners fall off toward
//  black. The points are static; when the track changes the colors
//  glide to the new palette in one animated seam, so a station sweep
//  reads as the room re-lighting, never as a cut.
//
//  Pure presentation: everything derives from the four `PaletteColor`s
//  the core already computes.
//
//  Port delta: Compose has no `MeshGradient`, so the mesh is rendered
//  the way the gradient itself is defined — a 3×3 control grid of
//  palette colors, smoothly interpolated into a small bitmap and drawn
//  scaled with a bilinear filter. The control points, the color
//  derivation and the top scrim are the iOS ones, unchanged; the
//  interpolation is a smoothstep blend instead of SwiftUI's spline
//  (visually the same soft pools).
//

package dev.personal.amphora.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntSize
import pandoracore.ArtworkColors
import kotlin.math.floor

/**
 * The player's mesh backdrop: the room the cover lights.
 */
@Composable
fun MeshBackdrop(colors: ArtworkColors, modifier: Modifier = Modifier) {
    // One bitmap per palette — the mesh is static between tracks.
    val target = remember(colors) { meshBitmap(meshColors(colors)) }
    // The seam: when the palette changes, the old mesh fades out under
    // the new one (iOS's `.animation(value: colors)`).
    var previous by remember { mutableStateOf<ImageBitmap?>(null) }
    var current by remember { mutableStateOf<ImageBitmap?>(null) }
    val fade = remember { Animatable(1f) }
    // The status-bar scrim follows the palette on its own clock.
    val scrim by animateFloatAsState(
        targetValue = topScrimAlpha(colors),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "meshScrim",
    )

    LaunchedEffect(target) {
        previous = current
        current = target
        if (previous == null) {
            fade.snapTo(1f)
        } else {
            fade.snapTo(0f)
            fade.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            )
            previous = null
        }
    }

    Canvas(modifier = modifier) {
        val destination = IntSize(size.width.toInt(), size.height.toInt())
        val from = previous
        val to = current
        if (from != null) {
            drawImage(
                image = from,
                dstSize = destination,
                alpha = 1f,
                filterQuality = FilterQuality.Low,
            )
        }
        if (to != null) {
            drawImage(
                image = to,
                dstSize = destination,
                alpha = fade.value,
                filterQuality = FilterQuality.Low,
            )
        }
        // Status-bar contrast: the player is a dark scene with white
        // status glyphs, so when the palette's top stop is bright the
        // top band gets a soft dark scrim. A dark cover needs nothing.
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black.copy(alpha = scrim),
                0.22f to Color.Transparent,
            ),
        )
    }
}

/**
 * The nine mesh colors, row-major — the iOS derivation: top band =
 * backgroundTop, floor = backgroundBottom, the accent pools mid-left
 * as the room's light, the dominant color fills the right field,
 * corners sink toward black (vignette).
 */
private fun meshColors(colors: ArtworkColors): List<Color> {
    val top = colors.backgroundTop.asColor()
    val bottom = colors.backgroundBottom.asColor()
    val light = colors.accent.asColor()
    val field = colors.dominant.asColor()

    return listOf(
        dim(top, 0.62f), dim(top, 0.80f), dim(top, 0.55f),
        mix(light, top, 0.30f), light, dim(field, 0.66f),
        dim(bottom, 0.52f), dim(bottom, 0.72f), dim(bottom, 0.48f),
    )
}

/** Scale a color toward black by `1 - factor`. */
private fun dim(color: Color, factor: Float): Color = Color(
    red = color.red * factor,
    green = color.green * factor,
    blue = color.blue * factor,
    alpha = color.alpha,
)

/** Blend `a` into `b` by `t`. */
private fun mix(a: Color, b: Color, t: Float): Color = lerp(a, b, t)

/**
 * 0 for a dark top stop, up to 0.38 once it is genuinely bright —
 * under that the scrim would read as a smudge instead of contrast.
 */
private fun topScrimAlpha(colors: ArtworkColors): Float {
    val luminance = colors.backgroundTop.relativeLuminance
    return ((luminance - 0.45) * 1.2).coerceIn(0.0, 0.38).toFloat()
}

/** The mesh's sampling resolution — small; the draw scales it up. */
private const val MESH_RESOLUTION = 144

/**
 * The mesh, sampled into a bitmap: the control grid interpolated
 * smoothly across the field, one pixel per sample.
 */
private fun meshBitmap(grid: List<Color>): ImageBitmap {
    val pixels = IntArray(MESH_RESOLUTION * MESH_RESOLUTION)
    for (y in 0 until MESH_RESOLUTION) {
        val v = (y + 0.5f) / MESH_RESOLUTION
        for (x in 0 until MESH_RESOLUTION) {
            val u = (x + 0.5f) / MESH_RESOLUTION
            pixels[y * MESH_RESOLUTION + x] = sampleMesh(grid, u, v).toArgb()
        }
    }
    val bitmap = Bitmap.createBitmap(
        pixels,
        MESH_RESOLUTION,
        MESH_RESOLUTION,
        Bitmap.Config.ARGB_8888,
    )
    return bitmap.asImageBitmap()
}

/**
 * The color at a point of the field: the two rows around it, blended
 * across the columns, then blended down the rows.
 *
 * The middle row drifts (0.5 / 0.48 / 0.52 — iOS's slightly pulled
 * grid, so the pools read organic rather than like a plaid), so its
 * height depends on the column.
 */
private fun sampleMesh(grid: List<Color>, u: Float, v: Float): Color {
    // Three columns at 0, 0.5 and 1.
    val column = (u * 2f).coerceIn(0f, 1.9999f)
    val columnIndex = floor(column).toInt()
    val columnFraction = smoothStep(column - columnIndex)

    // Three rows at 0, the drifting middle row and 1.
    val middle = middleRowY(u)
    val row = if (v < middle) {
        v / middle
    } else {
        1f + (v - middle) / (1f - middle)
    }.coerceIn(0f, 1.9999f)
    val rowIndex = floor(row).toInt()
    val rowFraction = smoothStep(row - rowIndex)

    val upper = lerp(
        grid[rowIndex * 3 + columnIndex],
        grid[rowIndex * 3 + columnIndex + 1],
        columnFraction,
    )
    val lower = lerp(
        grid[(rowIndex + 1) * 3 + columnIndex],
        grid[(rowIndex + 1) * 3 + columnIndex + 1],
        columnFraction,
    )
    return lerp(upper, lower, rowFraction)
}

/** The drifting middle row's height at a column: 0.5, 0.48, 0.52. */
private fun middleRowY(u: Float): Float {
    val t = u / 0.5f
    return if (t <= 1f) {
        0.5f + (0.48f - 0.5f) * t
    } else {
        0.48f + (0.52f - 0.48f) * (t - 1f)
    }
}

/** The smoothstep blend — C1 continuous, so the pools have no creases. */
private fun smoothStep(t: Float): Float = t * t * (3f - 2f * t)
