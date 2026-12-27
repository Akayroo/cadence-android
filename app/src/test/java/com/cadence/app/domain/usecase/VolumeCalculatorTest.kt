package com.cadence.app.domain.usecase

import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.SecondaryMuscle
import com.cadence.app.domain.model.SetLog
import com.cadence.app.domain.model.WorkoutSession
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeCalculatorTest {

    private val calculator = VolumeCalculator(EffectiveWeightCalculator())
    private val now = Instant.parse("2026-12-11T10:00:00Z")

    @Test
    fun `computes weighted muscle volume with primary 1_0, secondary 0_5 and excludes warmups`() {
        val dbBench = Exercise(
            id = "ex-1",
            name = "Développé couché haltères",
            primaryMuscle = MuscleGroup.CHEST,
            secondaryMuscles = listOf(
                SecondaryMuscle(MuscleGroup.TRICEPS, 0.5),
                SecondaryMuscle(MuscleGroup.FRONT_DELTS, 0.5),
            ),
            movementPattern = MovementPattern.HORIZONTAL_PUSH,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            weightEntryMode = WeightEntryMode.PER_DUMBBELL_BILATERAL,
            updatedAt = now,
        )

        val session = WorkoutSession(
            id = "s-1",
            name = "Push",
            date = LocalDate.of(2026, 12, 11),
            startedAt = now,
            status = SessionStatus.COMPLETED,
            updatedAt = now,
            exerciseLogs = listOf(
                ExerciseLog(
                    id = "el-1",
                    workoutSessionId = "s-1",
                    exerciseId = "ex-1",
                    orderIndex = 0,
                    sets = listOf(
                        SetLog("s1", "el-1", 1, SetType.WARMUP, reps = 12.0, weightKg = 15.0, isCompleted = true),
                        SetLog("s2", "el-1", 2, SetType.NORMAL, reps = 10.0, weightKg = 25.0, isCompleted = true),
                        SetLog("s3", "el-1", 3, SetType.NORMAL, reps = 10.0, weightKg = 25.0, isCompleted = true),
                        SetLog("s4", "el-1", 4, SetType.NORMAL, reps = 10.0, weightKg = 25.0, isCompleted = false),
                    ),
                ),
            ),
        )

        val exMap = mapOf("ex-1" to dbBench)
        // Only 2 completed normal sets: tonnage = 2 * (25*2*10) = 1000kg
        assertEquals(1000.0, calculator.sessionTonnageKg(session, exMap), 1e-6)
        assertEquals(2, calculator.completedEffectiveSets(session))

        val muscleVol = calculator.muscleGroupVolume(listOf(session), exMap)
        assertEquals(2.0, muscleVol[MuscleGroup.CHEST]!!, 1e-6)
        assertEquals(1.0, muscleVol[MuscleGroup.TRICEPS]!!, 1e-6)
        assertEquals(1.0, muscleVol[MuscleGroup.FRONT_DELTS]!!, 1e-6)
    }

    @Test
    fun `sessionMuscleVolume works on in-progress sessions and ignores skipped logs`() {
        val curl = Exercise(
            id = "ex-curl",
            name = "Curl",
            primaryMuscle = MuscleGroup.BICEPS,
            secondaryMuscles = listOf(SecondaryMuscle(MuscleGroup.FOREARMS, 0.5)),
            movementPattern = MovementPattern.ISOLATION,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            updatedAt = now,
        )
        val bench = Exercise(
            id = "ex-bench",
            name = "Bench",
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.HORIZONTAL_PUSH,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            updatedAt = now,
        )
        val session = WorkoutSession(
            id = "live-1",
            name = "Séance en cours",
            date = LocalDate.of(2026, 12, 27),
            startedAt = now,
            status = SessionStatus.IN_PROGRESS,
            updatedAt = now,
            exerciseLogs = listOf(
                ExerciseLog(
                    id = "el-1",
                    workoutSessionId = "live-1",
                    exerciseId = "ex-curl",
                    orderIndex = 0,
                    sets = listOf(
                        SetLog("s1", "el-1", 1, SetType.WARMUP, reps = 12.0, weightKg = 8.0, isCompleted = true),
                        SetLog("s2", "el-1", 2, SetType.NORMAL, reps = 10.0, weightKg = 14.0, isCompleted = true),
                        SetLog("s3", "el-1", 3, SetType.NORMAL, reps = 10.0, weightKg = 14.0, isCompleted = true),
                        SetLog("s4", "el-1", 4, SetType.NORMAL, reps = 10.0, weightKg = 14.0, isCompleted = false),
                    ),
                ),
                ExerciseLog(
                    id = "el-2",
                    workoutSessionId = "live-1",
                    exerciseId = "ex-bench",
                    orderIndex = 1,
                    isSkipped = true,
                    sets = listOf(
                        SetLog("s5", "el-2", 1, SetType.NORMAL, reps = 8.0, weightKg = 80.0, isCompleted = true),
                    ),
                ),
            ),
        )

        val liveVol = calculator.sessionMuscleVolume(session, mapOf("ex-curl" to curl, "ex-bench" to bench))
        assertEquals(2.0, liveVol[MuscleGroup.BICEPS]!!, 1e-6)
        assertEquals(1.0, liveVol[MuscleGroup.FOREARMS]!!, 1e-6)
        assertEquals(null, liveVol[MuscleGroup.CHEST])
    }
}
