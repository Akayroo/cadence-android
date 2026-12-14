package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.cadence.app.core.model.NutritionGoalType
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "nutrition_goals")
data class NutritionGoalEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "start_date")
    val startDate: LocalDate,
    @ColumnInfo(name = "end_date")
    val endDate: LocalDate? = null,
    @ColumnInfo(name = "goal_type")
    val goalType: NutritionGoalType = NutritionGoalType.MAINTENANCE,
    @ColumnInfo(name = "target_kcal")
    val targetKcal: Int,
    @ColumnInfo(name = "target_protein_g")
    val targetProteinG: Int,
    @ColumnInfo(name = "target_carbs_g")
    val targetCarbsG: Int,
    @ColumnInfo(name = "target_fat_g")
    val targetFatG: Int,
    @ColumnInfo(name = "target_fiber_g")
    val targetFiberG: Int = 30,
    @ColumnInfo(name = "max_sodium_mg")
    val maxSodiumMg: Int? = null,
    @ColumnInfo(name = "target_water_ml")
    val targetWaterMl: Int = 2500,
    @ColumnInfo(name = "use_training_day_split")
    val useTrainingDaySplit: Boolean = false,
    @ColumnInfo(name = "training_day_kcal_delta")
    val trainingDayKcalDelta: Int = 0,
    @ColumnInfo(name = "training_day_carbs_delta_g")
    val trainingDayCarbsDeltaG: Int = 0,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)
