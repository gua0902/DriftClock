package com.antigravity.driftclock.media

import androidx.compose.ui.graphics.toArgb
import com.antigravity.driftclock.ui.theme.ClockPalette

/**
 * Matches the dominant artwork color to the nearest color in any of the
 * available palettes. Deliberately low-confidence matches return null so a
 * monochrome cover does not force an arbitrary palette change.
 */
object AlbumPaletteMatcher {
    private const val MIN_CHROMA = 0.035f
    private const val MAX_DISTANCE = 0.32f

    fun match(
        dominantColorArgb: Int,
        palettes: List<ClockPalette>,
    ): ClockPalette? {
        val dominant = ColorMath.argbToOklab(dominantColorArgb)
        if (ColorMath.chroma(dominant) < MIN_CHROMA) return null
        var best: ClockPalette? = null
        var bestDistance = Float.MAX_VALUE
        for (palette in palettes) {
            for (color in listOf(palette.digitA, palette.digitB, palette.accent)) {
                val distance = ColorMath.distanceSquared(
                    dominant,
                    ColorMath.argbToOklab(color.toArgb()),
                )
                if (distance < bestDistance) {
                    bestDistance = distance
                    best = palette
                }
            }
        }
        return if (bestDistance <= MAX_DISTANCE * MAX_DISTANCE) best else null
    }
}
