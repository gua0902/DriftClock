package com.antigravity.driftclock.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

@Composable
fun DriftClockTheme(
    palette: ClockPalette,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.background,
            background = palette.background,
            onBackground = palette.digitA,
            surface = palette.background,
            onSurface = palette.digitA,
            surfaceVariant = palette.background,
            onSurfaceVariant = palette.secondaryText,
        ),
        content = content,
    )
}
