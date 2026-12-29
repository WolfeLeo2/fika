package com.wolfeleo2.fika.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Lake blue on cool blue-greys with ink text. Blue means the rider: their active delivery and primary action.
// Amber means money to collect; green means paid; red means something is wrong.

internal val LightColors: ColorScheme = lightColorScheme(
    // Lake blue: the rider, their active delivery and their primary action.
    primary = Color(0xFF1746D1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDAE3FF),
    onPrimaryContainer = Color(0xFF0B2A8A),
    inversePrimary = Color(0xFF9DB4FF),

    secondary = Color(0xFF4E5668),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDAE0EE),
    onSecondaryContainer = Color(0xFF10141F),

    // Money to collect (cash on delivery).
    tertiary = Color(0xFF7D4E00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF6E3C4),
    onTertiaryContainer = Color(0xFF5A3A06),

    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),

    background = Color(0xFFF7F9FD),
    onBackground = Color(0xFF10141F),
    surface = Color(0xFFF7F9FD),
    onSurface = Color(0xFF10141F),
    surfaceVariant = Color(0xFFDFE5F2),
    onSurfaceVariant = Color(0xFF4E5668),
    outline = Color(0xFF717A8E),
    outlineVariant = Color(0xFFC5CCDB),
    inverseSurface = Color(0xFF2A3040),
    inverseOnSurface = Color(0xFFF7F9FD),

    // Containers step darker than the page, as M3 components expect. Fields use Lowest (white) with an outline.
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F3FA),
    surfaceContainer = Color(0xFFE8EDF8),
    surfaceContainerHigh = Color(0xFFDFE5F2),
    surfaceContainerHighest = Color(0xFFD5DCEC),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF9DB4FF),
    onPrimary = Color(0xFF0A1E5C),
    primaryContainer = Color(0xFF1D3796),
    onPrimaryContainer = Color(0xFFDDE5FF),
    inversePrimary = Color(0xFF1746D1),

    secondary = Color(0xFFA9B2C6),
    onSecondary = Color(0xFF10141F),
    secondaryContainer = Color(0xFF2C3446),
    onSecondaryContainer = Color(0xFFECF0FA),

    tertiary = Color(0xFFFFCF8A),
    onTertiary = Color(0xFF3A2500),
    tertiaryContainer = Color(0xFF4A3205),
    onTertiaryContainer = Color(0xFFF6E3C4),

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5C1A16),
    onErrorContainer = Color(0xFFFFDAD6),

    background = Color(0xFF0E1118),
    onBackground = Color(0xFFECF0FA),
    surface = Color(0xFF0E1118),
    onSurface = Color(0xFFECF0FA),
    surfaceVariant = Color(0xFF232A3A),
    onSurfaceVariant = Color(0xFFA9B2C6),
    outline = Color(0xFF838DA3),
    outlineVariant = Color(0xFF2F374A),
    inverseSurface = Color(0xFFECF0FA),
    inverseOnSurface = Color(0xFF10141F),

    surfaceContainerLowest = Color(0xFF090B10),
    surfaceContainerLow = Color(0xFF151A25),
    surfaceContainer = Color(0xFF1C2230),
    surfaceContainerHigh = Color(0xFF232A3A),
    surfaceContainerHighest = Color(0xFF2C3446),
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

/** The solid blue block at the top of a screen, and the road drawn across it. Read via `FikaTheme.hero`. */
@Immutable
class HeroColors(
    val container: Color,
    val content: Color,
    val road: Color,
    val dot: Color,
)

internal val LightHero = HeroColors(
    container = Color(0xFF1746D1),
    content = Color(0xFFFFFFFF),
    road = Color(0xFF3A66E6),
    dot = Color(0xFFFFFFFF),
)

internal val DarkHero = HeroColors(
    container = Color(0xFF1D3796),
    content = Color(0xFFFFFFFF),
    road = Color(0xFF3350B5),
    dot = Color(0xFF9DB4FF),
)

internal val LocalHeroColors = staticCompositionLocalOf { LightHero }
