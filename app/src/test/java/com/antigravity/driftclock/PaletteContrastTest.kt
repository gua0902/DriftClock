package com.antigravity.driftclock

import androidx.compose.ui.graphics.Color
import com.antigravity.driftclock.ui.theme.ClockPalettes
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteContrastTest {
    private val originalPalettes = mapOf(
        "lime-lavender" to listOf(0xFFC7A6FF, 0xFFFF9D7A, 0xFFE8FF70),
        "peach-soda" to listOf(0xFFFFB4A2, 0xFFFF8FAB, 0xFFFFD166),
        "glacier" to listOf(0xFFA9B7FF, 0xFF70F5D2, 0xFF9AE6FF),
        "milk" to listOf(0xFFF5F3EA, 0xFFD9D6CA, 0xFFF5F3EA),
        "apricot" to listOf(0xFFFF9671, 0xFFFFC75F, 0xFFF9F871),
    )
    private val newPaletteIds = setOf(
        "catppuccin-mocha",
        "tokyo-night",
        "nord",
        "gruvbox-dark",
        "okabe-ito",
        "solarized-dark",
    )

    @Test
    fun `original five palettes and their colors stay unchanged`() {
        originalPalettes.forEach { (id, expected) ->
            val palette = ClockPalettes.byId(id)
            assertEquals(id, palette.id)
            assertEquals(Color(expected[0]), palette.digitA)
            assertEquals(Color(expected[1]), palette.digitB)
            assertEquals(Color(expected[2]), palette.accent)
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
        }
    }

    @Test
    fun `new palettes use the lightest color for the progress and overlap role`() {
        ClockPalettes.presets.filter { it.id in newPaletteIds }.forEach { palette ->
            val accentLuminance = relativeLuminance(palette.accent)
            assertTrue(
                "${palette.id} accent is not the lightest role",
                accentLuminance >= relativeLuminance(palette.digitA) &&
                    accentLuminance >= relativeLuminance(palette.digitB),
            )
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
