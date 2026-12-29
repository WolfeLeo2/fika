package com.wolfeleo2.fika.orders

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.UriHandler
import com.wolfeleo2.fika.tracking.NavigationProgress

/** Opens Google Maps directions, in the browser when the app isn't installed (openUri throws if nothing handles a link). */
internal fun UriHandler.openDirections(lat: Double?, lng: Double?) {
    runCatching { openUri("google.navigation:q=$lat,$lng") }
        .recoverCatching { openUri("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng") }
}

/** Why in-app navigation could not run; [detail] is for logs, the screen words each case itself. */
sealed class NavUnavailableReason(val detail: String) {
    data object NoKey : NavUnavailableReason("no Maps API key in the manifest")
    data object NoPlayServices : NavUnavailableReason("Google Play Services missing or out of date")
    data object NoPermission : NavUnavailableReason("location permission not granted")
    data object TermsDeclined : NavUnavailableReason("Navigation SDK terms not accepted")
    data object NoGpsFix : NavUnavailableReason("no location fix to start the route from")
    data object Offline : NavUnavailableReason("no network connection")
    data object NoRoute : NavUnavailableReason("no route found to the destination")
    data object Unsupported : NavUnavailableReason("not available on this platform")
    class Failed(detail: String) : NavUnavailableReason(detail)
}

/**
 * Turn-by-turn navigation to a point, drawn full size and in the app's light or dark look ([darkTheme]). Each time
 * [overviewRequest] increases the map zooms out to the whole route until the rider recentres, without Google's own header and ETA card (the caller draws
 * those from the guidance the app receives). Updates [progress] as the trip progresses, calls [onArrived] at the
 * destination, and
 * [onUnavailable] once, instead of drawing anything, when it can't run (no API key, terms declined,
 * no location permission, no route, or a platform without it). The caller shows the reason with a retry and a way
 * to open Google Maps; it does not leave the screen by itself.
 */
/**
 * Ends any running navigation session and drops cached map views. The session is kept alive while the rider moves
 * between the order and the navigation screen, so call this when the delivery is over or the rider signs out.
 */
expect fun endNavigationSession()

@Composable
expect fun InAppNavigationView(
    destLat: Double,
    destLng: Double,
    title: String,
    darkTheme: Boolean,
    overviewRequest: Int,
    progress: NavigationProgress,
    onArrived: () -> Unit,
    onUnavailable: (NavUnavailableReason) -> Unit,
    modifier: Modifier,
)
