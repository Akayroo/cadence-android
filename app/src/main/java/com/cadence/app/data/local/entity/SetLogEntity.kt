package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.cadence.app.core.model.SetType
import java.time.Instant

@Entity(
    tableName = "set_logs",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseLogEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_log_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["exercise_log_id"]),
    ],
)
data class SetLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "exercise_log_id")
    val exerciseLogId: String,
    @ColumnInfo(name = "set_number")
    val setNumber: Int,
    @ColumnInfo(name = "set_type")
    val setType: SetType = SetType.NORMAL,
    @ColumnInfo(name = "reps")
    val reps: Double? = null,
    @ColumnInfo(name = "reps_right")
    val repsRight: Double? = null,
    @ColumnInfo(name = "weight_kg")
    val weightKg: Double? = null,
    @ColumnInfo(name = "body_weight_snapshot_kg")
    val bodyWeightSnapshotKg: Double? = null,
    @ColumnInfo(name = "duration_seconds")
    val durationSeconds: Int? = null,
    @ColumnInfo(name = "distance_meters")
    val distanceMeters: Double? = null,
    @ColumnInfo(name = "incline_percent")
    val inclinePercent: Double? = null,
    @ColumnInfo(name = "avg_speed_kmh")
    val avgSpeedKmh: Double? = null,
    @ColumnInfo(name = "machine_calories")
    val machineCalories: Int? = null,
    @ColumnInfo(name = "avg_heart_rate")
    val avgHeartRate: Int? = null,
    @ColumnInfo(name = "rir")
    val rir: Int? = null,
    @ColumnInfo(name = "rir_right")
    val rirRight: Int? = null,
    @ColumnInfo(name = "rest_seconds")
    val restSeconds: Int? = null,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,
    @ColumnInfo(name = "is_failed")
    val isFailed: Boolean = false,
    @ColumnInfo(name = "notes")
    val notes: String = "",
    @ColumnInfo(name = "completed_at")
    val completedAt: Instant? = null,
)
