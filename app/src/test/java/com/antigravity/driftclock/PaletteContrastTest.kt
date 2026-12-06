package com.antigravity.driftclock

import androidx.compose.ui.graphics.Color
import com.antigravity.driftclock.ui.theme.ClockPalettes
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteContrastTest {
    private val expectedPalettes = mapOf(
        "lime-lavender" to listOf(0xFFC7A6FF, 0xFFFF9D7A, 0xFFE8FF70, 0xFFDCCFFF),
        "peach-soda" to listOf(0xFFFFB4A2, 0xFFFF8FAB, 0xFFFFD166, 0xFFD9F3FF),
        "glacier" to listOf(0xFFA9B7FF, 0xFF70F5D2, 0xFF9AE6FF, 0xFFFFE1D6),
        "milk" to listOf(0xFFF5F3EA, 0xFFD9D6CA, 0xFFF5F3EA, 0xFFDDE7F2),
        "apricot" to listOf(0xFFFF9671, 0xFFFFC75F, 0xFFF9F871, 0xFFD9ECFF),
        "berry-neon" to listOf(0xFFFF5C8A, 0xFFB388FF, 0xFFFFD1E8, 0xFFE4D9FF),
        "deep-sea-nebula" to listOf(0xFF7C6CFF, 0xFF3DD9B4, 0xFFC9F7FF, 0xFFFFE0EA),
        "rose-quartz" to listOf(0xFFFF8A9E, 0xFFE6C7FF, 0xFFFFF0F5, 0xFFD9E8FF),
        "terracotta-blue" to listOf(0xFFFF7A59, 0xFF5CA8FF, 0xFFFFE1D6, 0xFFE6F7FF),
    )

    @Test
    fun `all nine palettes keep their exact colors`() {
        assertEquals(9, ClockPalettes.presets.size)
        expectedPalettes.forEach { (id, expected) ->
            val palette = ClockPalettes.byId(id)
            assertEquals(id, palette.id)
            assertEquals(Color(expected[0]), palette.digitA)
            assertEquals(Color(expected[1]), palette.digitB)
            assertEquals(Color(expected[2]), palette.accent)
            assertEquals(Color(expected[3]), palette.timerLiquid)
        }
    }

    @Test
    fun `all large clock colors keep at least three to one contrast on black`() {
        ClockPalettes.presets.forEach { palette ->
            palette.foregroundColors.forEach { color ->
                val ratio = (relativeLuminance(color) + 0.05f) / 0.05f
                assertTrue(
                    "${palette.id} color ${color.value.toString(16)} has only $ratio:1",
                    ratio >= 3f,
                )
            }
            val timerRatio = (relativeLuminance(palette.timerLiquid) + 0.05f) / 0.05f
            assertTrue("${palette.id} timer color has only $timerRatio:1", timerRatio >= 3f)
        }
    }

    @Test
    fun `timer liquid is a distinct fourth role`() {
        ClockPalettes.presets.forEach { palette ->
            assertTrue(palette.timerLiquid != palette.accent)
            assertTrue(palette.timerLiquid != palette.digitA)
            assertTrue(palette.timerLiquid != palette.digitB)
            assertTrue(palette.foregroundColors.size in 2..3)
        }
    }

    private fun relativeLuminance(color: Color): Float {
        fun channel(value: Float): Float =
            if (value <= 0.04045f) value / 12.92f
            else ((value + 0.055f) / 1.055f).pow(2.4f)
        return 0.2126f * channel(color.red) +
            0.7152f * channel(color.green) +
            0.0722f * channel(color.blue)
    }
}
