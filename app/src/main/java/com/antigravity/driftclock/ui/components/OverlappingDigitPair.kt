package com.antigravity.driftclock.ui.components

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.core.content.res.ResourcesCompat
import com.antigravity.driftclock.R
import com.antigravity.driftclock.ui.ClockLayout

private data class DigitPaths(
    val first: Path,
    val second: Path,
    val overlap: Path?,
)

/**
 * Draws two digits as vector glyph paths with deliberate negative tracking.
 * The path intersection is repainted with the palette's third color, so the
 * overlap really is the third color instead of a translucent approximation.
 */
@Composable
fun OverlappingDigitPair(
    value: String,
    colorA: Color,
    colorB: Color,
    overlapColor: Color,
    fontSize: TextUnit,
    pairWidth: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    require(value.length == 2) { "A clock pair must contain exactly two digits" }
    val context = LocalContext.current
    val density = LocalDensity.current
    val typeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.m_plus_rounded_1c_black)
            ?: Typeface.DEFAULT_BOLD
    }
    val fontSizePx = with(density) { fontSize.toPx() }
    val pairWidthPx = with(density) { pairWidth.toPx() }
    val heightPx = with(density) { height.toPx() }
    val paths = remember(typeface, value, fontSizePx, pairWidthPx, heightPx) {
        buildDigitPaths(typeface, value, fontSizePx, pairWidthPx, heightPx)
    }
    val animatedA by animateColorAsState(colorA, tween(700), label = "digit-a")
    val animatedB by animateColorAsState(colorB, tween(700), label = "digit-b")
    val animatedOverlap by animateColorAsState(
        overlapColor,
        tween(700),
        label = "digit-overlap",
    )

    Canvas(
        modifier = modifier
            .semantics { contentDescription = value },
    ) {
        val canvas = drawContext.canvas.nativeCanvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        paint.color = animatedA.toArgb()
        canvas.drawPath(paths.first, paint)
        paint.color = animatedB.toArgb()
        canvas.drawPath(paths.second, paint)
        paths.overlap?.let { intersection ->
            paint.color = animatedOverlap.toArgb()
            canvas.drawPath(intersection, paint)
        }
    }
}

private fun buildDigitPaths(
    typeface: Typeface,
    value: String,
    fontSizePx: Float,
    pairWidthPx: Float,
    heightPx: Float,
): DigitPaths {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = fontSizePx
        isSubpixelText = true
        isLinearText = true
    }
    val metrics = paint.fontMetrics
    val baseline = heightPx / 2f - (metrics.ascent + metrics.descent) / 2f
    val advance = paint.measureText("0")
    val centerSpacing = fontSizePx * ClockLayout.DIGIT_CENTER_SPACING_EM
    val contentWidth = advance + centerSpacing
    val startX = (pairWidthPx - contentWidth) / 2f

    val first = Path()
    paint.getTextPath(value[0].toString(), 0, 1, startX, baseline, first)
    val second = Path()
    paint.getTextPath(
        value[1].toString(),
        0,
        1,
        startX + centerSpacing,
        baseline,
        second,
    )

    val intersection = Path(first)
    val hasOverlap = intersection.op(second, Path.Op.INTERSECT)
    val overlapBounds = RectF()
    intersection.computeBounds(overlapBounds, true)
    return DigitPaths(
        first = first,
        second = second,
        overlap = intersection.takeIf {
            hasOverlap && overlapBounds.width() > 0f && overlapBounds.height() > 0f
        },
    )
}
