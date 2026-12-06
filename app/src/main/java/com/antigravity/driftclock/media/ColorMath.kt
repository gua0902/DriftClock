package com.antigravity.driftclock.media

import kotlin.math.cbrt
import kotlin.math.pow

/** sRGB/OKLab helpers shared by artwork analysis and palette matching. */
object ColorMath {
    fun alpha(argb: Int): Int = argb ushr 24 and 0xFF
    fun red(argb: Int): Int = argb ushr 16 and 0xFF
    fun green(argb: Int): Int = argb ushr 8 and 0xFF
    fun blue(argb: Int): Int = argb and 0xFF

    fun argb(red: Int, green: Int, blue: Int, alpha: Int = 255): Int =
        (alpha.coerceIn(0, 255) shl 24) or
            (red.coerceIn(0, 255) shl 16) or
            (green.coerceIn(0, 255) shl 8) or
            blue.coerceIn(0, 255)

    fun argbToOklab(argb: Int): FloatArray {
        fun linear(channel: Int): Float {
            val value = channel / 255f
            return if (value <= 0.04045f) value / 12.92f
            else ((value + 0.055f) / 1.055f).pow(2.4f)
        }
        val r = linear(red(argb))
        val g = linear(green(argb))
        val b = linear(blue(argb))
        val l = 0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b
        val m = 0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b
        val s = 0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b
        val lRoot = cbrt(l.toDouble()).toFloat()
        val mRoot = cbrt(m.toDouble()).toFloat()
        val sRoot = cbrt(s.toDouble()).toFloat()
        return floatArrayOf(
            0.2104542553f * lRoot + 0.7936177850f * mRoot - 0.0040720468f * sRoot,
            1.9779984951f * lRoot - 2.4285922050f * mRoot + 0.4505937099f * sRoot,
            0.0259040371f * lRoot + 0.7827717662f * mRoot - 0.8086757660f * sRoot,
        )
    }

    fun chroma(lab: FloatArray): Float =
        kotlin.math.sqrt(lab[1] * lab[1] + lab[2] * lab[2])

    fun distanceSquared(first: FloatArray, second: FloatArray): Float {
        val dl = first[0] - second[0]
        val da = first[1] - second[1]
        val db = first[2] - second[2]
        return dl * dl + da * da + db * db
    }
}
