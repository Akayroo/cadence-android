package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.cadence.app.core.model.PulleyRatio
import com.cadence.app.core.model.WeightEntryMode

@Entity(
    tableName = "exercise_logs",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["workout_session_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["workout_session_id"]),
        Index(value = ["exercise_id"]),
    ],
)
data class ExerciseLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "workout_session_id")
    val workoutSessionId: String,
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "order_index")
    val orderIndex: Int,
    @ColumnInfo(name = "superset_group_id")
    val supersetGroupId: String? = null,
    @ColumnInfo(name = "is_skipped")
    val isSkipped: Boolean = false,
    @ColumnInfo(name = "weight_entry_mode_override")
    val weightEntryModeOverride: WeightEntryMode? = null,
    @ColumnInfo(name = "pulley_ratio")
    val pulleyRatio: PulleyRatio? = null,
    @ColumnInfo(name = "grip_variant")
    val gripVariant: String = "",
    @ColumnInfo(name = "notes")
    val notes: String = "",
)
