package com.cadence.app.data.mapper

import com.cadence.app.data.local.entity.EquipmentEntity
import com.cadence.app.data.local.entity.ExerciseEntity
import com.cadence.app.data.local.entity.ExerciseEquipmentCrossRef
import com.cadence.app.data.local.entity.ExerciseSecondaryMuscleCrossRef
import com.cadence.app.data.local.entity.ExerciseWithDetails
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseEquipmentRequirement
import com.cadence.app.domain.model.SecondaryMuscle

fun EquipmentEntity.toDomain(): Equipment = Equipment(
    id = id,
    name = name,
    category = category,
    isAvailable = isAvailable,
    notes = notes,
    updatedAt = updatedAt,
)

fun Equipment.toEntity(): EquipmentEntity = EquipmentEntity(
    id = id,
    name = name,
    category = category,
    isAvailable = isAvailable,
    notes = notes,
    updatedAt = updatedAt,
)

fun ExerciseWithDetails.toDomain(): Exercise = Exercise(
    id = exercise.id,
    name = exercise.name,
    alternativeNames = exercise.alternativeNames,
    primaryMuscle = exercise.primaryMuscle,
    secondaryMuscles = secondaryMuscles.map {
        SecondaryMuscle(
            muscleGroup = it.muscleGroup,
            weightFactor = it.weightFactor,
        )
    },
    movementPattern = exercise.movementPattern,
    trackingType = exercise.trackingType,
    weightEntryMode = exercise.weightEntryMode,
    paceUnit = exercise.paceUnit,
    difficulty = exercise.difficulty,
    equipmentRequirements = equipmentRequirements.map {
        ExerciseEquipmentRequirement(
            equipmentId = it.equipmentId,
            isRequired = it.isRequired,
            alternativeGroup = it.alternativeGroup,
        )
    },
    instructions = exercise.instructions,
    commonMistakes = exercise.commonMistakes,
    variantsNotes = exercise.variantsNotes,
    progressionNotes = exercise.progressionNotes,
    tags = exercise.tags,
    mediaPath = exercise.mediaPath,
    mediaType = exercise.mediaType,
    mediaLicense = exercise.mediaLicense,
    isBuiltIn = exercise.isBuiltIn,
    isFavorite = exercise.isFavorite,
    pinnedNote = exercise.pinnedNote,
    isArchived = exercise.isArchived,
    updatedAt = exercise.updatedAt,
)

fun Exercise.toEntity(): ExerciseEntity = ExerciseEntity(
    id = id,
    name = name,
    alternativeNames = alternativeNames,
    primaryMuscle = primaryMuscle,
    movementPattern = movementPattern,
    trackingType = trackingType,
    weightEntryMode = weightEntryMode,
    paceUnit = paceUnit,
    difficulty = difficulty,
    instructions = instructions,
    commonMistakes = commonMistakes,
    variantsNotes = variantsNotes,
    progressionNotes = progressionNotes,
    tags = tags,
    mediaPath = mediaPath,
    mediaType = mediaType,
    mediaLicense = mediaLicense,
    isBuiltIn = isBuiltIn,
    isFavorite = isFavorite,
    pinnedNote = pinnedNote,
    isArchived = isArchived,
    updatedAt = updatedAt,
)

fun Exercise.toSecondaryMuscleCrossRefs(): List<ExerciseSecondaryMuscleCrossRef> =
    secondaryMuscles.map {
        ExerciseSecondaryMuscleCrossRef(
            exerciseId = id,
            muscleGroup = it.muscleGroup,
            weightFactor = it.weightFactor,
        )
    }

fun Exercise.toEquipmentCrossRefs(): List<ExerciseEquipmentCrossRef> =
    equipmentRequirements.map {
        ExerciseEquipmentCrossRef(
            exerciseId = id,
            equipmentId = it.equipmentId,
            isRequired = it.isRequired,
            alternativeGroup = it.alternativeGroup,
        )
    }
