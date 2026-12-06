package com.antigravity.driftclock.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * A palette has exactly three visual roles. The album artwork keeps its own
 * colors, but every drawn UI element uses one of these three.
 *
 * [accent] is intentionally the lightest color: it paints the central dots and
 * the intersection where two overlapping digits meet.
 */
@Immutable
data class ClockPalette(
    val id: String,
    val displayName: String,
    val digitA: Color,
    val digitB: Color,
    val accent: Color,
    val background: Color = Color.Black,
) {
    val control: Color get() = accent
    val onControl: Color get() = background
    val secondaryText: Color get() = digitB.copy(alpha = 0.72f)
    val panel: Color get() = background

    fun digitColorAt(position: Int): Color = if (position % 2 == 0) digitA else digitB

    /** Derived roles must never introduce a fourth hue. */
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
            background = Color(0xFF000000),
        ),
        ClockPalette(
            id = "peach-soda",
            displayName = "蜜桃汽水",
            digitA = Color(0xFFFFB4A2),
            digitB = Color(0xFFFF8FAB),
            accent = Color(0xFFFFD166),
            background = Color(0xFF000000),
        ),
        ClockPalette(
            id = "glacier",
            displayName = "冰川薄荷",
            digitA = Color(0xFFA9B7FF),
            digitB = Color(0xFF70F5D2),
            accent = Color(0xFF9AE6FF),
            background = Color(0xFF000000),
        ),
        ClockPalette(
            id = "milk",
            displayName = "靜謐牛奶",
            digitA = Color(0xFFF5F3EA),
            digitB = Color(0xFFD9D6CA),
            accent = Color(0xFFF5F3EA),
            background = Color(0xFF000000),
        ),
        ClockPalette(
            id = "apricot",
            displayName = "杏桃夕陽",
            digitA = Color(0xFFFF9671),
            digitB = Color(0xFFFFC75F),
            accent = Color(0xFFF9F871),
            background = Color(0xFF000000),
        ),

        // The palettes below are unmodified accents from published color systems.
        // https://catppuccin.com/palette/ (Mocha)
        ClockPalette(
            id = "catppuccin-mocha",
            displayName = "Catppuccin 摩卡",
            digitA = Color(0xFFFAB387),
            digitB = Color(0xFFF5C2E7),
            accent = Color(0xFFF9E2AF),
            background = Color(0xFF000000),
        ),
        // https://github.com/folke/tokyonight.nvim
        ClockPalette(
            id = "tokyo-night",
            displayName = "東京夜",
            digitA = Color(0xFF7AA2F7),
            digitB = Color(0xFFBB9AF7),
            accent = Color(0xFF7DCFFF),
            background = Color(0xFF000000),
        ),
        // https://www.nordtheme.com/
        ClockPalette(
            id = "nord",
            displayName = "Nord 北境",
            digitA = Color(0xFFBF616A),
            digitB = Color(0xFF88C0D0),
            accent = Color(0xFFEBCB8B),
            background = Color(0xFF000000),
        ),
        // https://github.com/morhetz/gruvbox
        ClockPalette(
            id = "gruvbox-dark",
            displayName = "Gruvbox 暖木",
            digitA = Color(0xFFFE8019),
            digitB = Color(0xFF8EC07C),
            accent = Color(0xFFFABD2F),
            background = Color(0xFF000000),
        ),
        // Okabe & Ito (2008), color universal design palette.
        ClockPalette(
            id = "okabe-ito",
            displayName = "Okabe-Ito 友善",
            digitA = Color(0xFFD55E00),
            digitB = Color(0xFF56B4E9),
            accent = Color(0xFFF0E442),
            background = Color(0xFF000000),
        ),
        // https://ethanschoonover.com/solarized/
        ClockPalette(
            id = "solarized-dark",
            displayName = "Solarized 日蝕",
            digitA = Color(0xFFD33682),
            digitB = Color(0xFFB58900),
            accent = Color(0xFF2AA198),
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
