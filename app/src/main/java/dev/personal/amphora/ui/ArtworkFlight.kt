//
//  ArtworkFlight.kt
//  app
//
//  Port of Amphora/UI/ArtworkFlight.swift + the flight half of
//  Amphora/UI/NowPlayingView.swift — the cover that flies from the
//  mini player into the full player, and back to the pill when the
//  player closes.
//
//  The flight needs the two covers in one coordinate space: the
//  mini player's cover and the full player's cover are in different
//  windows on Android (the sheet is a dialog), so both are measured
//  in *screen* coordinates — the one space they can be compared in.
//
//  The math is pure (no Compose, no Android), so it is unit-tested;
//  the rest is the plumbing that feeds it measured frames.
//

package dev.personal.amphora.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen

/**
 * A rectangle in screen coordinates (pixels).
 *
 * The one space the mini player's cover and the full player's cover can
 * be compared in — the sheet lives in its own window on Android, so
 * window-relative coordinates would mean different things on each
 * side.
 */
data class ScreenRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val midX: Float get() = (left + right) / 2f
    val midY: Float get() = (top + bottom) / 2f

    /** A frame too small to fly from is no frame at all. */
    val isUsable: Boolean get() = width > 1f && height > 1f
}

/** The layout's own rectangle, in screen coordinates. */
fun LayoutCoordinates.screenRect(): ScreenRect {
    val origin = positionOnScreen()
    return ScreenRect(
        left = origin.x,
        top = origin.y,
        right = origin.x + size.width,
        bottom = origin.y + size.height,
    )
}

/** Where the cover sits and how big it is, relative to its own place. */
data class CoverFlightTransform(
    val scale: Float = 1f,
    val dx: Float = 0f,
    val dy: Float = 0f,
)

/**
 * The flight's math — the iOS derivation, unchanged:
 *
 *  - the cover's width travels from the pill's width to the player's
 *    width, and the scale is that width over the player's width;
 *  - its center travels from the pill's center to the player's
 *    center, and the offset is that difference.
 *
 * Pure, so it can be tested without a device.
 */
object CoverFlight {

    /** The cover's place and size at `progress` (0 = at the pill, 1 = in place). */
    fun transform(
        progress: Float,
        origin: ScreenRect?,
        destination: ScreenRect?,
    ): CoverFlightTransform {
        if (origin == null || destination == null) return CoverFlightTransform()
        if (!origin.isUsable || !destination.isUsable) return CoverFlightTransform()
        val p = progress.coerceIn(0f, 1f)
        val width = origin.width + (destination.width - origin.width) * p
        val scale = width / destination.width
        val targetX = origin.midX + (destination.midX - origin.midX) * p
        val targetY = origin.midY + (destination.midY - origin.midY) * p
        return CoverFlightTransform(
            scale = scale,
            dx = targetX - destination.midX,
            dy = targetY - destination.midY,
        )
    }

    /**
     * The corner radius while it flies. The radius is drawn in the
     * cover's own space and scaled with it, so it is divided by the
     * flight's scale — the rendered radius is then the one the pill and
     * the player use, at every point of the flight.
     */
    fun cornerRadius(
        progress: Float,
        scale: Float,
        pillRadius: Float,
        fullRadius: Float,
    ): Float {
        val p = progress.coerceIn(0f, 1f)
        val radius = pillRadius + (fullRadius - pillRadius) * p
        if (scale <= 0.02f) return fullRadius
        return radius / scale
    }

    /** The cover fades in as it leaves the pill — it emerges from the
     *  mini player, it does not appear out of nowhere. */
    fun opacity(progress: Float): Float = (progress * 4f).coerceIn(0f, 1f)
}

/**
 * The artwork flight's shared state — the pill's cover and the
 * player's cover, in screen coordinates, and the frozen origin of a
 * flight.
 *
 * The frames are read on demand, at the moments the flight needs
 * them; the origin is frozen when the player opens, so the flight
 * always starts from where the cover actually was.
 */
class ArtworkFlightCoordinator {

    /** The pill's cover, in screen coordinates. */
    var miniCover: ScreenRect? by mutableStateOf(null)
        private set

    /** The player's cover, in screen coordinates. */
    var playerCover: ScreenRect? by mutableStateOf(null)
        private set

    /** The frozen origin: the pill's cover at the moment the player opened. */
    var origin: ScreenRect? by mutableStateOf(null)
        private set

    /** Whether the flight runs at all — the Settings switch (default on). */
    var enabled: Boolean by mutableStateOf(true)

