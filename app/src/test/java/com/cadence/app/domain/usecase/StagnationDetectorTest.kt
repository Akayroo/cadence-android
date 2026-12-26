package com.cadence.app.domain.usecase

import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.SetLog
import com.cadence.app.domain.model.WorkoutSession
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StagnationDetectorTest {

    private val effectiveWeightCalculator = EffectiveWeightCalculator()
    private val detector = StagnationDetector(
        effectiveWeightCalculator = effectiveWeightCalculator,
        oneRmCalculator = OneRmCalculator(effectiveWeightCalculator),
    )

    private val now = Instant.parse("2026-12-11T10:00:00Z")
    private val bench = Exercise(
        id = "ex-bench",
        name = "Développé couché",
        primaryMuscle = MuscleGroup.CHEST,
        movementPattern = MovementPattern.HORIZONTAL_PUSH,
        trackingType = ExerciseTrackingType.WEIGHT_REPS,
        updatedAt = now,
    )
    private val exMap = mapOf("ex-bench" to bench)

    private fun sessionOn(
        id: String,
        date: LocalDate,
        weightKg: Double,
        reps: Int,
        rir: Int?,
        isDeload: Boolean = false,
    ) = WorkoutSession(
        id = id,
        name = "Push",
        date = date,
        startedAt = now,
        status = SessionStatus.COMPLETED,
        isDeload = isDeload,
        updatedAt = now,
        exerciseLogs = listOf(
            ExerciseLog(
                id = "el-$id",
                workoutSessionId = id,
                exerciseId = "ex-bench",
                orderIndex = 0,
                sets = listOf(
                    SetLog("s-$id", "el-$id", 1, reps = reps.toDouble(), weightKg = weightKg, rir = rir, isCompleted = true),
                ),
            ),
        ),
    )

    @Test
    fun `detects stagnation when e1RM and volume plateau across 3 consecutive sessions`() {
        val ref = LocalDate.of(2026, 12, 11)
        val sessions = listOf(
            sessionOn("1", ref.minusDays(14), 80.0, 8, rir = 1),
            sessionOn("2", ref.minusDays(7), 80.0, 8, rir = 1),
            sessionOn("3", ref, 80.0, 8, rir = 1),
        )
        val alerts = detector.detectAll(sessions, exMap, ref)
        assertEquals(1, alerts.size)
        assertEquals("ex-bench", alerts.single().exerciseId)
    }

    @Test
    fun `does not flag stagnation when RIR improved significantly or session was deload`() {
        val ref = LocalDate.of(2026, 12, 11)
        // Same 80x8, but RIR went from 0 to 3 -> genuine progress, no stagnation
        val rirImproved = listOf(
            sessionOn("1", ref.minusDays(14), 80.0, 8, rir = 0),
            sessionOn("2", ref.minusDays(7), 80.0, 8, rir = 1),
            sessionOn("3", ref, 80.0, 8, rir = 3),
        )
        assertTrue(detector.detectAll(rirImproved, exMap, ref).isEmpty())

        // 3rd session is deload -> only 2 non-deload sessions -> no stagnation
        val withDeload = listOf(
            sessionOn("1", ref.minusDays(14), 80.0, 8, rir = 1),
            sessionOn("2", ref.minusDays(7), 80.0, 8, rir = 1),
            sessionOn("3", ref, 60.0, 8, rir = 4, isDeload = true),
        )
        assertTrue(detector.detectAll(withDeload, exMap, ref).isEmpty())
    }
}
