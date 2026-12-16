//
//  ReduceMotion.kt
//  app
//
//  Android's "Remove animations" — the port of iOS's Reduce Motion.
//
//  The motion is exactly what the user asked not to have, so every
//  animated surface in the app asks this one question: is the motion
//  allowed? With the animations turned off, the surfaces settle into
//  place (or pulse in place) instead of sweeping.
//

package dev.personal.amphora.ui

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Whether the system animations are turned off.
 */
@Composable
internal fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
}
