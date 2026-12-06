package com.antigravity.driftclock

import android.view.Surface
import com.antigravity.driftclock.ui.components.TiltMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TiltMapperTest {
    @Test
    fun `small tilt inside dead zone is ignored`() {
        val (x, y) = TiltMapper.screenTilt(0.02f, 0.02f, Surface.ROTATION_0)

        assertEquals(0f, x, 0f)
        assertEquals(0f, y, 0f)
    }

    @Test
    fun `portrait screen maps gravity onto horizontal and vertical axes`() {
        val (x, y) = TiltMapper.screenTilt(0.5f, -0.5f, Surface.ROTATION_0)

        assertTrue(x > 0f)
        assertTrue(y > 0f)
    }

    @Test
    fun `landscape rotation swaps tilt axes`() {
        val (x, y) = TiltMapper.screenTilt(0.5f, -0.5f, Surface.ROTATION_90)

        assertTrue(x > 0f)
        assertTrue(y < 0f)
    }

    @Test
    fun `gyro can never contribute more than thirty five percent`() {
        assertEquals(
            0.35f,
            TiltMapper.contribution(9f),
            0.0001f,
        )
        assertEquals(
            -0.35f,
            TiltMapper.contribution(-9f),
            0.0001f,
        )
    }
}
