package com.antigravity.driftclock.pomodoro

enum class PomodoroPhase { IDLE, FOCUS, BREAK }

data class PomodoroTimer(
    val phase: PomodoroPhase = PomodoroPhase.IDLE,
    val running: Boolean = false,
    val anchorEpochMs: Long = 0L,
    val accumulatedMs: Long = 0L,
) {
    fun advance(nowMs: Long): PomodoroTimer {
        var result = this
        var guard = 0
        while (result.running && result.phase != PomodoroPhase.IDLE && guard++ < 6) {
            val duration = durationMs(result.phase)
            val elapsed = result.elapsedMs(nowMs)
            if (elapsed < duration) break
            val overflow = elapsed - duration
            result = when (result.phase) {
                PomodoroPhase.FOCUS -> result.copy(
                    phase = PomodoroPhase.BREAK,
                    accumulatedMs = 0L,
                    anchorEpochMs = nowMs - overflow,
                    running = true,
                )
                PomodoroPhase.BREAK -> result.copy(
                    phase = PomodoroPhase.IDLE,
                    running = false,
                    anchorEpochMs = 0L,
                    accumulatedMs = 0L,
                )
                PomodoroPhase.IDLE -> result
            }
        }
        return result
    }

    fun toggle(nowMs: Long): PomodoroTimer {
        val current = advance(nowMs)
        return when {
            current.phase == PomodoroPhase.IDLE -> current.copy(
                phase = PomodoroPhase.FOCUS,
                running = true,
                anchorEpochMs = nowMs,
                accumulatedMs = 0L,
            )
            current.running -> current.copy(
                running = false,
                accumulatedMs = current.elapsedMs(nowMs).coerceAtMost(durationMs(current.phase)),
                anchorEpochMs = nowMs,
            )
            else -> current.copy(
                running = true,
                anchorEpochMs = nowMs,
            )
        }
    }

    fun reset(): PomodoroTimer = PomodoroTimer()

    fun progress(nowMs: Long): Float? {
        if (phase == PomodoroPhase.IDLE) return null
        val duration = durationMs(phase).toFloat()
        val elapsed = elapsedMs(nowMs).coerceIn(0L, duration.toLong())
        return when (phase) {
            PomodoroPhase.FOCUS -> elapsed / duration
            PomodoroPhase.BREAK -> 1f - (elapsed / duration)
            PomodoroPhase.IDLE -> null
        }
    }

    private fun elapsedMs(nowMs: Long): Long =
        accumulatedMs + if (running) {
            (nowMs - anchorEpochMs).coerceAtLeast(0L)
        } else {
            0L
        }

    companion object {
        const val FOCUS_DURATION_MS = 25L * 60L * 1_000L
        const val BREAK_DURATION_MS = 5L * 60L * 1_000L

        fun durationMs(phase: PomodoroPhase): Long = when (phase) {
            PomodoroPhase.FOCUS -> FOCUS_DURATION_MS
            PomodoroPhase.BREAK -> BREAK_DURATION_MS
            PomodoroPhase.IDLE -> 0L
        }
    }
}

data class PomodoroUiState(
    val phase: PomodoroPhase = PomodoroPhase.IDLE,
    val running: Boolean = false,
    val progress: Float? = null,
) {
    val active: Boolean get() = phase != PomodoroPhase.IDLE
}
