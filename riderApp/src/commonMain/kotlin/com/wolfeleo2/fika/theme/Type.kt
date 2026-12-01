package com.wolfeleo2.fika.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import fika.riderapp.generated.resources.Res
import fika.riderapp.generated.resources.allo
import org.jetbrains.compose.resources.Font

/** Allo at balanced roundness (ROND 50), for body, titles, and labels. */
@Composable
private fun bodyFamily(): FontFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { w ->
        Font(
            Res.font.allo,
            weight = w,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(w.weight),
                FontVariation.Setting("ROND", 50f),
            ),
        )
    },
)

/** Heavy, fully rounded (ROND 100): display text and key numbers (ETA, KES). */
@Composable
private fun displayFamily(): FontFamily = FontFamily(
    listOf(FontWeight.Bold, FontWeight.ExtraBold, FontWeight.Black).map { w ->
        Font(
            Res.font.allo,
            weight = w,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(w.weight),
                FontVariation.opticalSizing(36.sp),
                FontVariation.Setting("ROND", 100f),
            ),
        )
    },
)

@Composable
fun fikaTypography(): Typography {
    val body = bodyFamily()
    val display = displayFamily()
    val base = Typography()

    // Display & Headlines: tabular figures + slashed zero + open digits for KES & ETAs
    fun TextStyle.display() = copy(
        fontFamily = display,
        fontWeight = FontWeight.ExtraBold,
        fontFeatureSettings = "tnum, zero, ss03",
    )

    // Body, Titles & Labels: single-story 'a' + disambiguation + slashed zero + tabular digits + arrows
    fun TextStyle.body(weight: FontWeight? = null) = copy(
        fontFamily = body,
        fontWeight = weight ?: fontWeight,
        fontFeatureSettings = "ss01, ss02, zero, tnum, clig",
    )

    return Typography(
        displayLarge = base.displayLarge.display(),
        displayMedium = base.displayMedium.display(),
        displaySmall = base.displaySmall.display(),
        headlineLarge = base.headlineLarge.display(),
        headlineMedium = base.headlineMedium.display(),
        headlineSmall = base.headlineSmall.display(),
        titleLarge = base.titleLarge.body(FontWeight.Bold),
        titleMedium = base.titleMedium.body(FontWeight.Bold),
        titleSmall = base.titleSmall.body(FontWeight.Bold),
        bodyLarge = base.bodyLarge.body(),
        bodyMedium = base.bodyMedium.body(),
        bodySmall = base.bodySmall.body(),
        labelLarge = base.labelLarge.body(FontWeight.Bold),
        labelMedium = base.labelMedium.body(FontWeight.SemiBold),
        labelSmall = base.labelSmall.body(FontWeight.SemiBold),
    )
}
