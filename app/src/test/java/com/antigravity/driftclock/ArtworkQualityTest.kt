package com.antigravity.driftclock

import com.antigravity.driftclock.media.ArtworkQuality
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkQualityTest {
    @Test
    fun `high resolution artwork stays sharp`() {
        assertFalse(ArtworkQuality.needsSoftFocus(1024, 1024, 480f))
    }

    @Test
    fun `small artwork is softened before it becomes blocky`() {
        assertTrue(ArtworkQuality.needsSoftFocus(320, 320, 480f))
    }

    @Test
    fun `unknown or missing artwork never triggers blur`() {
        assertFalse(ArtworkQuality.needsSoftFocus(0, 0, 480f))
        assertFalse(ArtworkQuality.needsSoftFocus(100, 100, 0f))
    }
}
