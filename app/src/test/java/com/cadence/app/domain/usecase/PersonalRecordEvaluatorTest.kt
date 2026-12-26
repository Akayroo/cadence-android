package com.cadence.app.domain.usecase

import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.RecordType
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.SetLog
import com.cadence.app.domain.model.WorkoutSession
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class PersonalRecordEvaluatorTest {

    private val effectiveWeightCalculator = EffectiveWeightCalculator()
    private val evaluator = PersonalRecordEvaluator(
        effectiveWeightCalculator = effectiveWeightCalculator,
        oneRmCalculator = OneRmCalculator(effectiveWeightCalculator),
    )

    @Test
    fun `recalculation reflects session deletion without leaving stale PRs`() {
        val now = Instant.parse("2026-12-11T10:00:00Z")
        val squat = Exercise(
            id = "ex-squat",
            name = "Squat",
            primaryMuscle = MuscleGroup.QUADS,
            movementPattern = MovementPattern.SQUAT,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            updatedAt = now,
        )
        val exMap = mapOf("ex-squat" to squat)

        val s1 = WorkoutSession(
            id = "s1",
            name = "Legs 1",
            date = LocalDate.of(2026, 12, 1),
            startedAt = now,
            status = SessionStatus.COMPLETED,
            updatedAt = now,
            exerciseLogs = listOf(
                ExerciseLog(
                    id = "el1",
                    workoutSessionId = "s1",
                    exerciseId = "ex-squat",
                    orderIndex = 0,
                    sets = listOf(SetLog("set1", "el1", 1, reps = 5.0, weightKg = 100.0, isCompleted = true)),
                ),
            ),
        )
        val s2 = WorkoutSession(
            id = "s2",
            name = "Legs 2",
            date = LocalDate.of(2026, 12, 8),
            startedAt = now,
            status = SessionStatus.COMPLETED,
            updatedAt = now,
            exerciseLogs = listOf(
                ExerciseLog(
                    id = "el2",
                    workoutSessionId = "s2",
                    exerciseId = "ex-squat",
                    orderIndex = 0,
                    sets = listOf(SetLog("set2", "el2", 1, reps = 5.0, weightKg = 120.0, isCompleted = true)),
                ),
            ),
        )

        val withBoth = evaluator.evaluateAll(listOf(s1, s2), exMap)
            .associateBy { it.recordType }
        assertEquals(120.0, withBoth[RecordType.BEST_SET_WEIGHT]!!.value, 1e-6)

        // Delete s2 -> PR automatically drops back to s1's 100kg
        val afterDelete = evaluator.evaluateAll(listOf(s1), exMap)
            .associateBy { it.recordType }
        assertEquals(100.0, afterDelete[RecordType.BEST_SET_WEIGHT]!!.value, 1e-6)
    }
}
