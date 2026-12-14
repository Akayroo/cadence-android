package com.cadence.app.domain.usecase

import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import javax.inject.Inject

/** Suggests replacement exercises targeting the same primary muscle and compatible with available equipment. */
class SuggestSimilarExercisesUseCase @Inject constructor(
    private val filterExercisesUseCase: FilterExercisesUseCase,
) {

    operator fun invoke(
        target: Exercise,
        allExercises: List<Exercise>,
        equipmentList: List<Equipment>,
        alreadyInSessionExerciseIds: Set<String> = emptySet(),
        onlyAvailableEquipment: Boolean = true,
    ): List<Exercise> {
        val availableIds = equipmentList
            .asSequence()
            .filter { it.isAvailable }
            .map { it.id }
            .toSet()

        return allExercises
            .asSequence()
            .filter { !it.isArchived && it.id != target.id && it.id !in alreadyInSessionExerciseIds }
            .filter { it.primaryMuscle == target.primaryMuscle || it.movementPattern == target.movementPattern }
            .filter {
                !onlyAvailableEquipment || filterExercisesUseCase.isCompatibleWithEquipment(it, availableIds)
            }
            .sortedWith(
                compareByDescending<Exercise> { it.primaryMuscle == target.primaryMuscle }
                    .thenByDescending { it.movementPattern == target.movementPattern }
                    .thenByDescending { filterExercisesUseCase.isCompatibleWithEquipment(it, availableIds) }
                    .thenBy { it.name },
            )
            .toList()
    }
}
