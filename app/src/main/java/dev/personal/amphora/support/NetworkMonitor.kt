//
//  NetworkMonitor.kt
//  app
//
//  The app's knowledge of the network path. The port of Amphora's
//  `Player/NetworkMonitor.swift` (NWPathMonitor): the app knows it is
//  offline *before* a request fails — a failed request is only a guess
//  about why it failed, a dropped path is a fact — and can recover the
//  moment the path comes back.
//
//  The app module owns this (the Android framework's ConnectivityManager
//  is platform-specific); `:core` stays portable and only classifies
//  transport failures, which is a different question.
//

package dev.personal.amphora.support

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Watches the network path and reports the changes. The app owns one
 * instance; the store subscribes to it.
 *
 * The initial value is the path's state *right now* — the app does not
 * start out assuming it is online and correct itself a moment later.
 */
class NetworkMonitor(context: Context) {

    private val connectivity =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE)
            as? ConnectivityManager

    private val _isConnected = MutableStateFlow(currentlyConnected())

    /** `true` when the path is usable — the network is reachable. */
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    /** `true` when the path is down (no usable network). */
    val isOffline: Boolean get() = !_isConnected.value

    private var isRegistered = false

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            update(true)
        }

        override fun onLost(network: Network) {
            // `onLost` fires for the default network; another one may
            // already have taken over, so the truth is the path's state
            // now, not this callback's argument.
            update(currentlyConnected())
        }
    }

    /** Starts watching. Safe to call twice — the second call is a
     *  no-op. */
    fun start() {
        if (isRegistered) return
        val manager = connectivity ?: return
        isRegistered = true
        try {
            manager.registerDefaultNetworkCallback(callback)
        } catch (error: Exception) {
            // Some devices refuse the default callback (a restricted
            // profile, a vendor bug). The app then simply has no path
            // knowledge and behaves as it did before — the request
            // failures still surface as errors.
            isRegistered = false
            AppLog.error(
                "network path watch failed: ${error.javaClass.simpleName}",
                AppLog.Category.network,
            )
        }
    }

    /** Stops watching. The process keeps it alive for its lifetime, so
     *  this is only for teardown. */
    fun stop() {
        if (!isRegistered) return
        isRegistered = false
        try {
            connectivity?.unregisterNetworkCallback(callback)
        } catch (error: Exception) {
            AppLog.error(
                "network path watch could not be stopped: ${error.javaClass.simpleName}",
                AppLog.Category.network,
            )
        }
    }

    private fun update(connected: Boolean) {
        if (_isConnected.value == connected) return
        _isConnected.value = connected
        AppLog.info(
            if (connected) "network path restored" else "network path lost",
            AppLog.Category.network,
        )
    }

    /** The path's state right now: a usable network is one that can
     *  reach the internet.
     *
     *  Only the INTERNET capability is required, deliberately: iOS's
     *  NWPathMonitor reports `.satisfied` for a captive-portal wifi
     *  too, and the Android equivalent of that is a network with the
     *  INTERNET capability whose *validation* has not completed yet.
     *  Requiring VALIDATED would call a perfectly good network
     *  offline for as long as the check takes — and on some devices
     *  the check never succeeds at all, which would leave the app
     *  permanently in the offline state. */
    private fun currentlyConnected(): Boolean {
        val manager = connectivity ?: return true
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
