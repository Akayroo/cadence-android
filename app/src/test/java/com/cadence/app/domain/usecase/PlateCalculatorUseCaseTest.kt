package com.cadence.app.domain.usecase

import com.cadence.app.core.model.EquipmentCategory
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseEquipmentRequirement
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateCalculatorUseCaseTest {

    private val useCase = PlateCalculatorUseCase()
    private val now = Instant.parse("2026-12-11T10:00:00Z")

    @Test
    fun `calculates standard 100kg olympic barbell breakdown`() {
        val result = useCase(targetWeightKg = 100.0, barbellWeightKg = 20.0)
        assertEquals(100.0, result.achievedWeightKg, 1e-6)
        assertEquals(0.0, result.remainderKg, 1e-6)
        assertEquals(listOf(PlateCount(20.0, 2)), result.platesPerSide)
    }

    @Test
    fun `returns empty plates when target is at or below barbell weight`() {
        val result = useCase(targetWeightKg = 15.0, barbellWeightKg = 20.0)
        assertTrue(result.platesPerSide.isEmpty())
        assertEquals(20.0, result.achievedWeightKg, 1e-6)
    }

    @Test
    fun `supports 15kg barbell and mixed plates`() {
        val result = useCase(targetWeightKg = 62.5, barbellWeightKg = 15.0)
        assertEquals(62.5, result.achievedWeightKg, 1e-6)
        assertEquals(0.0, result.remainderKg, 1e-6)
        assertEquals(
            listOf(
                PlateCount(20.0, 1),
                PlateCount(2.5, 1),
                PlateCount(1.25, 1),
            ),
            result.platesPerSide,
        )
    }

    @Test
    fun `reports remainder when target cannot be matched exactly with available plates`() {
        val result = useCase(targetWeightKg = 61.0, barbellWeightKg = 20.0)
        assertEquals(60.0, result.achievedWeightKg, 1e-6)
        assertEquals(1.0, result.remainderKg, 1e-6)
    }

    @Test
    fun `supportsPlateCalculator filters out cables dumbbells and pullup bars`() {
        val barEq = Equipment("eq-bar", "Barre olympique", EquipmentCategory.BARBELL, isAvailable = true, updatedAt = now)
        val cableEq = Equipment("eq-cable", "Poulie", EquipmentCategory.CABLE, isAvailable = true, updatedAt = now)
        val dbEq = Equipment("eq-db", "Haltères", EquipmentCategory.DUMBBELL, isAvailable = true, updatedAt = now)
        val eqMap = mapOf(barEq.id to barEq, cableEq.id to cableEq, dbEq.id to dbEq)

        val bench = Exercise(
            id = "bench",
            name = "Développé couché barre",
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.HORIZONTAL_PUSH,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            equipmentRequirements = listOf(ExerciseEquipmentRequirement(barEq.id)),
            updatedAt = now,
        )
        val ezCurl = Exercise(
            id = "ez",
            name = "Curl barre EZ",
            primaryMuscle = MuscleGroup.BICEPS,
            movementPattern = MovementPattern.ISOLATION,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            equipmentRequirements = listOf(ExerciseEquipmentRequirement(barEq.id)),
            updatedAt = now,
        )
        val cableTriceps = Exercise(
            id = "tri",
            name = "Extensions triceps poulie haute",
            primaryMuscle = MuscleGroup.TRICEPS,
            movementPattern = MovementPattern.ISOLATION,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            equipmentRequirements = listOf(ExerciseEquipmentRequirement(cableEq.id)),
            updatedAt = now,
        )
        val dbCurl = Exercise(
            id = "dbcurl",
            name = "Curl pupitre unilatéral haltère",
            primaryMuscle = MuscleGroup.BICEPS,
            movementPattern = MovementPattern.ISOLATION,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            equipmentRequirements = listOf(ExerciseEquipmentRequirement(dbEq.id)),
            updatedAt = now,
        )
        val pullup = Exercise(
            id = "pullup",
            name = "Suspension barre fixe",
            primaryMuscle = MuscleGroup.FOREARMS,
            movementPattern = MovementPattern.ISOLATION,
            trackingType = ExerciseTrackingType.TIME,
            updatedAt = now,
        )

        assertTrue(PlateCalculatorUseCase.supportsPlateCalculator(bench, eqMap))
        assertTrue(PlateCalculatorUseCase.supportsPlateCalculator(ezCurl, eqMap))
        assertFalse(PlateCalculatorUseCase.supportsPlateCalculator(cableTriceps, eqMap))
        assertFalse(PlateCalculatorUseCase.supportsPlateCalculator(dbCurl, eqMap))
        assertFalse(PlateCalculatorUseCase.supportsPlateCalculator(pullup, eqMap))

        assertEquals(20.0, PlateCalculatorUseCase.defaultBarWeightKg(bench, 20.0), 1e-6)
        assertEquals(10.0, PlateCalculatorUseCase.defaultBarWeightKg(ezCurl, 20.0), 1e-6)
    }
}
