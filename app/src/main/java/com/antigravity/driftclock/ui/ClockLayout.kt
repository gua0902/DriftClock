package com.antigravity.driftclock.ui

/**
 * Pure layout math for the oversized StandBy-style clock. Keeping these values
 * outside the composable makes the overlap and edge bounds unit-testable.
 */
data class ClockLayoutMetrics(
    val fontSizePx: Float,
    val pairWidthPx: Float,
    val digitHeightPx: Float,
    val dotDiameterPx: Float,
    val spacingPx: Float,
    val centerHeightPx: Float,
) {
    val totalWidthPx: Float
        get() = pairWidthPx * 2f + dotDiameterPx + spacingPx * 2f
}

object ClockLayout {
    const val WIDTH_FACTOR = 0.42f
    const val HEIGHT_FACTOR = 0.92f
    const val PAIR_WIDTH_EM = 1.04f
    const val DIGIT_HEIGHT_EM = 1.04f
    const val DOT_DIAMETER_EM = 0.20f
    const val SPACING_EM = 0.007f
    const val CENTER_GAP_EM = 0.17f

    /** Center-to-center spacing inside a two-digit pair; 0.66em glyphs overlap. */
    const val DIGIT_CENTER_SPACING_EM = 0.37f

    /**
     * Align the clock optically with the front camera cutout. The safe-drawing
     * area already shifts the clock away from a side cutout, so this small
     * correction moves the whole clock back toward the camera.
     */
    fun cameraShiftPx(
        leftCutoutPx: Int,
        rightCutoutPx: Int,
        maxShiftPx: Float,
    ): Float = when {
        leftCutoutPx > rightCutoutPx -> -maxShiftPx
        rightCutoutPx > leftCutoutPx -> maxShiftPx
        else -> 0f
    }

    fun forViewport(widthPx: Float, heightPx: Float): ClockLayoutMetrics {
        // During the first measure pass a viewport can briefly be zero-sized.
        // Android text paths require a positive text size, so never publish 0.
        val fontSize = minOf(widthPx * WIDTH_FACTOR, heightPx * HEIGHT_FACTOR)
            .coerceAtLeast(1f)
        return ClockLayoutMetrics(
            fontSizePx = fontSize,
            pairWidthPx = fontSize * PAIR_WIDTH_EM,
            digitHeightPx = fontSize * DIGIT_HEIGHT_EM,
            dotDiameterPx = fontSize * DOT_DIAMETER_EM,
            spacingPx = fontSize * SPACING_EM,
            centerHeightPx = fontSize * (DOT_DIAMETER_EM * 2f + CENTER_GAP_EM),
        )
    }
}
