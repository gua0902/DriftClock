package com.antigravity.driftclock.media

import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Small, deterministic dominant-color sampler. It rejects black/white/gray
 * pixels, buckets the rest in OKLab hue/lightness/chroma space, and returns the
 * average sRGB color of the most visually substantial bucket.
 */
object AlbumColorAnalyzer {
    private data class Accumulator(
        var count: Int = 0,
        var red: Long = 0,
        var green: Long = 0,
        var blue: Long = 0,
        var chroma: Float = 0f,
    )

    data class DominantColor(
        val argb: Int,
        val lightness: Float,
        val chroma: Float,
    )

    fun extract(pixels: IntArray): DominantColor? {
        if (pixels.isEmpty()) return null
        val buckets = HashMap<Int, Accumulator>()
        for (pixel in pixels) {
            if (ColorMath.alpha(pixel) < 180) continue
            val lab = ColorMath.argbToOklab(pixel)
            val lightness = lab[0]
            val chroma = hypot(lab[1], lab[2])
            if (lightness < 0.16f || lightness > 0.92f || chroma < 0.035f) continue
            val hue = ((Math.toDegrees(atan2(lab[2], lab[1]).toDouble()) + 360.0) % 360.0)
            val hueBin = (hue / 15.0).toInt().coerceIn(0, 23)
            val lightnessBin = when {
                lightness < 0.42f -> 0
                lightness < 0.68f -> 1
                else -> 2
            }
            val chromaBin = when {
                chroma < 0.11f -> 0
                chroma < 0.22f -> 1
                else -> 2
            }
            val key = (hueBin * 9) + (lightnessBin * 3) + chromaBin
            val accumulator = buckets.getOrPut(key) { Accumulator() }
            accumulator.count++
            accumulator.red += ColorMath.red(pixel)
            accumulator.green += ColorMath.green(pixel)
            accumulator.blue += ColorMath.blue(pixel)
            accumulator.chroma += chroma
        }
        val best = buckets.values.maxByOrNull {
            it.count * (0.55f + (it.chroma / it.count.coerceAtLeast(1)))
        } ?: return null
        val argb = ColorMath.argb(
            red = (best.red / best.count).toInt(),
            green = (best.green / best.count).toInt(),
            blue = (best.blue / best.count).toInt(),
        )
        val lab = ColorMath.argbToOklab(argb)
        return DominantColor(
            argb = argb,
            lightness = lab[0],
            chroma = hypot(lab[1], lab[2]),
        )
    }
}
