package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.cadence.app.core.model.MealType
import java.time.Instant

@Entity(tableName = "meal_templates")
data class MealTemplateEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "default_meal_type")
    val defaultMealType: MealType = MealType.SNACK,
    @ColumnInfo(name = "notes")
    val notes: String = "",
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "meal_template_items",
    foreignKeys = [
        ForeignKey(
            entity = MealTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["template_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = FoodEntity::class,
            parentColumns = ["id"],
            childColumns = ["food_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["template_id"]),
        Index(value = ["food_id"]),
    ],
)
data class MealTemplateItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "template_id")
    val templateId: String,
    @ColumnInfo(name = "food_id")
    val foodId: String,
    @ColumnInfo(name = "quantity")
    val quantity: Double,
    @ColumnInfo(name = "unit")
    val unit: String,
    @ColumnInfo(name = "base_amount_grams_or_ml")
    val baseAmountGramsOrMl: Double,
)
