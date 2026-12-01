package com.wolfeleo2.fika.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// From the web app (FikaWeb DESIGN.md and layout.css): cool road-dust greys with ink text,
// and one accent, murram-road red, that means "the rider". Amber means money to collect; green means paid.

internal val LightColors: ColorScheme = lightColorScheme(
    // Murram red: the rider, their active delivery and their primary action.
    primary = Color(0xFFB93D14),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF8DCCF),
    onPrimaryContainer = Color(0xFF4A1404),
    inversePrimary = Color(0xFFFF7A4D),

    secondary = Color(0xFF4F5550),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE1D9),
    onSecondaryContainer = Color(0xFF131614),

    // Money to collect (cash on delivery).
    tertiary = Color(0xFF7D4E00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF6E3C4),
    onTertiaryContainer = Color(0xFF5A3A06),

    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),

    background = Color(0xFFFAFBF8),
    onBackground = Color(0xFF131614),
    surface = Color(0xFFFAFBF8),
    onSurface = Color(0xFF131614),
    surfaceVariant = Color(0xFFE1E4DD),
    onSurfaceVariant = Color(0xFF4F5550),
    outline = Color(0xFF737A72),
    outlineVariant = Color(0xFFC6CBC3),
    inverseSurface = Color(0xFF2B302C),
    inverseOnSurface = Color(0xFFFAFBF8),

    // Containers step darker than the page, as M3 components expect. The rows (surfaceContainer) are the
    // web's road-dust grey, 1.12:1 against the page. Fields use Lowest (white) with an outline.
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F5F1),
    surfaceContainer = Color(0xFFECEEE9),
    surfaceContainerHigh = Color(0xFFE1E4DD),
    surfaceContainerHighest = Color(0xFFD8DCD4),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFFF7A4D),
    onPrimary = Color(0xFF1A0A04),
    primaryContainer = Color(0xFF5C2410),
    onPrimaryContainer = Color(0xFFFFDBCD),
    inversePrimary = Color(0xFFB93D14),

    secondary = Color(0xFFA0A79F),
    onSecondary = Color(0xFF131614),
    secondaryContainer = Color(0xFF2B302C),
    onSecondaryContainer = Color(0xFFE9ECE6),

    tertiary = Color(0xFFF0C27A),
    onTertiary = Color(0xFF3A2500),
    tertiaryContainer = Color(0xFF3A2C12),
    onTertiaryContainer = Color(0xFFF6E3C4),

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF3D1D1A),
    onErrorContainer = Color(0xFFFFDAD6),

    background = Color(0xFF101311),
    onBackground = Color(0xFFE9ECE6),
    surface = Color(0xFF101311),
    onSurface = Color(0xFFE9ECE6),
    surfaceVariant = Color(0xFF222823),
    onSurfaceVariant = Color(0xFFA0A79F),
    outline = Color(0xFF8A918A),
    outlineVariant = Color(0xFF2F3530),
    inverseSurface = Color(0xFFE9ECE6),
    inverseOnSurface = Color(0xFF131614),

    surfaceContainerLowest = Color(0xFF0B0D0C),
    surfaceContainerLow = Color(0xFF161A17),
    surfaceContainer = Color(0xFF1E231F),
    surfaceContainerHigh = Color(0xFF222823),
    surfaceContainerHighest = Color(0xFF2B302C),
)

/** Paid green (Delivered, "Paid and delivered"); M3 has no slot for it. Read via `FikaTheme.success`. */
@Immutable
class SuccessColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
)

internal val LightSuccess = SuccessColors(
    success = Color(0xFF1E6B3C),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFDCEFE1),
    onSuccessContainer = Color(0xFF0B2E18),
)

internal val DarkSuccess = SuccessColors(
    success = Color(0xFF7FD39A),
    onSuccess = Color(0xFF00391B),
    successContainer = Color(0xFF183324),
    onSuccessContainer = Color(0xFFC6ECD1),
)

internal val LocalSuccessColors = staticCompositionLocalOf { LightSuccess }
