package com.cadence.app.domain.model

import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.EquipmentCategory
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MediaType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.PaceUnit
import com.cadence.app.core.model.WeightEntryMode
import java.time.Instant

data class Equipment(
    val id: String,
    val name: String,
    val category: EquipmentCategory,
    val isAvailable: Boolean,
    val notes: String = "",
    val updatedAt: Instant,
)

data class SecondaryMuscle(
    val muscleGroup: MuscleGroup,
    val weightFactor: Double = 0.5,
)

data class ExerciseEquipmentRequirement(
    val equipmentId: String,
    val isRequired: Boolean = true,
    val alternativeGroup: Int? = null,
)

data class Exercise(
    val id: String,
    val name: String,
    val alternativeNames: List<String> = emptyList(),
    val primaryMuscle: MuscleGroup,
    val secondaryMuscles: List<SecondaryMuscle> = emptyList(),
    val movementPattern: MovementPattern,
    val trackingType: ExerciseTrackingType,
    val weightEntryMode: WeightEntryMode = WeightEntryMode.TOTAL_LOAD,
    val paceUnit: PaceUnit? = null,
    val difficulty: DifficultyLevel = DifficultyLevel.INTERMEDIATE,
    val equipmentRequirements: List<ExerciseEquipmentRequirement> = emptyList(),
    val instructions: String = "",
    val commonMistakes: String = "",
    val variantsNotes: String = "",
    val progressionNotes: String = "",
    val tags: List<String> = emptyList(),
    val mediaPath: String? = null,
    val mediaType: MediaType = MediaType.NONE,
    val mediaLicense: String = "",
    val isBuiltIn: Boolean = false,
    val isFavorite: Boolean = false,
    val pinnedNote: String = "",
    val isArchived: Boolean = false,
    val updatedAt: Instant,
)

data class ExerciseFilter(
    val query: String = "",
    val muscleGroup: MuscleGroup? = null,
    val movementPattern: MovementPattern? = null,
    val trackingType: ExerciseTrackingType? = null,
    val difficulty: DifficultyLevel? = null,
    val equipmentId: String? = null,
    val onlyAvailableEquipment: Boolean = false,
    val favoritesOnly: Boolean = false,
    val includeArchived: Boolean = false,
)
