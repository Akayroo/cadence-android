package com.cadence.app.domain.usecase

import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseFilter
import java.text.Normalizer
import javax.inject.Inject

/** Filters exercises deterministically by search text, muscles, movement, tracking, difficulty and equipment. */
class FilterExercisesUseCase @Inject constructor() {

    operator fun invoke(
        exercises: List<Exercise>,
        equipmentList: List<Equipment>,
        filter: ExerciseFilter,
    ): List<Exercise> {
        val availableEquipmentIds = equipmentList
            .asSequence()
            .filter { it.isAvailable }
            .map { it.id }
            .toSet()

        val normalizedQuery = normalizeText(filter.query)

        val filtered = exercises.filter { exercise ->
            if (!filter.includeArchived && exercise.isArchived) return@filter false
            if (filter.favoritesOnly && !exercise.isFavorite) return@filter false

            if (filter.muscleGroup != null) {
                val matchesPrimary = exercise.primaryMuscle == filter.muscleGroup
                val matchesSecondary = exercise.secondaryMuscles.any {
                    it.muscleGroup == filter.muscleGroup
                }
                if (!matchesPrimary && !matchesSecondary) return@filter false
            }

            if (filter.movementPattern != null && exercise.movementPattern != filter.movementPattern) {
                return@filter false
            }

            if (filter.trackingType != null && exercise.trackingType != filter.trackingType) {
                return@filter false
            }

            if (filter.difficulty != null && exercise.difficulty != filter.difficulty) {
                return@filter false
            }

            if (filter.equipmentId != null) {
                val usesEquipment = exercise.equipmentRequirements.any {
                    it.equipmentId == filter.equipmentId
                }
                if (!usesEquipment) return@filter false
            }

            if (filter.onlyAvailableEquipment && !isCompatibleWithEquipment(exercise, availableEquipmentIds)) {
                return@filter false
            }

            if (normalizedQuery.isNotEmpty() && !matchesQuery(exercise, normalizedQuery)) {
                return@filter false
            }

            true
        }

        val targetMuscle = filter.muscleGroup
        return if (targetMuscle != null) {
            filtered.sortedWith(
                compareByDescending<Exercise> { it.primaryMuscle == targetMuscle }
                    .thenByDescending { it.isFavorite }
                    .thenBy { it.difficulty.ordinal }
                    .thenBy { it.name.lowercase() },
            )
        } else {
            filtered
        }
    }

    /**
     * Checks whether all required equipment constraints are satisfied:
     * - Requirements with alternativeGroup == null must all be available.
     * - For each alternativeGroup, at least one requirement in that group must be available.
     */
    fun isCompatibleWithEquipment(
        exercise: Exercise,
        availableEquipmentIds: Set<String>,
    ): Boolean {
        val required = exercise.equipmentRequirements.filter { it.isRequired }
        if (required.isEmpty()) return true

        val mandatoryStandalone = required.filter { it.alternativeGroup == null }
        if (mandatoryStandalone.any { it.equipmentId !in availableEquipmentIds }) {
            return false
        }

        val grouped = required
            .filter { it.alternativeGroup != null }
            .groupBy { it.alternativeGroup }

        return grouped.values.all { alternatives ->
            alternatives.any { it.equipmentId in availableEquipmentIds }
        }
    }

    private fun matchesQuery(exercise: Exercise, normalizedQuery: String): Boolean {
        if (normalizeText(exercise.name).contains(normalizedQuery)) return true
        if (exercise.alternativeNames.any { normalizeText(it).contains(normalizedQuery) }) return true
        if (exercise.tags.any { normalizeText(it).contains(normalizedQuery) }) return true
        return false
    }

    private fun normalizeText(input: String): String {
        val trimmed = input.trim().lowercase()
        if (trimmed.isEmpty()) return ""
        val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "")
    }

    private companion object {
        val DIACRITICS_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()
    }
}
