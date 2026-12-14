package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.cadence.app.core.model.RoutineGoal
import java.time.Instant

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "goal")
    val goal: RoutineGoal,
    @ColumnInfo(name = "weekly_frequency")
    val weeklyFrequency: Int,
    @ColumnInfo(name = "estimated_duration_minutes")
    val estimatedDurationMinutes: Int,
    @ColumnInfo(name = "notes")
    val notes: String = "",
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = false,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)
