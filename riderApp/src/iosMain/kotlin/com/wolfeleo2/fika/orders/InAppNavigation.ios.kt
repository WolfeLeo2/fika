package com.wolfeleo2.fika.orders

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.wolfeleo2.fika.tracking.NavigationProgress

/** iOS is not shipped; there is no in-app navigation there. */
@Composable
actual fun InAppNavigationView(
    destLat: Double,
    destLng: Double,
    title: String,
    darkTheme: Boolean,
    overviewRequest: Int,
    progress: NavigationProgress,
    onArrived: () -> Unit,
    onUnavailable: (NavUnavailableReason) -> Unit,
    modifier: Modifier,
) {
    LaunchedEffect(Unit) { onUnavailable(NavUnavailableReason.Unsupported) }
}

actual fun endNavigationSession() = Unit
