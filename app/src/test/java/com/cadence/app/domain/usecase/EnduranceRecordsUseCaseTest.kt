package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.SetLog
import com.cadence.app.domain.model.WorkoutSession
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class EnduranceRecordsUseCaseTest {

    private val useCase = EnduranceRecordsUseCase()

    private fun runSession(
        id: String,
        date: LocalDate,
        distanceMeters: Double,
        durationSeconds: Int,
    ): WorkoutSession {
        val start = Instant.parse("2026-12-15T08:00:00Z")
        return WorkoutSession(
            id = id,
            name = "Course",
            date = date,
            startedAt = start,
            endedAt = start.plusSeconds(durationSeconds.toLong()),
            sessionType = SessionType.RUNNING,
            status = SessionStatus.COMPLETED,
            updatedAt = start,
            exerciseLogs = listOf(
                ExerciseLog(
                    id = "log-$id",
                    workoutSessionId = id,
                    exerciseId = "run-1",
                    orderIndex = 0,
                    sets = listOf(
                        SetLog(
                            id = "set-$id",
                            exerciseLogId = "log-$id",
                            setNumber = 1,
                            setType = SetType.NORMAL,
                            distanceMeters = distanceMeters,
                            durationSeconds = durationSeconds,
                            isCompleted = true,
                        ),
                    ),
                ),
            ),
        )
    }

    @Test
    fun `returns zero summary when no distance sessions exist`() {
        val today = LocalDate.of(2026, 12, 20)
        val result = useCase(emptyList(), today)
        assertEquals(0, result.cardioSessionsCount)
        assertEquals(0.0, result.totalDistanceKm30d, 0.01)
        assertNull(result.longestDistanceKm)
        assertNull(result.best5kSeconds)
    }

    @Test
    fun `computes distance 30d, longest run, best pace, 5k and 10k estimates`() {
        val today = LocalDate.of(2026, 12, 20)
        val sessions = listOf(
            runSession("r1", today.minusDays(2), 5000.0, 1500),     // 5:00/km
            runSession("r2", today.minusDays(10), 10000.0, 3300),   // 5:30/km
            runSession("r3", today.minusDays(45), 12000.0, 4200),   // older than 30d, 5:50/km
        )

        val result = useCase(sessions, today)
        assertEquals(3, result.cardioSessionsCount)
        assertEquals(15.0, result.totalDistanceKm30d, 0.05)
        assertEquals(12.0, result.longestDistanceKm ?: 0.0, 0.05)
        assertEquals(300, result.bestPaceSecPerKm)
        assertNotNull(result.best5kSeconds)
        assertEquals(1500, result.best5kSeconds)
        assertEquals(3300, result.best10kSeconds)
    }
}
