package com.antigravity.driftclock.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Keeps the center fully opaque and fades the last [featherStart]..1 section
 * of the circular radius to transparent. The layer must be offscreen so DstIn
 * only affects this artwork, never the black background.
 */
fun Modifier.featheredCircle(featherStart: Float = 0.76f): Modifier {
    require(featherStart in 0f..1f)
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawFeatherMask(featherStart)
        }
}

private fun DrawScope.drawFeatherMask(featherStart: Float) {
    val radius = size.minDimension / 2f
    if (radius <= 0f) return
    val brush = Brush.radialGradient(
        colorStops = arrayOf(
            0f to Color.White,
            featherStart to Color.White,
            (featherStart + (1f - featherStart) * 0.55f) to Color(0xCCFFFFFF),
            1f to Color.Transparent,
        ),
        center = center,
        radius = radius,
    )
    drawRect(brush = brush, blendMode = BlendMode.DstIn)
}
