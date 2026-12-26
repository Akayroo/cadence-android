package com.cadence.app.domain.usecase

import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.OneRmFormula
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.SetLog
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OneRmCalculatorTest {

    private val calculator = OneRmCalculator(EffectiveWeightCalculator())

    @Test
    fun `returns null on non-positive inputs and exact weight on 1 rep`() {
        assertNull(calculator.estimate1Rm(0.0, 5))
        assertNull(calculator.estimate1Rm(100.0, 0))
        assertEquals(120.0, calculator.estimate1Rm(120.0, 1)!!, 1e-6)
        assertEquals(120.0, calculator.estimate1Rm(120.0, 1, OneRmFormula.BRZYCKI)!!, 1e-6)
    }

    @Test
    fun `computes Epley and Brzycki accurately and falls back cleanly above 12 reps`() {
        // 100kg x 10: Epley = 100 * (1 + 10/30) = 133.333...
        assertEquals(133.333333, calculator.estimate1Rm(100.0, 10, OneRmFormula.EPLEY)!!, 1e-4)

        // 100kg x 10: Brzycki = 100 * 36 / 27 = 133.333...
        assertEquals(133.333333, calculator.estimate1Rm(100.0, 10, OneRmFormula.BRZYCKI)!!, 1e-4)

        // Above 12 reps, Brzycki falls back to Epley cleanly instead of diverging
        assertEquals(
            calculator.estimate1Rm(100.0, 20, OneRmFormula.EPLEY)!!,
            calculator.estimate1Rm(100.0, 20, OneRmFormula.BRZYCKI)!!,
            1e-6,
        )
    }

    @Test
    fun `estimates 1rm for weighted and assisted bodyweight sets`() {
        val now = Instant.parse("2026-12-11T10:00:00Z")
        val weightedEx = Exercise(
            id = "pullup",
            name = "Tractions lestées",
            primaryMuscle = MuscleGroup.LATS,
            movementPattern = MovementPattern.VERTICAL_PULL,
            trackingType = ExerciseTrackingType.WEIGHTED_BODYWEIGHT,
            updatedAt = now,
        )
        val set = SetLog("s1", "el1", 1, reps = 6.0, weightKg = 20.0, bodyWeightSnapshotKg = 80.0, isCompleted = true)
        // Effective weight = 100kg, 6 reps Epley = 100 * 1.2 = 120kg
        assertEquals(120.0, calculator.estimateSet1Rm(weightedEx, set)!!, 1e-6)
    }

    @Test
    fun `supports half reps in 1rm estimation`() {
        // 100kg x 7.5: Epley = 100 * (1 + 7.5/30) = 125.0
        assertEquals(125.0, calculator.estimate1Rm(100.0, 7.5, OneRmFormula.EPLEY)!!, 1e-6)
        assertNull(calculator.estimate1Rm(100.0, 0.5, OneRmFormula.EPLEY))
    }
}
