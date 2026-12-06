package com.antigravity.driftclock.pomodoro

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PomodoroController(
    context: Context,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "drift_clock_pomodoro",
        Context.MODE_PRIVATE,
    )
    private var timer = loadTimer().advance(clock())
    private val _state = MutableStateFlow(toUiState(timer))
    val state: StateFlow<PomodoroUiState> = _state.asStateFlow()

    init {
        persistIfChanged()
    }

    fun tick() {
        val before = timer
        timer = timer.advance(clock())
        if (timer != before) {
            persistIfChanged()
        }
        publish()
    }

    fun toggle() {
        val now = clock()
        timer = timer.toggle(now)
        persistIfChanged()
        publish()
    }

    fun reset() {
        timer = timer.reset()
        persistIfChanged()
        publish()
    }

    private fun publish() {
        val next = toUiState(timer)
        if (_state.value != next) _state.value = next
    }

    private fun toUiState(timer: PomodoroTimer): PomodoroUiState {
        val now = clock()
        return PomodoroUiState(
            phase = timer.phase,
            running = timer.running,
            progress = timer.progress(now),
        )
    }

    private fun persistIfChanged() {
        preferences.edit()
            .putString(KEY_PHASE, timer.phase.name)
            .putBoolean(KEY_RUNNING, timer.running)
            .putLong(KEY_ANCHOR, timer.anchorEpochMs)
            .putLong(KEY_ACCUMULATED, timer.accumulatedMs)
            .apply()
    }

    private fun loadTimer(): PomodoroTimer {
        val phase = runCatching {
            PomodoroPhase.valueOf(
                preferences.getString(KEY_PHASE, PomodoroPhase.IDLE.name)
                    ?: PomodoroPhase.IDLE.name,
            )
        }.getOrDefault(PomodoroPhase.IDLE)
        return PomodoroTimer(
            phase = phase,
            running = preferences.getBoolean(KEY_RUNNING, false),
            anchorEpochMs = preferences.getLong(KEY_ANCHOR, 0L),
            accumulatedMs = preferences.getLong(KEY_ACCUMULATED, 0L),
        )
    }

    private companion object {
        const val KEY_PHASE = "phase"
        const val KEY_RUNNING = "running"
        const val KEY_ANCHOR = "anchor_epoch_ms"
        const val KEY_ACCUMULATED = "accumulated_ms"
    }
}
