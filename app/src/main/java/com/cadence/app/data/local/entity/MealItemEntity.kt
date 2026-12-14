package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.cadence.app.core.model.ValueSource

@Entity(
    tableName = "meal_items",
    foreignKeys = [
        ForeignKey(
            entity = MealEntity::class,
            parentColumns = ["id"],
            childColumns = ["meal_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = FoodEntity::class,
            parentColumns = ["id"],
            childColumns = ["food_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["meal_id"]),
        Index(value = ["food_id"]),
    ],
)
data class MealItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "meal_id")
    val mealId: String,
    @ColumnInfo(name = "food_id")
    val foodId: String? = null,
    @ColumnInfo(name = "recipe_id")
    val recipeId: String? = null,
    @ColumnInfo(name = "display_name_snapshot")
    val displayNameSnapshot: String,
    @ColumnInfo(name = "quantity")
    val quantity: Double,
    @ColumnInfo(name = "unit")
    val unit: String,
    @ColumnInfo(name = "base_amount_grams_or_ml")
    val baseAmountGramsOrMl: Double,
    @ColumnInfo(name = "kcal_snapshot")
    val kcalSnapshot: Double,
    @ColumnInfo(name = "protein_snapshot")
    val proteinSnapshot: Double,
    @ColumnInfo(name = "carbs_snapshot")
    val carbsSnapshot: Double,
    @ColumnInfo(name = "fat_snapshot")
    val fatSnapshot: Double,
    @ColumnInfo(name = "fiber_snapshot")
    val fiberSnapshot: Double = 0.0,
    @ColumnInfo(name = "micros_snapshot_json")
    val microsSnapshotJson: String? = null,
    @ColumnInfo(name = "value_source")
    val valueSource: ValueSource = ValueSource.DATABASE,
)
