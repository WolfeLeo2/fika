package com.wolfeleo2.fika.orders

import com.google.android.libraries.navigation.Navigator
import com.wolfeleo2.fika.tracking.NavigationProgress
import com.wolfeleo2.fika.tracking.RemainingTrip
import kotlin.math.roundToLong

/**
 * Keeps one navigator, and the destination it is routing to, alive while the rider leaves and re-enters the
 * navigation screen. Asking the SDK for a route is what Google bills (once per destination), so coming back to the
 * same place must reuse the running route instead of requesting it again. Rerouting and restarting guidance are free.
 *
 * Also owns the [Navigator.RemainingTimeOrDistanceChangedListener] so [NavigationProgress.remaining] keeps updating
 * for position pings even when the navigation screen is closed. Ends when the delivery does (delivered, returned,
 * cancelled, tracking stopped) or the rider signs out.
 */
object NavigationSession {
    internal var navigator: Navigator? = null
    internal var destinationKey: String? = null
    private var progress: NavigationProgress? = null
    private var remainingListener: Navigator.RemainingTimeOrDistanceChangedListener? = null

    /** Same place to about a metre, so re-opening an order, or a second order to the same customer, matches. */
    internal fun keyFor(lat: Double, lng: Double) = "${(lat * 1e5).roundToLong()},${(lng * 1e5).roundToLong()}"

    /** Attaches the ETA/distance listener once per [Navigator] so updates survive leaving the navigation screen. */
    internal fun attachRemaining(
        nav: Navigator,
        target: NavigationProgress,
        reportEverySeconds: Int,
        reportEveryMeters: Int,
    ) {
        if (navigator === nav && progress === target && remainingListener != null) return
        detachRemaining(nav)
        progress = target
        val listener = Navigator.RemainingTimeOrDistanceChangedListener { syncRemaining(nav) }
        remainingListener = listener
        nav.addRemainingTimeOrDistanceChangedListener(reportEverySeconds, reportEveryMeters, listener)
    }

    internal fun syncRemaining(nav: Navigator) {
        val target = progress ?: return
        target.remaining.value = nav.currentTimeAndDistance?.let { RemainingTrip(it.seconds, it.meters) }
    }

    internal fun clearRemaining() {
        progress?.remaining?.value = null
    }

    private fun detachRemaining(nav: Navigator?) {
        remainingListener?.let { listener ->
            runCatching { nav?.removeRemainingTimeOrDistanceChangedListener(listener) }
        }
        remainingListener = null
    }

    /** Stops guidance and frees the navigator and the cached preview map. Call on the main thread. */
    fun end() {
        val nav = navigator
        detachRemaining(nav)
        nav?.let { runCatching { it.stopGuidance(); it.clearDestinations(); it.cleanup() } }
        navigator = null
        destinationKey = null
        progress?.remaining?.value = null
        progress?.guidance?.value = null
        progress = null
        MapCache.clear()
    }
}
