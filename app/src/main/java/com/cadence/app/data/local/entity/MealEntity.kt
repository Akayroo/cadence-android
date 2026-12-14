package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.cadence.app.core.model.MealType
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "meals",
    indices = [
        Index(value = ["date"]),
    ],
)
data class MealEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "date")
    val date: LocalDate,
    @ColumnInfo(name = "meal_type")
    val mealType: MealType,
    @ColumnInfo(name = "logged_at")
    val loggedAt: Instant,
    @ColumnInfo(name = "notes")
    val notes: String = "",
)
