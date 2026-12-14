package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.cadence.app.core.model.FoodSource
import com.cadence.app.core.model.NutritionReferenceUnit
import java.time.Instant

@Entity(
    tableName = "foods",
    indices = [
        Index(value = ["barcode"]),
        Index(value = ["name"]),
    ],
)
data class FoodEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "brand")
    val brand: String? = null,
    @ColumnInfo(name = "barcode")
    val barcode: String? = null,
    @ColumnInfo(name = "source")
    val source: FoodSource = FoodSource.USER,
    @ColumnInfo(name = "reference_amount")
    val referenceAmount: Double = 100.0,
    @ColumnInfo(name = "reference_unit")
    val referenceUnit: NutritionReferenceUnit = NutritionReferenceUnit.GRAM,
    @ColumnInfo(name = "density_grams_per_ml")
    val densityGramsPerMl: Double? = null,
    @ColumnInfo(name = "kcal_per_100")
    val kcalPer100: Double,
    @ColumnInfo(name = "protein_per_100")
    val proteinPer100: Double,
    @ColumnInfo(name = "carbs_per_100")
    val carbsPer100: Double,
    @ColumnInfo(name = "fat_per_100")
    val fatPer100: Double,
    @ColumnInfo(name = "fiber_per_100")
    val fiberPer100: Double? = null,
    @ColumnInfo(name = "sugars_per_100")
    val sugarsPer100: Double? = null,
    @ColumnInfo(name = "starch_per_100")
    val starchPer100: Double? = null,
    @ColumnInfo(name = "sodium_mg_per_100")
    val sodiumMgPer100: Double? = null,
    @ColumnInfo(name = "potassium_mg_per_100")
    val potassiumMgPer100: Double? = null,
    @ColumnInfo(name = "calcium_mg_per_100")
    val calciumMgPer100: Double? = null,
    @ColumnInfo(name = "iron_mg_per_100")
    val ironMgPer100: Double? = null,
    @ColumnInfo(name = "magnesium_mg_per_100")
    val magnesiumMgPer100: Double? = null,
    @ColumnInfo(name = "zinc_mg_per_100")
    val zincMgPer100: Double? = null,
    @ColumnInfo(name = "vitamin_d_ug_per_100")
    val vitaminDUgPer100: Double? = null,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,
    @ColumnInfo(name = "is_verified_by_user")
    val isVerifiedByUser: Boolean = false,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false,
    @ColumnInfo(name = "notes")
    val notes: String = "",
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)
