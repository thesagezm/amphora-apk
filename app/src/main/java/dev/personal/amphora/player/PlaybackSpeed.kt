//
//  PlaybackSpeed.kt
//  app
//
//  The playback-speed rules (iOS's `PlayerService.setPlaybackRate` and
//  `applyPlaybackRate`), kept apart from the engine so they can be
//  reasoned about — and tested — without a player:
//
//  - the rate is clamped to 0.5...2, the range the time-pitch
//    algorithm renders well;
//  - a live stream is pinned to 1×: its edge cannot be outpaced, so a
//    sped-up radio stream would only fall behind;
//  - the stored rate belongs to the song, not to the moment: the next
//    track picks it up again.
//

package dev.personal.amphora.player

/** The playback-speed rules. */
object PlaybackSpeed {

    /** The slowest rate the engine renders well. */
    const val MIN = 0.5f

    /** The fastest rate the engine renders well. */
    const val MAX = 2f

    /** Normal speed — the rate a fresh install plays at. */
    const val NORMAL = 1f

    /** The rates the player offers, in order (iOS's picker steps). */
    val rates: List<Float> = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

    /** The rate as the engine hears it: clamped into the range. */
    fun clamp(value: Float): Float = value.coerceIn(MIN, MAX)

    /**
     * The rate that is actually applied: a live stream is pinned to
     * normal speed, everything else plays at the stored rate.
     */
    fun effective(stored: Float, isRadio: Boolean): Float =
        if (isRadio) NORMAL else clamp(stored)

    /** The rate as the user reads it: "1×", "1.25×". */
    fun label(rate: Float): String =
        if (rate % 1f == 0f) "${rate.toInt()}×" else "${rate}×"
}
