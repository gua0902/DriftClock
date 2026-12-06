package com.antigravity.driftclock

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.antigravity.driftclock.media.AlbumPaletteMatcher
import com.antigravity.driftclock.media.MediaStateRepository
import com.antigravity.driftclock.media.MusicNotificationListener
import com.antigravity.driftclock.pomodoro.PomodoroController
import com.antigravity.driftclock.ui.DriftClockScreen
import com.antigravity.driftclock.ui.theme.ClockPalettes
import com.antigravity.driftclock.ui.theme.DriftClockTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var preferences: ClockPreferences
    private lateinit var pomodoroController: PomodoroController
    private val notificationAccessGranted = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = ClockPreferences(this)
        pomodoroController = PomodoroController(this)
        configureWindow()

        setContent {
            var manualPaletteId by remember { mutableStateOf(preferences.paletteId) }
            var lockedTrackKey by remember { mutableStateOf(preferences.lockedTrackKey) }
            val mediaState by MediaStateRepository.state.collectAsStateWithLifecycle()
            val pomodoroState by pomodoroController.state.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current
            LaunchedEffect(lifecycleOwner) {
                lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) {
                        pomodoroController.tick()
                        delay(1_000L)
                    }
                }
            }
            val autoPalette = remember(mediaState.trackKey, mediaState.dominantColorArgb) {
                mediaState.dominantColorArgb?.let { dominant ->
                    AlbumPaletteMatcher.match(dominant, ClockPalettes.presets)
                }
            }
            LaunchedEffect(mediaState.trackKey) {
                val currentTrack = mediaState.trackKey
                if (currentTrack != null &&
                    lockedTrackKey != null &&
                    lockedTrackKey != currentTrack
                ) {
                    lockedTrackKey = null
                    preferences.lockedTrackKey = null
                }
            }
            val manualPalette = ClockPalettes.byId(manualPaletteId)
            val palette = if (lockedTrackKey != null && lockedTrackKey == mediaState.trackKey) {
                manualPalette
            } else {
                autoPalette ?: manualPalette
            }

            DriftClockTheme(palette) {
                DriftClockScreen(
                    palette = palette,
                    mediaState = mediaState,
                    notificationAccessGranted = notificationAccessGranted.value,
                    onOpenNotificationAccess = ::openNotificationAccessSettings,
                    onNextPalette = {
                        val next = ClockPalettes.next(palette.id)
                        manualPaletteId = next.id
                        preferences.paletteId = next.id
                        lockedTrackKey = mediaState.trackKey
                        preferences.lockedTrackKey = mediaState.trackKey
                    },
                    onTogglePlayback = MediaStateRepository::togglePlayback,
                    onOpenPlayer = {
                        MediaStateRepository.openSessionActivity(this)
                    },
                    onSkipNext = MediaStateRepository::skipToNext,
                    onSkipPrevious = MediaStateRepository::skipToPrevious,
                    pomodoroState = pomodoroState,
                    onTogglePomodoro = pomodoroController::toggle,
                    onResetPomodoro = pomodoroController::reset,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::pomodoroController.isInitialized) pomodoroController.tick()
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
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
