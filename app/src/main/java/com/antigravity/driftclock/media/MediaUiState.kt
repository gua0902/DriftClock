package com.antigravity.driftclock.media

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
)

/** In-process bridge between the system-bound listener and the Compose activity. */
object MediaStateRepository {
    private val _state = MutableStateFlow(MediaUiState())
    val state: StateFlow<MediaUiState> = _state.asStateFlow()

    private var transportControls: MediaController.TransportControls? = null

    fun publish(state: MediaUiState, controls: MediaController.TransportControls?) {
        transportControls = controls
        _state.value = state
    }

    fun clear() {
        transportControls = null
        _state.value = MediaUiState()
    }

    fun updateArtwork(artwork: Bitmap) {
        val current = _state.value
        _state.value = current.copy(
            artwork = artwork,
            artworkWidth = artwork.width,
            artworkHeight = artwork.height,
        )
    }

    fun togglePlayback() {
        val controls = transportControls ?: return
        try {
            if (_state.value.isPlaying) controls.pause() else controls.play()
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "The media app rejected a playback command", error)
        }
    }
}
