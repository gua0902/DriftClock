package com.antigravity.driftclock

import com.antigravity.driftclock.pomodoro.PomodoroPhase
import com.antigravity.driftclock.pomodoro.PomodoroTimer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PomodoroTimerTest {
    @Test
    fun `idle timer has no liquid progress`() {
        assertNull(PomodoroTimer().progress(1_000L))
    }

    @Test
    fun `long press starts focus and progress fills downward`() {
        val timer = PomodoroTimer().toggle(1_000L)
        val quarter = PomodoroTimer.FOCUS_DURATION_MS / 4

        assertEquals(PomodoroPhase.FOCUS, timer.phase)
        assertTrue(timer.running)
        assertEquals(0.25f, timer.progress(1_000L + quarter)!!, 0.001f)
    }

    @Test
    fun `focus transitions into break and then idle`() {
        val focus = PomodoroTimer().toggle(0L)
        val breakTimer = focus.advance(PomodoroTimer.FOCUS_DURATION_MS)
        assertEquals(PomodoroPhase.BREAK, breakTimer.phase)
        assertEquals(1f, breakTimer.progress(PomodoroTimer.FOCUS_DURATION_MS)!!, 0.001f)

        val idle = breakTimer.advance(
            PomodoroTimer.FOCUS_DURATION_MS + PomodoroTimer.BREAK_DURATION_MS,
        )
        assertEquals(PomodoroPhase.IDLE, idle.phase)
        assertNull(idle.progress(0L))
    }

    @Test
    fun `pause freezes progress until toggled again`() {
        val started = PomodoroTimer().toggle(0L)
        val paused = started.toggle(60_000L)

        assertEquals(1f / 25f, paused.progress(9_999_999L)!!, 0.001f)
        val resumed = paused.toggle(9_999_999L)
        assertTrue(resumed.progress(10_059_999L)!! > 0f)
    }
}
