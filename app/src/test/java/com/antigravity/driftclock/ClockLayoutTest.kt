package com.antigravity.driftclock

import com.antigravity.driftclock.ui.ClockLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockLayoutTest {
    @Test
    fun `landscape clock fills width without spilling past its bounds`() {
        val metrics = ClockLayout.forViewport(widthPx = 1000f, heightPx = 500f)

        assertTrue(metrics.totalWidthPx <= 1000f)
        assertTrue(metrics.totalWidthPx >= 850f)
        assertEquals(390f, metrics.fontSizePx, 0.01f)
    }

    @Test
    fun `height limits the font on unusually tall viewports`() {
        val metrics = ClockLayout.forViewport(widthPx = 900f, heightPx = 300f)

        assertEquals(252f, metrics.fontSizePx, 0.01f)
        assertTrue(metrics.centerHeightPx <= 300f)
    }

    @Test
    fun `center dots keep a substantial visual weight`() {
        val metrics = ClockLayout.forViewport(widthPx = 1000f, heightPx = 500f)

        assertTrue(metrics.dotDiameterPx >= metrics.fontSizePx * 0.29f)
    }

    @Test
    fun `portrait layout still fits the available width`() {
        val metrics = ClockLayout.forViewport(widthPx = 344f, heightPx = 776f)

        assertTrue(metrics.totalWidthPx <= 344f)
        assertTrue(metrics.fontSizePx > 0f)
    }

    @Test
    fun `zero-sized first measure never creates an invalid font size`() {
        val metrics = ClockLayout.forViewport(widthPx = 0f, heightPx = 0f)

        assertTrue(metrics.fontSizePx >= 1f)
    }
}
