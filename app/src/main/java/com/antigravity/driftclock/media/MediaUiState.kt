package com.antigravity.driftclock.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.session.MediaController
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaUiState(
    val isAvailable: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String? = null,
    val artist: String? = null,
    val artwork: Bitmap? = null,
    val artworkWidth: Int = 0,
    val artworkHeight: Int = 0,
    val artworkKey: String? = null,
    val trackKey: String? = null,
    val dominantColorArgb: Int? = null,
    val canSkipNext: Boolean = false,
    val canSkipPrevious: Boolean = false,
)

/** In-process bridge between the system-bound listener and the Compose activity. */
object MediaStateRepository {
    private val _state = MutableStateFlow(MediaUiState())
    val state: StateFlow<MediaUiState> = _state.asStateFlow()

    @Volatile
    private var controller: MediaController? = null

    fun publish(state: MediaUiState, controller: MediaController?) {
        this.controller = controller
        _state.value = state
    }

    fun clear() {
        controller = null
        _state.value = MediaUiState()
    }

    fun updateArtwork(
        artwork: Bitmap,
        artworkKey: String?,
        dominantColorArgb: Int?,
    ) {
        val current = _state.value
        _state.value = current.copy(
            artwork = artwork,
            artworkWidth = artwork.width,
            artworkHeight = artwork.height,
            artworkKey = artworkKey,
            dominantColorArgb = dominantColorArgb,
        )
    }

    fun togglePlayback() {
        try {
            val controls = controller?.transportControls ?: return
            if (_state.value.isPlaying) controls.pause() else controls.play()
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "The media app rejected a playback command", error)
        }
    }

    fun skipToNext() {
        try {
            controller?.transportControls?.skipToNext()
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "The media app rejected skip-to-next", error)
        }
    }

    fun skipToPrevious() {
        try {
            controller?.transportControls?.skipToPrevious()
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "The media app rejected skip-to-previous", error)
        }
    }

    fun openSessionActivity(context: Context): Boolean {
        val activeController = controller ?: return false
        try {
            val sessionIntent = activeController.sessionActivity
            if (sessionIntent != null) {
                sessionIntent.send()
                return true
            }
        } catch (error: Exception) {
            Log.w("DriftClockMedia", "Could not open the session activity", error)
        }
        return try {
            val launchIntent = context.packageManager
                .getLaunchIntentForPackage(activeController.packageName)
                ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        } catch (error: Exception) {
            Log.w("DriftClockMedia", "Could not launch the source media app", error)
            false
        }
    }
}
