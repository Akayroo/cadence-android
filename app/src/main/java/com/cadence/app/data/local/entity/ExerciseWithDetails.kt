package com.cadence.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class ExerciseWithDetails(
    @Embedded
    val exercise: ExerciseEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "exercise_id",
    )
    val secondaryMuscles: List<ExerciseSecondaryMuscleCrossRef>,
    @Relation(
        parentColumn = "id",
        entityColumn = "exercise_id",
    )
    val equipmentRequirements: List<ExerciseEquipmentCrossRef>,
)
