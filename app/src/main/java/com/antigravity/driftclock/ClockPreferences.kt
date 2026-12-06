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

    /** A manual palette choice stays locked only for this track key. */
    var lockedTrackKey: String?
        get() = preferences.getString(KEY_LOCKED_TRACK, null)
        set(value) {
            preferences.edit().apply {
                if (value == null) remove(KEY_LOCKED_TRACK)
                else putString(KEY_LOCKED_TRACK, value)
            }.apply()
        }

    private companion object {
        const val KEY_PALETTE_ID = "palette_id"
        const val KEY_LOCKED_TRACK = "locked_track_key"
    }
}
