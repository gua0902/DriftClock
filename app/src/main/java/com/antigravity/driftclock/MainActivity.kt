package com.antigravity.driftclock

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.antigravity.driftclock.media.MediaStateRepository
import com.antigravity.driftclock.media.MusicNotificationListener
import com.antigravity.driftclock.ui.DriftClockScreen
import com.antigravity.driftclock.ui.theme.ClockPalettes
import com.antigravity.driftclock.ui.theme.DriftClockTheme

class MainActivity : ComponentActivity() {
    private lateinit var preferences: ClockPreferences
    private val notificationAccessGranted = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = ClockPreferences(this)
        configureWindow()

        setContent {
            var paletteId by remember { mutableStateOf(preferences.paletteId) }
            val palette = ClockPalettes.byId(paletteId)
            val mediaState by MediaStateRepository.state.collectAsStateWithLifecycle()

            DriftClockTheme(palette) {
                DriftClockScreen(
                    palette = palette,
                    mediaState = mediaState,
                    notificationAccessGranted = notificationAccessGranted.value,
                    onOpenNotificationAccess = ::openNotificationAccessSettings,
                    onNextPalette = {
                        val next = ClockPalettes.next(paletteId)
                        paletteId = next.id
                        preferences.paletteId = next.id
                    },
                    onTogglePlayback = MediaStateRepository::togglePlayback,
                    onSeekToFraction = MediaStateRepository::seekToFraction,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()
        val granted = NotificationManagerCompat.getEnabledListenerPackages(this)
            .contains(packageName)
        notificationAccessGranted.value = granted
        if (granted) {
            try {
                NotificationListenerService.requestRebind(
                    android.content.ComponentName(this, MusicNotificationListener::class.java),
                )
            } catch (_: RuntimeException) {
                // Android will bind the enabled listener automatically on its next schedule.
            }
        } else {
            MediaStateRepository.clear()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun configureWindow() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun openNotificationAccessSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                this,
                R.string.notification_settings_unavailable,
                Toast.LENGTH_LONG,
            ).show()
        }
    }
}
