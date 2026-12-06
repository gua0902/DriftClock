package com.antigravity.driftclock

import com.antigravity.driftclock.media.MediaUiState
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaPositionTest {
    @Test
    fun `playing position advances from its last update point`() {
        val state = MediaUiState(
            isAvailable = true,
            isPlaying = true,
            durationMs = 240_000L,
            positionMs = 10_000L,
            positionUpdatedAtElapsedMs = 1_000L,
            playbackSpeed = 1f,
        )

        assertEquals(15_000L, state.positionAt(6_000L))
        assertEquals(0.0625f, state.progressAt(6_000L), 0.0001f)
    }

    @Test
    fun `paused position stays frozen`() {
        val state = MediaUiState(
            isAvailable = true,
            isPlaying = false,
            durationMs = 240_000L,
            positionMs = 25_000L,
            positionUpdatedAtElapsedMs = 1_000L,
        )

        assertEquals(25_000L, state.positionAt(60_000L))
    }

    @Test
    fun `position does not exceed the track duration`() {
        val state = MediaUiState(
            isAvailable = true,
            isPlaying = true,
            durationMs = 10_000L,
            positionMs = 9_000L,
            positionUpdatedAtElapsedMs = 1_000L,
            playbackSpeed = 2f,
        )

        assertEquals(10_000L, state.positionAt(10_000L))
        assertEquals(1f, state.progressAt(10_000L), 0f)
    }

    @Test
    fun `streams without duration report zero progress`() {
        val state = MediaUiState(isAvailable = true, isPlaying = true)

        assertEquals(0f, state.progressAt(999_999L), 0f)
    }
}
