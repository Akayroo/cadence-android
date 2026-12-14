package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "workout_sessions",
    indices = [
        Index(value = ["date"]),
        Index(value = ["status"]),
    ],
)
data class WorkoutSessionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "routine_id")
    val routineId: String? = null,
    @ColumnInfo(name = "routine_day_id")
    val routineDayId: String? = null,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "date")
    val date: LocalDate,
    @ColumnInfo(name = "started_at")
    val startedAt: Instant,
    @ColumnInfo(name = "ended_at")
    val endedAt: Instant? = null,
    @ColumnInfo(name = "session_type")
    val sessionType: SessionType,
    @ColumnInfo(name = "status")
    val status: SessionStatus,
    @ColumnInfo(name = "session_rpe")
    val sessionRpe: Double? = null,
    @ColumnInfo(name = "pre_fatigue_level")
    val preFatigueLevel: Int? = null,
    @ColumnInfo(name = "is_deload")
    val isDeload: Boolean = false,
    @ColumnInfo(name = "notes")
    val notes: String = "",
    @ColumnInfo(name = "external_source")
    val externalSource: String? = null,
    @ColumnInfo(name = "external_id")
    val externalId: String? = null,
    @ColumnInfo(name = "avg_heart_rate")
    val avgHeartRate: Int? = null,
    @ColumnInfo(name = "max_heart_rate")
    val maxHeartRate: Int? = null,
    @ColumnInfo(name = "elevation_gain_meters")
    val elevationGainMeters: Double? = null,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)
