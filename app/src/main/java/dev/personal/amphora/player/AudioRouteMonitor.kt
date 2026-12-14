//
//  AudioRouteMonitor.kt
//  app
//
//  The port of iOS's `PlayerService.refreshOutputRoute()` — the app
//  knows where the audio is going. iOS reads the live AVAudioSession
//  route and publishes the external output's name; the Android port
//  reads the system's output devices and publishes the same fact, so
//  the mini-player can caption the route ("Car Audio") and the
//  diagnostics report can say where the sound actually went.
//
//  Port delta (documented per AGENTS.md):
//  - Android does not publish the *active* output device: the public
//    API lists the connected outputs, and the system's own picker
//    (Android 13+) owns the choice. The monitor therefore tracks the
//    output devices as they come and go and reports the most recently
//    connected external one — which is the device the system routes to
//    by default (a plugged-in headset, a freshly paired Bluetooth
//    speaker). A device that is merely present but not selected can be
//    reported as the route; that is the honest limit of the platform
//    API, not a port choice.
//  - There is no AirPlay on Android, so iOS's `isAirPlayActive` has no
//    counterpart: every external route is simply "external".
//

package dev.personal.amphora.player

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import dev.personal.amphora.support.AppLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Watches the system's output devices and publishes the route the
 * audio is going to.
 */
class AudioRouteMonitor(context: Context) {

    private val audioManager =
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    /**
     * The external output's name, or `null` while the audio is going to
     * the phone's own speaker (the port of iOS's `outputRouteName`).
     */
    private val _routeName = MutableStateFlow<String?>(null)
    val routeName: StateFlow<String?> = _routeName.asStateFlow()

    private val lock = Any()

    /** The connected outputs, in the order they appeared — the last
     *  external one is the route. */
    private val outputs = LinkedHashMap<Int, AudioDeviceInfo>()

    private var registered = false

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            val added = addedDevices ?: return
            synchronized(lock) {
                added.forEach { device -> outputs[device.id] = device }
            }
            refresh()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            val removed = removedDevices ?: return
            synchronized(lock) {
                removed.forEach { device -> outputs.remove(device.id) }
            }
            refresh()
        }
    }

    /** Starts watching. Safe to call twice — the second call is a
     *  no-op. */
    fun start() {
        if (registered) return
        val manager = audioManager ?: return
        registered = true
        try {
            // The callbacks land on the main looper, so the route is
            // published on the thread the UI reads it from (iOS
            // publishes the route from the main actor too).
            manager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
            // Seed with what is already connected: the app may have
            // started after the headphones were plugged in.
            synchronized(lock) {
                outputs.clear()
                manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                    .forEach { device -> outputs[device.id] = device }
            }
            refresh()
        } catch (error: Exception) {
            registered = false
            AppLog.error(
                "output route watch failed: ${error.javaClass.simpleName}",
                AppLog.Category.playback,
            )
        }
    }

    /** Stops watching. The process keeps it alive for its lifetime, so
     *  this is only for teardown. */
    fun stop() {
        if (!registered) return
        registered = false
        try {
            audioManager?.unregisterAudioDeviceCallback(callback)
        } catch (error: Exception) {
            AppLog.error(
                "output route watch could not be stopped: ${error.javaClass.simpleName}",
                AppLog.Category.playback,
            )
        }
    }

    /** Recomputes the route from the tracked devices. */
    private fun refresh() {
        val route = synchronized(lock) {
            outputs.values
                .lastOrNull { device -> isExternal(device) }
                ?.let { device -> name(device) }
        }
        if (_routeName.value == route) return
        _routeName.value = route
        AppLog.info(
            if (route == null) "output route: device speaker" else "output route: $route (external)",
            AppLog.Category.playback,
        )
    }

    /**
     * `true` for every output that is not the phone's own speaker or
     * earpiece — a headset, a Bluetooth device, HDMI, a dock.
     */
    private fun isExternal(device: AudioDeviceInfo): Boolean = when (device.type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
        -> false
        else -> true
    }

    /** The device's name, with a type-based fallback for the devices
     *  that report no product name. */
    private fun name(device: AudioDeviceInfo): String {
        val product = device.productName?.toString()?.trim().orEmpty()
        if (product.isNotEmpty()) return product
        return when (device.type) {
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            -> "Headphones"
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_DEVICE,
            -> "USB headphones"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth speaker"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth headset"
            AudioDeviceInfo.TYPE_HDMI,
            AudioDeviceInfo.TYPE_HDMI_ARC,
            -> "HDMI output"
            AudioDeviceInfo.TYPE_LINE_ANALOG,
            AudioDeviceInfo.TYPE_LINE_DIGITAL,
            AudioDeviceInfo.TYPE_AUX_LINE,
            -> "Audio output"
            AudioDeviceInfo.TYPE_DOCK -> "Dock"
            else -> "External output"
        }
    }
}
