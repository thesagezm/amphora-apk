//
//  LyricClock.kt
//  app
//
//  Port of Amphora/Player/LyricClock.swift — the interpolated playhead
//  the lyrics ride. The player's position reading advances in 0.5 s
//  steps (the periodic observer); this clock spreads each step across
//  the frames between readings, so the lyrics' highlight and the lyric
//  strip move continuously instead of jumping half a second at a time.
//
//  Interpolation is only sound while playing — paused, the last reading
//  is frozen — and every position write stamps the sample time, so
//  seeks and resets never leave the clock extrapolating from a stale
//  reading.
//
//  Port delta: the drift is measured on a monotonic clock (the frame
//  time and the sample stamp share one source), where iOS compares two
//  wall-clock dates. The clamp keeps a jump from running the lyrics
//  away from the audio either way.
//

package dev.personal.amphora.player

/**
 * The interpolated lyrics clock.
 *
 * Pure: no Android imports, no clock of its own — the caller passes
 * "now" and the sample stamp, so the rule is testable without a
 * player.
 */
object LyricClock {

    /**
     * The display position at [now]: the last reading plus the time
     * since it was taken, frozen while paused, then nudged by the
     * user's lyrics offset — positive delays the lyrics, for a provider
     * whose sync runs slightly ahead of the audio. (Only the lyrics
     * ride this clock; the offset never touches real playback.)
     *
     * @param now the current time, in milliseconds
     * @param elapsed the last position reading, in seconds
     * @param sampledAt when that reading was taken, in milliseconds
     *   (`0` means "never sampled" — the reading is then taken as-is)
     * @param isPlaying whether the audio is running
     * @param offset the user's lyrics offset, in seconds
     */
    fun elapsed(
        now: Long,
        elapsed: Double,
        sampledAt: Long,
        isPlaying: Boolean,
        offset: Double = 0.0,
    ): Double {
        val reading = if (isPlaying && sampledAt > 0L) {
            val drift = (now - sampledAt).toDouble() / 1000.0
            // A reading much older than the observer interval means the
            // app was suspended or playback stalled — hold the position
            // rather than racing ahead of the audio.
            elapsed + drift.coerceIn(0.0, 1.0)
        } else {
            elapsed
        }
        return reading + offset
    }
}
