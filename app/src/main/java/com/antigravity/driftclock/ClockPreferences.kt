package com.antigravity.driftclock

import android.content.Context
import com.antigravity.driftclock.ui.theme.ClockPalettes

class ClockPreferences(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "drift_clock_preferences",
        Context.MODE_PRIVATE,
    )

    var paletteId: String
        get() = preferences.getString(KEY_PALETTE_ID, ClockPalettes.DEFAULT_ID)
            ?: ClockPalettes.DEFAULT_ID
        set(value) {
            preferences.edit().putString(KEY_PALETTE_ID, value).apply()
        }

    private companion object {
        const val KEY_PALETTE_ID = "palette_id"
    }
}
