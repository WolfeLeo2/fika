package com.wolfeleo2.fika.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The Fika mark, ported from FikaWeb `src/lib/assets/favicon.svg` (32x32 viewBox): an "f" whose stroke is a
 * road, and the rider dot arriving. Colors follow the theme so the tile never disappears into a dark ground.
 */
@Composable
fun FikaMark(modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val tile = MaterialTheme.colorScheme.onSurface
    val glyph = MaterialTheme.colorScheme.surface
    val dot = MaterialTheme.colorScheme.inversePrimary
    val stem = remember { PathParser().parsePathString("M8 24V14a6 6 0 0 1 6-6h4").toPath() }
    Canvas(modifier.size(size)) {
        scale(this.size.minDimension / 32f, pivot = Offset.Zero) {
            val stroke = Stroke(width = 3.5f, cap = StrokeCap.Round)
            drawRoundRect(tile, size = Size(32f, 32f), cornerRadius = CornerRadius(8f))
            drawPath(stem, glyph, style = stroke)
            drawLine(glyph, Offset(8f, 16f), Offset(15f, 16f), strokeWidth = 3.5f, cap = StrokeCap.Round)
            drawCircle(dot, radius = 4f, center = Offset(23f, 22f))
        }
    }
}
