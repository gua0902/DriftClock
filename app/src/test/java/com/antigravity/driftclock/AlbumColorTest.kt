package com.antigravity.driftclock

import com.antigravity.driftclock.media.AlbumColorAnalyzer
import com.antigravity.driftclock.media.AlbumPaletteMatcher
import com.antigravity.driftclock.media.ColorMath
import com.antigravity.driftclock.ui.theme.ClockPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumColorTest {
    @Test
    fun `red pixels produce a usable dominant color`() {
        val pixels = IntArray(64) { 0xFFFF2D55.toInt() }

        val dominant = AlbumColorAnalyzer.extract(pixels)

        assertNotNull(dominant)
        assertTrue(ColorMath.red(dominant!!.argb) > 180)
        assertTrue(ColorMath.green(dominant.argb) < 180)
    }

    @Test
    fun `gray image has no confident dominant color`() {
        val pixels = IntArray(64) { 0xFF777777.toInt() }

        assertNull(AlbumColorAnalyzer.extract(pixels))
    }

    @Test
    fun `exact palette color matches its own palette`() {
        val match = AlbumPaletteMatcher.match(0xFFFF5C8A.toInt(), ClockPalettes.presets)

        assertEquals("berry-neon", match?.id)
    }

    @Test
    fun `blue palette color matches its own palette`() {
        val match = AlbumPaletteMatcher.match(0xFF5CA8FF.toInt(), ClockPalettes.presets)

        assertEquals("terracotta-blue", match?.id)
    }

    @Test
    fun `gray does not force a palette change`() {
        assertNull(AlbumPaletteMatcher.match(0xFF777777.toInt(), ClockPalettes.presets))
    }
}
