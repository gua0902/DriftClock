package com.antigravity.driftclock

import androidx.compose.ui.graphics.Color
import com.antigravity.driftclock.ui.theme.ClockPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockPalettesTest {
    @Test
    fun `palette ids are unique and default exists`() {
        val ids = ClockPalettes.presets.map { it.id }

        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.contains(ClockPalettes.DEFAULT_ID))
    }

    @Test
    fun `every preset keeps a pure black OLED background`() {
        ClockPalettes.presets.forEach { palette ->
            assertEquals("Unexpected background for ${palette.id}", Color.Black, palette.background)
        }
    }

    @Test
    fun `each preset exposes no more than three foreground hues`() {
        ClockPalettes.presets.forEach { palette ->
            assertTrue(
                "${palette.id} introduced too many colors",
                palette.foregroundColors.size <= 3,
            )
        }
    }

    @Test
    fun `adjacent digits always use different colors`() {
        ClockPalettes.presets.forEach { palette ->
            assertNotEquals(palette.digitColorAt(0), palette.digitColorAt(1))
            assertNotEquals(palette.digitColorAt(2), palette.digitColorAt(3))
        }
    }

    @Test
    fun `next palette wraps to the beginning`() {
        val last = ClockPalettes.presets.last()
        assertEquals(ClockPalettes.presets.first(), ClockPalettes.next(last.id))
    }

    @Test
    fun `unknown id falls back to default`() {
        assertEquals(ClockPalettes.DEFAULT_ID, ClockPalettes.byId("missing").id)
    }
}
