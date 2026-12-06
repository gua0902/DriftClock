package com.antigravity.driftclock

import androidx.compose.ui.unit.dp
import com.antigravity.driftclock.ui.components.DriftLimits
import org.junit.Assert.assertThrows
import org.junit.Test

class DriftLimitsTest {
    @Test
    fun `negative translation is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            DriftLimits(horizontal = (-1).dp)
        }
        assertThrows(IllegalArgumentException::class.java) {
            DriftLimits(vertical = (-1).dp)
        }
    }

    @Test
    fun `excessive scaling is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            DriftLimits(scaleAmount = 0.09f)
        }
    }

    @Test
    fun `negative rotation is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            DriftLimits(rotationDegrees = -1f)
        }
    }
}
