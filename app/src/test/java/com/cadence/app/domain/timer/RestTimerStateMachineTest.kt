package com.cadence.app.domain.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RestTimerStateMachineTest {

    private val machine = RestTimerStateMachine()

    @Test
    fun `start, tick and completion follow monotonic clock`() {
        val started = machine.start(nowElapsedMs = 1_000L, durationSeconds = 90, exerciseName = "Squat")
        assertTrue(started is RestTimerState.Running)
        assertEquals(90, (started as RestTimerState.Running).remainingSeconds)

        val after30s = machine.tick(started, nowElapsedMs = 31_000L) as RestTimerState.Running
        assertEquals(60, after30s.remainingSeconds)

        val expired = machine.tick(after30s, nowElapsedMs = 91_000L)
        assertEquals(RestTimerState.Idle, expired)
    }

    @Test
    fun `addSeconds extends and clamps to idle when negative past zero`() {
        val started = machine.start(nowElapsedMs = 1_000L, durationSeconds = 60, exerciseName = "Bench")
        val extended = machine.addSeconds(started, nowElapsedMs = 11_000L, deltaSeconds = 30) as RestTimerState.Running
        assertEquals(80, extended.remainingSeconds)

        val cleared = machine.addSeconds(extended, nowElapsedMs = 11_000L, deltaSeconds = -120)
        assertEquals(RestTimerState.Idle, cleared)
    }
}
