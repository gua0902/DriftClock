package com.antigravity.driftclock.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * A palette has three everyday roles plus one dedicated timer liquid color.
 * The timer color is only allowed on screen while the Pomodoro timer is active.
 *
 * [accent] paints the central dots and the intersection where two overlapping
 * digits meet. [timerLiquid] is a deliberately light mist so the black play
 * glyph stays readable inside the liquid-filled button.
 */
@Immutable
data class ClockPalette(
    val id: String,
    val displayName: String,
    val digitA: Color,
    val digitB: Color,
    val accent: Color,
    val timerLiquid: Color,
    val background: Color = Color.Black,
) {
    val control: Color get() = accent
    val onControl: Color get() = background
    val secondaryText: Color get() = digitB.copy(alpha = 0.72f)
    val panel: Color get() = background

    fun digitColorAt(position: Int): Color = if (position % 2 == 0) digitA else digitB

    /** Everyday UI is strictly limited to three hues. */
    val foregroundColors: Set<Color> get() = setOf(digitA, digitB, accent)
}

object ClockPalettes {
    const val DEFAULT_ID = "lime-lavender"

    val presets: List<ClockPalette> = listOf(
        ClockPalette(
            id = DEFAULT_ID,
            displayName = "青檸薰衣草",
            digitA = Color(0xFFC7A6FF),
            digitB = Color(0xFFFF9D7A),
            accent = Color(0xFFE8FF70),
            timerLiquid = Color(0xFFDCCFFF),
            background = Color(0xFF000000),
        ),
        ClockPalette(
            id = "peach-soda",
            displayName = "蜜桃汽水",
            digitA = Color(0xFFFFB4A2),
            digitB = Color(0xFFFF8FAB),
            accent = Color(0xFFFFD166),
            timerLiquid = Color(0xFFD9F3FF),
            background = Color(0xFF000000),
        ),
        ClockPalette(
            id = "glacier",
            displayName = "冰川薄荷",
            digitA = Color(0xFFA9B7FF),
            digitB = Color(0xFF70F5D2),
            accent = Color(0xFF9AE6FF),
            timerLiquid = Color(0xFFFFE1D6),
            background = Color(0xFF000000),
        ),
        ClockPalette(
            id = "milk",
            displayName = "靜謐牛奶",
            digitA = Color(0xFFF5F3EA),
            digitB = Color(0xFFD9D6CA),
            accent = Color(0xFFF5F3EA),
            timerLiquid = Color(0xFFDDE7F2),
            background = Color(0xFF000000),
        ),
        ClockPalette(
            id = "apricot",
            displayName = "杏桃夕陽",
            digitA = Color(0xFFFF9671),
            digitB = Color(0xFFFFC75F),
            accent = Color(0xFFF9F871),
            timerLiquid = Color(0xFFD9ECFF),
            background = Color(0xFF000000),
        ),
        ClockPalette(
            id = "berry-neon",
            displayName = "莓果霓虹",
            digitA = Color(0xFFFF5C8A),
            digitB = Color(0xFFB388FF),
            accent = Color(0xFFFFD1E8),
            timerLiquid = Color(0xFFE4D9FF),
            background = Color(0xFF000000),
        ),
        ClockPalette(
            id = "deep-sea-nebula",
            displayName = "深海星雲",
            digitA = Color(0xFF7C6CFF),
            digitB = Color(0xFF3DD9B4),
            accent = Color(0xFFC9F7FF),
            timerLiquid = Color(0xFFFFE0EA),
            background = Color(0xFF000000),
        ),
        ClockPalette(
            id = "rose-quartz",
            displayName = "玫瑰石英",
            digitA = Color(0xFFFF8A9E),
            digitB = Color(0xFFE6C7FF),
            accent = Color(0xFFFFF0F5),
            timerLiquid = Color(0xFFD9E8FF),
            background = Color(0xFF000000),
        ),
        ClockPalette(
            id = "terracotta-blue",
            displayName = "赤陶藍",
            digitA = Color(0xFFFF7A59),
            digitB = Color(0xFF5CA8FF),
            accent = Color(0xFFFFE1D6),
            timerLiquid = Color(0xFFE6F7FF),
            background = Color(0xFF000000),
        ),
    )

    fun byId(id: String): ClockPalette = presets.firstOrNull { it.id == id } ?: presets.first()

    fun next(id: String): ClockPalette {
        val currentIndex = presets.indexOfFirst { it.id == id }
        if (currentIndex < 0) return presets.first()
        return presets[(currentIndex + 1) % presets.size]
    }
}
