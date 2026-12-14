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
import org.junit.Test

class SuggestSimilarExercisesUseCaseTest {

    private val useCase = SuggestSimilarExercisesUseCase(FilterExercisesUseCase())
    private val now = Instant.parse("2026-12-11T10:00:00Z")

    private val barbell = Equipment("eq-bar", "Barre", EquipmentCategory.BARBELL, true, updatedAt = now)
    private val machine = Equipment("eq-mach", "Machine", EquipmentCategory.MACHINE, false, updatedAt = now)

    @Test
    fun `prioritizes same muscle and compatible equipment while excluding current session exercises`() {
        val target = Exercise(
            id = "ex-target",
            name = "Développé couché barre",
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.HORIZONTAL_PUSH,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            updatedAt = now,
        )
        val sameMuscleAndPattern = Exercise(
            id = "ex-1",
            name = "Pompes",
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.HORIZONTAL_PUSH,
            trackingType = ExerciseTrackingType.BODYWEIGHT_REPS,
            updatedAt = now,
        )
        val sameMuscleDiffPattern = Exercise(
            id = "ex-2",
            name = "Écartés",
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.ISOLATION,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            equipmentRequirements = listOf(ExerciseEquipmentRequirement("eq-bar")),
            updatedAt = now,
        )
        val alreadyInSession = Exercise(
            id = "ex-3",
            name = "Dips",
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.VERTICAL_PUSH,
            trackingType = ExerciseTrackingType.BODYWEIGHT_REPS,
            updatedAt = now,
        )
        val unavailableMachine = Exercise(
            id = "ex-4",
            name = "Presse convergente",
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.HORIZONTAL_PUSH,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            equipmentRequirements = listOf(ExerciseEquipmentRequirement("eq-mach")),
            updatedAt = now,
        )

        val result = useCase(
            target = target,
            allExercises = listOf(target, sameMuscleDiffPattern, sameMuscleAndPattern, alreadyInSession, unavailableMachine),
            equipmentList = listOf(barbell, machine),
            alreadyInSessionExerciseIds = setOf("ex-3"),
            onlyAvailableEquipment = true,
        )

        assertEquals(listOf("ex-1", "ex-2"), result.map { it.id })
    }
}
