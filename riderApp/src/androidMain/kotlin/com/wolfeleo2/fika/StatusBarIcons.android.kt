package com.wolfeleo2.fika

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat
import com.wolfeleo2.fika.theme.rememberDarkTheme

/** Screens asking for light icons right now. During a transition the new screen arrives before the old one leaves. */
private var requests = 0

@Composable
actual fun LightStatusBarIcons() {
    val activity = LocalActivity.current ?: return
    val dark = rememberDarkTheme()
    // Keyed on the theme because MainActivity sets the icons again whenever it changes.
    DisposableEffect(activity, dark) {
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        requests++
        controller.isAppearanceLightStatusBars = false
        onDispose {
            if (--requests == 0) controller.isAppearanceLightStatusBars = !dark
        }
    }
}
