package com.antigravity.driftclock.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class ProcessedArtwork(
    val bitmap: Bitmap,
    val dominantColorArgb: Int?,
)

/**
 * Crops the cover to a square, extracts its dominant color, then bakes a smooth
 * radial alpha mask into the bitmap itself. Baking the feather once removes the
 * white fringe and jagged edge that a clipped black overlay produced at draw
 * time, and also makes cross-fades start from an already-feathered image.
 */
object ArtworkProcessor {
    const val DEFAULT_SIZE = 640
    private const val FEATHER_START = 0.72f

    fun process(source: Bitmap, outputSize: Int = DEFAULT_SIZE): ProcessedArtwork {
        require(!source.isRecycled) { "Album artwork was already recycled" }
        val square = centerCrop(source, outputSize)
        val sample = Bitmap.createScaledBitmap(square, 48, 48, true)
        val samplePixels = IntArray(48 * 48)
        sample.getPixels(samplePixels, 0, 48, 0, 0, 48, 48)
        if (sample !== square) sample.recycle()
        val dominant = AlbumColorAnalyzer.extract(samplePixels)?.argb

        val width = square.width
        val height = square.height
        val pixels = IntArray(width * height)
        square.getPixels(pixels, 0, width, 0, 0, width, height)
        val radius = min(width, height) / 2f
        val cx = (width - 1) / 2f
        val cy = (height - 1) / 2f
        for (y in 0 until height) {
            for (x in 0 until width) {
                val distance = sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy)) / radius
                val feather = FeatherMask.alphaAt(distance, FEATHER_START)
                val index = y * width + x
                val color = pixels[index]
                val alpha = ((ColorMath.alpha(color) * feather) + 0.5f).toInt().coerceIn(0, 255)
                pixels[index] = (alpha shl 24) or (color and 0x00FFFFFF)
            }
        }
        square.setHasAlpha(true)
        square.setPixels(pixels, 0, width, 0, 0, width, height)
        return ProcessedArtwork(square, dominant)
    }

    private fun centerCrop(source: Bitmap, requestedSize: Int): Bitmap {
        // Spotify and some OEM players expose hardware bitmaps through
        // MediaMetadata. A software Canvas cannot sample those reliably.
        val input = if (source.config == Bitmap.Config.HARDWARE) {
            source.copy(Bitmap.Config.ARGB_8888, false)
                ?: throw IllegalArgumentException("Could not copy hardware artwork")
        } else {
            source
        }
        try {
            val sourceSide = min(input.width, input.height).coerceAtLeast(1)
            val outputSide = min(requestedSize, sourceSide).coerceAtLeast(64)
            val left = (input.width - sourceSide) / 2
            val top = (input.height - sourceSide) / 2
            val output = Bitmap.createBitmap(outputSide, outputSide, Bitmap.Config.ARGB_8888)
            output.setHasAlpha(true)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(
                input,
                Rect(left, top, left + sourceSide, top + sourceSide),
                Rect(0, 0, outputSide, outputSide),
                paint,
            )
            return output
        } finally {
            if (input !== source) input.recycle()
        }
    }
}

object FeatherMask {
    /**
     * Smoothstep feather. Values outside `start..1` are clamped; the result is
     * opaque in the center and exactly transparent at the rim.
     */
    fun alphaAt(normalizedDistance: Float, start: Float = 0.72f): Float {
        val t = ((normalizedDistance - start) / (1f - start)).coerceIn(0f, 1f)
        val smooth = t * t * (3f - 2f * t)
        return 1f - smooth
    }
}
