package com.antigravity.driftclock.ui.components

import kotlin.math.abs

enum class SwipeDirection { PREVIOUS, NEXT }

object ArtworkSwipe {
    const val THRESHOLD_RATIO = 0.40f
    private const val HORIZONTAL_DOMINANCE = 1.2f

    /**
     * A swipe only becomes a track change when it crosses 40% of the dot
     * diameter and is clearly horizontal. A slower diagonal drag stays local.
     */
    fun direction(totalX: Float, totalY: Float, diameterPx: Float): SwipeDirection? {
        if (diameterPx <= 0f) return null
        val threshold = diameterPx * THRESHOLD_RATIO
        if (abs(totalX) <= threshold) return null
        if (abs(totalX) <= abs(totalY) * HORIZONTAL_DOMINANCE) return null
        return if (totalX < 0f) SwipeDirection.NEXT else SwipeDirection.PREVIOUS
    }
}
