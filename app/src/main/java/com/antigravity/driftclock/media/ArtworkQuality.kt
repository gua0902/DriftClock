package com.antigravity.driftclock.media

object ArtworkQuality {
    private const val MIN_SOURCE_MULTIPLIER = 1.25f

    /**
     * Blur is a last resort. A source is only soft-focused when its smallest
     * edge cannot cover the displayed disc at roughly 1.25x density.
     */
    fun needsSoftFocus(
        sourceWidth: Int,
        sourceHeight: Int,
        targetSizePx: Float,
    ): Boolean {
        if (sourceWidth <= 0 || sourceHeight <= 0 || targetSizePx <= 0f) return false
        return minOf(sourceWidth, sourceHeight) < targetSizePx * MIN_SOURCE_MULTIPLIER
    }
}
