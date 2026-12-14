package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.cadence.app.core.model.MuscleGroup

@Entity(
    tableName = "exercise_secondary_muscles",
    primaryKeys = ["exercise_id", "muscle_group"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["exercise_id"]),
    ],
)
data class ExerciseSecondaryMuscleCrossRef(
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "muscle_group")
    val muscleGroup: MuscleGroup,
    @ColumnInfo(name = "weight_factor")
    val weightFactor: Double = 0.5,
)
