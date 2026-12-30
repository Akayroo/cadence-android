package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.SetLog
import com.cadence.app.domain.model.WorkoutSession
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class CardioMetricsCalculatorTest {

    private val calorieEstimator = CalorieBurnEstimator()

    @Test
    fun `derives distance from duration and speed`() {
        val set = SetLog(
            id = "s1",
            exerciseLogId = "log",
            setNumber = 1,
            durationSeconds = 1800,
            avgSpeedKmh = 5.0,
        )
        val updated = CardioMetricsCalculator.deriveMissingMetrics(set, CardioField.SPEED)
        assertEquals(2500.0, updated.distanceMeters!!, 0.5)
    }

    @Test
    fun `derives average speed from duration and distance`() {
        val set = SetLog(
            id = "s1",
            exerciseLogId = "log",
            setNumber = 1,
            durationSeconds = 1800,
            distanceMeters = 3000.0,
        )
        val updated = CardioMetricsCalculator.deriveMissingMetrics(set, CardioField.DISTANCE)
        assertEquals(6.0, updated.avgSpeedKmh!!, 0.05)
    }

    @Test
    fun `uses machine calories in session calorie estimation`() {
        val session = WorkoutSession(
            id = "ws1",
            name = "Marche inclinée",
            date = LocalDate.of(2026, 12, 30),
            startedAt = Instant.EPOCH,
            endedAt = Instant.EPOCH.plusSeconds(1800),
            sessionType = SessionType.ENDURANCE,
            status = SessionStatus.COMPLETED,
            updatedAt = Instant.EPOCH,
            exerciseLogs = listOf(
                ExerciseLog(
                    id = "log1",
                    workoutSessionId = "ws1",
                    exerciseId = "ex-walk",
                    orderIndex = 0,
                    sets = listOf(
                        SetLog(
                            id = "s1",
                            exerciseLogId = "log1",
                            setNumber = 1,
                            durationSeconds = 1800,
                            inclinePercent = 12.0,
                            avgSpeedKmh = 4.8,
                            machineCalories = 340,
                            isCompleted = true,
                        ),
                    ),
                ),
            ),
        )

        assertEquals(340, calorieEstimator.estimateKcal(session, 75.0))
    }
}
