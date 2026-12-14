package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "daily_check_ins",
    indices = [
        Index(value = ["date"], unique = true),
    ],
)
data class DailyCheckInEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "date")
    val date: LocalDate,
    @ColumnInfo(name = "sleep_hours")
    val sleepHours: Double? = null,
    @ColumnInfo(name = "sleep_quality")
    val sleepQuality: Int? = null,
    @ColumnInfo(name = "energy_level")
    val energyLevel: Int? = null,
    @ColumnInfo(name = "stress_level")
    val stressLevel: Int? = null,
    @ColumnInfo(name = "soreness_level")
    val sorenessLevel: Int? = null,
    @ColumnInfo(name = "pain_notes")
    val painNotes: String? = null,
    @ColumnInfo(name = "water_ml")
    val waterMl: Int = 0,
    @ColumnInfo(name = "resting_heart_rate")
    val restingHeartRate: Int? = null,
    @ColumnInfo(name = "notes")
    val notes: String = "",
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)
