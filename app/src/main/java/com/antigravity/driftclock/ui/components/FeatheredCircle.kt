package com.antigravity.driftclock.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Fades the outside of a circular image into the pure-black OLED background.
 * This intentionally uses a clipped opaque overlay instead of an offscreen
 * DstIn layer: visually equivalent here, but much less fragile on devices that
 * mishandle compositing strategies or hardware bitmaps.
 */
fun Modifier.featheredCircle(featherStart: Float = 0.76f): Modifier {
    require(featherStart in 0f..1f)
    return clip(CircleShape).drawWithContent {
        drawContent()
        val radius = size.minDimension / 2f
        if (radius <= 0f) return@drawWithContent
        val brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to Color.Transparent,
                featherStart to Color.Transparent,
                (featherStart + (1f - featherStart) * 0.55f) to Color.Black.copy(alpha = 0.28f),
                1f to Color.Black,
            ),
            center = center,
            radius = radius,
        )
        drawCircle(brush = brush, radius = radius, center = center)
    }
}
