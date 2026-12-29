package com.wolfeleo2.fika.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.wolfeleo2.solaricons.core.SolarIcon

/** The road drawn behind a [HeroBlock], from the stroke of the Fika mark. For the rider on the road, see [RiderRoad]. */
enum class Road {
    /** The mark itself, large. Sign-in. */
    Mark,

    /** A road leaving the block, with no rider. */
    Bend,
}

/** The blue block that opens a screen with its most important fact. [topInset] is the status bar it runs under. */
@Composable
fun HeroBlock(
    road: Road?,
    topInset: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = FikaTheme.hero
    val spacing = FikaTheme.spacing
    CompositionLocalProvider(LocalContentColor provides colors.content) {
        Column(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp))
                .background(colors.container)
                .drawBehind { if (road != null) drawRoad(road, colors) }
                .then(if (onClick != null) Modifier.clickable(onClickLabel = onClickLabel, onClick = onClick) else Modifier)
                .padding(start = spacing.lg, end = spacing.lg, top = topInset + spacing.md, bottom = spacing.lg),
            content = content,
        )
    }
}

private fun DrawScope.drawRoad(road: Road, colors: HeroColors) {
    if (road == Road.Mark) {
        // Keeps its proportions and hugs the bottom right corner, so it still reads when the block shrinks.
        val s = minOf(size.width / 286f, size.height / 300f)
        translate(size.width - 286f * s, size.height - 300f * s) {
            scale(s, Offset.Zero) {
                val f = Path().apply {
                    moveTo(118f, 330f)
                    lineTo(118f, 190f)
                    arcTo(Rect(118f, 128f, 242f, 252f), 180f, 90f, forceMoveTo = false)
                    lineTo(700f, 128f)
                    moveTo(118f, 214f)
                    lineTo(202f, 214f)
                }
                drawPath(f, colors.road, style = Stroke(40f, cap = StrokeCap.Round))
                drawCircle(colors.dot, radius = 21f, center = Offset(238f, 214f))
            }
        }
        return
    }
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(0.52f * w, 1.15f * h)
        cubicTo(0.52f * w, 0.6f * h, 0.7f * w, 0.45f * h, 1.12f * w, 0.45f * h)
    }
    drawPath(path, colors.road, style = Stroke(laneWidth(w), cap = StrokeCap.Round))
}

private fun DrawScope.laneWidth(heroWidth: Float) = minOf(0.13f * heroWidth, 72.dp.toPx())

/**
 * The gap in a delivery's hero where the rider's dot sits, with the road running through it to both edges.
 * Drawing from the gap keeps the dot clear of the text above and below, whatever the height or font size.
 */
@Composable
fun RiderRoad(modifier: Modifier = Modifier) {
    val colors = FikaTheme.hero
    val sidePadding = FikaTheme.spacing.lg
    Spacer(
        modifier.fillMaxWidth().zIndex(-1f).drawBehind {
            val w = size.width + 2 * sidePadding.toPx()
            translate(left = -sidePadding.toPx(), top = size.height / 2) {
                val path = Path().apply {
                    moveTo(-0.07f * w, 0.47f * w)
                    cubicTo(0.29f * w, 0.47f * w, 0.2f * w, 0f, 0.5f * w, 0f)
                    cubicTo(0.8f * w, 0f, 0.75f * w, -0.42f * w, 1.12f * w, -0.42f * w)
                }
                drawPath(path, colors.road, style = Stroke(laneWidth(w), cap = StrokeCap.Round))
                drawCircle(colors.dot, radius = laneWidth(w) * 0.4f, center = Offset(0.5f * w, 0f))
            }
        },
    )
}

/** The one fact a hero is about. Shrinks to fit, so a long name or a large font setting never cuts it off. */
@Composable
fun HeroHeadline(text: String, modifier: Modifier = Modifier, maxSize: TextUnit = 56.sp, maxLines: Int = 2) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.displayLarge.copy(lineHeight = 1.02.em, letterSpacing = (-0.02).em),
        autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = maxSize, stepSize = 2.sp),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Rounded rectangles that tighten when pressed, for the big buttons. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun bigButtonShapes(): ButtonShapes =
    ButtonDefaults.shapes(shape = RoundedCornerShape(20.dp), pressedShape = RoundedCornerShape(12.dp))

/** The primary action on a hero: white on blue. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HeroButton(onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 60.dp, content: @Composable RowScope.() -> Unit) {
    val colors = FikaTheme.hero
    Button(
        onClick = onClick,
        shapes = bigButtonShapes(),
        colors = ButtonDefaults.buttonColors(containerColor = colors.content, contentColor = colors.container),
        modifier = modifier.heightIn(min = height),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HeroIconButton(icon: SolarIcon, contentDescription: String, onClick: () -> Unit, size: Dp = 60.dp) {
    val colors = FikaTheme.hero
    OutlinedButton(
        onClick = onClick,
        shapes = bigButtonShapes(),
        border = BorderStroke(2.dp, colors.content),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.content),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.size(size),
    ) {
        SolarIcon(icon, contentDescription, Modifier.size(26.dp))
    }
}

/** Money on a coloured tag: amber to collect, green when paid. */
@Composable
fun MoneyPill(text: String, paid: Boolean, modifier: Modifier = Modifier, large: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val container: Color = if (paid) FikaTheme.success.successContainer else scheme.tertiaryContainer
    val content: Color = if (paid) FikaTheme.success.success else scheme.tertiary
    Pill(text, container, content, modifier, large)
}

@Composable
fun Pill(text: String, container: Color, content: Color, modifier: Modifier = Modifier, large: Boolean = false) {
    Text(
        text = text,
        color = content,
        style = if (large) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(if (large) 14.dp else 10.dp))
            .background(container)
            .padding(horizontal = if (large) 14.dp else 10.dp, vertical = if (large) 8.dp else 5.dp),
    )
}
