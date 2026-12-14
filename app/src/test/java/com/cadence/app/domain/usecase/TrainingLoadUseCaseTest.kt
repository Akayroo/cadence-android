package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SessionStatus
import com.cadence.app.domain.model.DailyCheckIn
import com.cadence.app.domain.model.WorkoutSession
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingLoadUseCaseTest {

    private val useCase = TrainingLoadUseCase()

    private fun makeSession(
        date: LocalDate,
        durationMin: Long = 60,
        rpe: Double = 7.0,
    ): WorkoutSession {
        val start = Instant.parse("2026-12-01T10:00:00Z")
        return WorkoutSession(
            id = "s-${date}-${durationMin}",
            name = "Séance",
            date = date,
            startedAt = start,
            endedAt = start.plusSeconds(durationMin * 60),
            status = SessionStatus.COMPLETED,
            sessionRpe = rpe,
            updatedAt = start,
        )
    }

    @Test
    fun `returns insufficient data when fewer than 4 sessions`() {
        val today = LocalDate.of(2026, 12, 14)
        val result = useCase(
            sessions = listOf(makeSession(today), makeSession(today.minusDays(2))),
            latestCheckIn = null,
            referenceDate = today,
        )
        assertEquals(TrainingLoadStatus.INSUFFICIENT_DATA, result.status)
        assertNull(result.acwr)
    }

    @Test
    fun `detects optimal acwr when weekly load matches 4-week average`() {
        val today = LocalDate.of(2026, 12, 14)
        val sessions = listOf(
            // Week 1 (current)
            makeSession(today, 60, 7.0),
            makeSession(today.minusDays(3), 60, 7.0),
            // Week 2
            makeSession(today.minusDays(8), 60, 7.0),
            makeSession(today.minusDays(11), 60, 7.0),
            // Week 3
            makeSession(today.minusDays(15), 60, 7.0),
            makeSession(today.minusDays(18), 60, 7.0),
            // Week 4
            makeSession(today.minusDays(22), 60, 7.0),
            makeSession(today.minusDays(25), 60, 7.0),
        )
        val checkIn = DailyCheckIn(
            id = "c1",
            date = today,
            sleepHours = 8.0,
            energyLevel = 4,
            stressLevel = 2,
            sorenessLevel = 2,
            updatedAt = Instant.now(),
        )
        val result = useCase(sessions, checkIn, today)
        assertNotNull(result.acwr)
        assertEquals(1.0, result.acwr!!, 0.05)
        assertEquals(TrainingLoadStatus.OPTIMAL, result.status)
        assertTrue(result.readinessScore >= 75)
    }

    @Test
    fun `detects high fatigue when acute load spikes sharply`() {
        val today = LocalDate.of(2026, 12, 14)
        val sessions = listOf(
            // Heavy acute spike in last 7 days
            makeSession(today, 90, 9.0),
            makeSession(today.minusDays(1), 90, 9.0),
            makeSession(today.minusDays(2), 90, 9.0),
            makeSession(today.minusDays(4), 90, 9.0),
            // Light baseline earlier
            makeSession(today.minusDays(14), 30, 5.0),
            makeSession(today.minusDays(21), 30, 5.0),
        )
        val result = useCase(sessions, null, today)
        assertEquals(TrainingLoadStatus.HIGH_FATIGUE, result.status)
        assertTrue((result.acwr ?: 0.0) > 1.35)
    }
}
