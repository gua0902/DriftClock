package com.antigravity.driftclock.media

import android.graphics.Bitmap
import android.media.session.MediaController
import android.os.SystemClock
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
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val positionUpdatedAtElapsedMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val canSeek: Boolean = false,
) {
    fun positionAt(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
        if (durationMs <= 0L) return 0L
        val base = positionMs.coerceIn(0L, durationMs)
        if (!isPlaying) return base
        val elapsed = (nowElapsedMs - positionUpdatedAtElapsedMs).coerceAtLeast(0L)
        return (base + elapsed * playbackSpeed.coerceAtLeast(0f)).toLong()
            .coerceIn(0L, durationMs)
    }

    fun progressAt(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Float {
        if (durationMs <= 0L) return 0f
        return (positionAt(nowElapsedMs).toDouble() / durationMs).toFloat().coerceIn(0f, 1f)
    }
}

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

    fun seekToFraction(fraction: Float) {
        val current = _state.value
        if (!current.canSeek || current.durationMs <= 0L) return
        val target = (current.durationMs * fraction.coerceIn(0f, 1f)).toLong()
        seekTo(target)
    }

    fun seekTo(positionMs: Long) {
        val current = _state.value
        if (!current.canSeek || current.durationMs <= 0L) return
        val target = positionMs.coerceIn(0L, current.durationMs)
        val controls = transportControls ?: return
        try {
            controls.seekTo(target)
            _state.value = current.copy(
                positionMs = target,
                positionUpdatedAtElapsedMs = SystemClock.elapsedRealtime(),
            )
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "The media app rejected a seek request", error)
        }
    }
}
