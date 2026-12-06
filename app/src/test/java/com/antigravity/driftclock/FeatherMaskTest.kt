package com.antigravity.driftclock

import com.antigravity.driftclock.media.FeatherMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatherMaskTest {
    @Test
    fun `center is fully opaque and rim is transparent`() {
        assertEquals(1f, FeatherMask.alphaAt(0f), 0f)
        assertEquals(0f, FeatherMask.alphaAt(1f), 0f)
    }

    @Test
    fun `feather stays fully opaque before its start`() {
        assertEquals(1f, FeatherMask.alphaAt(0.72f), 0f)
    }

    @Test
    fun `feather decreases monotonically`() {
        val values = listOf(0f, 0.2f, 0.5f, 0.72f, 0.8f, 0.9f, 1f)
            .map(FeatherMask::alphaAt)
        values.zipWithNext().forEach { (first, second) ->
            assertTrue(first >= second)
        }
    }
}
