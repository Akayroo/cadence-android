package com.cadence.app.domain.usecase

import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.PulleyRatio
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.SetLog
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class EffectiveWeightCalculatorTest {

    private val calculator = EffectiveWeightCalculator()
    private val now = Instant.parse("2026-12-11T10:00:00Z")

    private fun baseExercise(
        trackingType: ExerciseTrackingType,
        weightEntryMode: WeightEntryMode = WeightEntryMode.TOTAL_LOAD,
    ) = Exercise(
        id = "ex",
        name = "Test",
        primaryMuscle = MuscleGroup.CHEST,
        movementPattern = MovementPattern.HORIZONTAL_PUSH,
        trackingType = trackingType,
        weightEntryMode = weightEntryMode,
        updatedAt = now,
    )

    @Test
    fun `dumbbell bilateral doubles tonnage`() {
        val ex = baseExercise(ExerciseTrackingType.WEIGHT_REPS, WeightEntryMode.PER_DUMBBELL_BILATERAL)
        val set = SetLog("s1", "el1", 1, reps = 10.0, weightKg = 25.0, isCompleted = true)
        assertEquals(25.0, calculator.effectiveWeightKg(ex, set)!!, 1e-6)
        assertEquals(500.0, calculator.setTonnageKg(ex, set), 1e-6)
    }

    @Test
    fun `unilateral split sides and half reps compute exact tonnage`() {
        val ex = baseExercise(ExerciseTrackingType.WEIGHT_REPS, WeightEntryMode.UNILATERAL_PER_SIDE)
        val symmetric = SetLog("s1", "el1", 1, reps = 12.0, weightKg = 14.0, isCompleted = true)
        assertEquals(336.0, calculator.setTonnageKg(ex, symmetric), 1e-6)

        val asymmetric = SetLog(
            id = "s2",
            exerciseLogId = "el1",
            setNumber = 2,
            reps = 10.5,
            repsRight = 12.0,
            weightKg = 14.0,
            isCompleted = true,
        )
        assertEquals(315.0, calculator.setTonnageKg(ex, asymmetric), 1e-6)
    }

    @Test
    fun `double pulley 2 to 1 halves effective weight and tonnage`() {
        val ex = baseExercise(ExerciseTrackingType.WEIGHT_REPS)
        val set = SetLog("s1", "el1", 1, reps = 10.0, weightKg = 40.0, isCompleted = true)
        assertEquals(20.0, calculator.effectiveWeightKg(ex, set, pulleyRatio = PulleyRatio.DOUBLE_2_TO_1)!!, 1e-6)
        assertEquals(200.0, calculator.setTonnageKg(ex, set, pulleyRatio = PulleyRatio.DOUBLE_2_TO_1), 1e-6)
        assertEquals(40.0, calculator.effectiveWeightKg(ex, set, pulleyRatio = PulleyRatio.SINGLE_1_TO_1)!!, 1e-6)
    }

    @Test
    fun `weighted and assisted bodyweight compute effective load accurately`() {
        val weightedEx = baseExercise(ExerciseTrackingType.WEIGHTED_BODYWEIGHT)
        val weightedSet = SetLog("s1", "el1", 1, reps = 8.0, weightKg = 15.0, bodyWeightSnapshotKg = 75.0, isCompleted = true)
        assertEquals(90.0, calculator.effectiveWeightKg(weightedEx, weightedSet)!!, 1e-6)
        assertEquals(720.0, calculator.setTonnageKg(weightedEx, weightedSet), 1e-6)

        val assistedEx = baseExercise(ExerciseTrackingType.ASSISTED_BODYWEIGHT)
        val assistedSet = SetLog("s2", "el1", 1, reps = 10.0, weightKg = 25.0, bodyWeightSnapshotKg = 75.0, isCompleted = true)
        assertEquals(50.0, calculator.effectiveWeightKg(assistedEx, assistedSet)!!, 1e-6)

        val overAssisted = SetLog("s3", "el1", 1, reps = 10.0, weightKg = 100.0, bodyWeightSnapshotKg = 75.0, isCompleted = true)
        assertEquals(0.0, calculator.effectiveWeightKg(assistedEx, overAssisted)!!, 1e-6)
    }

    @Test
    fun `warmup and uncompleted sets contribute zero tonnage`() {
        val ex = baseExercise(ExerciseTrackingType.WEIGHT_REPS)
        val warmup = SetLog("s1", "el1", 1, setType = SetType.WARMUP, reps = 10.0, weightKg = 60.0, isCompleted = true)
        val incomplete = SetLog("s2", "el1", 2, setType = SetType.NORMAL, reps = 10.0, weightKg = 80.0, isCompleted = false)
        assertEquals(0.0, calculator.setTonnageKg(ex, warmup), 1e-6)
        assertEquals(0.0, calculator.setTonnageKg(ex, incomplete), 1e-6)
    }
}