    /** The pill's cover, as it is right now. */
    fun reportMiniCover(rect: ScreenRect?) {
        miniCover = rect
    }

    /** The player's cover, as it is right now. */
    fun reportPlayerCover(rect: ScreenRect?) {
        playerCover = rect
    }

    /**
     * Freezes the pill's cover as the flight's origin and returns it —
     * the pill may have moved since the player opened (a rotation, a
     * resized sheet), so the way back measures it again.
     */
    fun captureOrigin(): ScreenRect? {
        origin = miniCover
        return origin
    }
}

/** Where the cover is in its flight. */
enum class CoverFlightState {
    /** Waiting to be measured. */
    Pending,

    /** On its way in from the mini player. */
    Flying,

    /** In place. */
    Settled,

    /** On its way back to the mini player. */
    Returning,
}

/**
 * The flight itself — the cover's progress, its state, and the
 * transform the player draws it with.
 *
 * The progress is an [Animatable], so every frame of the flight
 * redraws the cover and nothing else.
 */
class CoverFlightController(val coordinator: ArtworkFlightCoordinator) {

    private val animatable = Animatable(1f)

    /** Where the cover is in its flight. */
    var state: CoverFlightState by mutableStateOf(CoverFlightState.Pending)
        private set

    /** The flight's progress: 0 = at the mini player, 1 = in place. */
    val progress: Float get() = animatable.value

    /** The origin the flight started from (frozen at the launch). */
    var originFrame: ScreenRect? by mutableStateOf(null)
        private set

    /** The destination the cover flies to (frozen at the launch). */
    var destinationFrame: ScreenRect? by mutableStateOf(null)
        private set

    /** The cover's place and size, right now. */
    val transform: CoverFlightTransform
        get() = CoverFlight.transform(progress, originFrame, destinationFrame)

    /** The corner radius the cover wears at the current progress. */
    fun cornerRadius(pillRadius: Float, fullRadius: Float): Float =
        CoverFlight.cornerRadius(
            progress = progress,
            scale = transform.scale,
            pillRadius = pillRadius,
            fullRadius = fullRadius,
        )

    /** The cover's opacity: it fades in as it leaves the pill. */
    val opacity: Float
        get() = when (state) {
            CoverFlightState.Pending -> 0f
            CoverFlightState.Flying -> CoverFlight.opacity(progress)
            CoverFlightState.Settled, CoverFlightState.Returning -> 1f
        }

    /**
     * Flies the cover in from the mini player. The origin and the
     * destination are frozen here — the cover flies from where the
     * pill's cover was to where the player's cover is *now*.
     */
    suspend fun flyIn(): Boolean {
        if (state != CoverFlightState.Pending) return false
        val origin = coordinator.origin
        val destination = coordinator.playerCover
        if (origin == null || destination == null) return false
        if (!origin.isUsable || !destination.isUsable) return false
        originFrame = origin
        destinationFrame = destination
        state = CoverFlightState.Flying
        animatable.snapTo(0f)
        // The flight in: a firm travel with a hair of overshoot — the
        // cover arrives in the player like it was thrown there (iOS's
        // spring: response 0.52, damping 0.86).
        animatable.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.86f,
                stiffness = 150f,
            ),
        )
        state = CoverFlightState.Settled
        return true
    }

    /**
     * Flies the cover back to the mini player. The pill may have moved
     * since the flight in, so the origin is measured again — the cover
     * lands exactly where the pill's cover is.
     *
     * Returns `false` when there is nothing to fly (the cover is not
     * the one on screen, or there is no pill to fly it to).
     */
    suspend fun flyBack(): Boolean {
        if (state != CoverFlightState.Settled) return false
        val origin = coordinator.captureOrigin()
        if (origin == null || !origin.isUsable) return false
        originFrame = origin
        destinationFrame = coordinator.playerCover
        state = CoverFlightState.Returning
        // The way back: quicker and softer — the cover drops into the
        // pill (iOS's 450 ms curve).
        animatable.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = 450,
                easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f),
            ),
        )
        return true
    }

    /**
     * No flight: the plain cover, in place, as it has always been.
     * The change lands without an animation — the cover was hidden
     * while the flight waited for its place, and it must appear the
     * way it always has.
     */
    suspend fun settleWithoutFlight() {
        if (state != CoverFlightState.Pending) return
        animatable.snapTo(1f)
        state = CoverFlightState.Settled
    }
}
