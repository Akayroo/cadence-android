package com.cadence.app.domain.model

import com.cadence.app.core.model.FoodSource
import com.cadence.app.core.model.MealType
import com.cadence.app.core.model.NutritionGoalType
import com.cadence.app.core.model.NutritionReferenceUnit
import com.cadence.app.core.model.ValueSource
import java.time.Instant
import java.time.LocalDate

data class FoodServing(
    val id: String,
    val foodId: String,
    val label: String,
    val quantity: Double,
    val unit: String,
    val equivalentBaseAmount: Double,
)

data class Food(
    val id: String,
    val name: String,
    val brand: String? = null,
    val barcode: String? = null,
    val source: FoodSource = FoodSource.USER,
    val referenceAmount: Double = 100.0,
    val referenceUnit: NutritionReferenceUnit = NutritionReferenceUnit.GRAM,
    val densityGramsPerMl: Double? = null,
    val kcalPer100: Double,
    val proteinPer100: Double,
    val carbsPer100: Double,
    val fatPer100: Double,
    val fiberPer100: Double? = null,
    val sugarsPer100: Double? = null,
    val starchPer100: Double? = null,
    val sodiumMgPer100: Double? = null,
    val potassiumMgPer100: Double? = null,
    val calciumMgPer100: Double? = null,
    val ironMgPer100: Double? = null,
    val magnesiumMgPer100: Double? = null,
    val zincMgPer100: Double? = null,
    val vitaminDUgPer100: Double? = null,
    val isFavorite: Boolean = false,
    val isVerifiedByUser: Boolean = false,
    val isArchived: Boolean = false,
    val notes: String = "",
    val updatedAt: Instant,
    val servings: List<FoodServing> = emptyList(),
)

data class MealItem(
    val id: String,
    val mealId: String,
    val foodId: String? = null,
    val recipeId: String? = null,
    val displayNameSnapshot: String,
    val quantity: Double,
    val unit: String,
    val baseAmountGramsOrMl: Double,
    val kcalSnapshot: Double,
    val proteinSnapshot: Double,
    val carbsSnapshot: Double,
    val fatSnapshot: Double,
    val fiberSnapshot: Double = 0.0,
    val microsSnapshotJson: String? = null,
    val valueSource: ValueSource = ValueSource.DATABASE,
)

data class Meal(
    val id: String,
    val date: LocalDate,
    val mealType: MealType,
    val loggedAt: Instant,
    val notes: String = "",
    val items: List<MealItem> = emptyList(),
)

data class MealTemplateItem(
    val id: String,
    val templateId: String,
    val foodId: String,
    val quantity: Double,
    val unit: String,
    val baseAmountGramsOrMl: Double,
)

data class MealTemplate(
    val id: String,
    val name: String,
    val defaultMealType: MealType = MealType.SNACK,
    val notes: String = "",
    val updatedAt: Instant,
    val items: List<MealTemplateItem> = emptyList(),
)

data class NutritionGoal(
    val id: String,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val goalType: NutritionGoalType = NutritionGoalType.MAINTENANCE,
    val targetKcal: Int,
    val targetProteinG: Int,
    val targetCarbsG: Int,
    val targetFatG: Int,
    val targetFiberG: Int = 30,
    val maxSodiumMg: Int? = null,
    val targetWaterMl: Int = 2500,
    val useTrainingDaySplit: Boolean = false,
    val trainingDayKcalDelta: Int = 0,
    val trainingDayCarbsDeltaG: Int = 0,
    val isActive: Boolean = true,
    val updatedAt: Instant,
)

data class MacroTotals(
    val kcal: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
)

data class DailyNutritionSummary(
    val date: LocalDate,
    val consumed: MacroTotals,
    val waterMl: Int,
    val activeGoal: NutritionGoal?,
    val remainingKcal: Double?,
    val remainingProteinG: Double?,
    val remainingCarbsG: Double?,
    val remainingFatG: Double?,
    val remainingFiberG: Double?,
    val remainingWaterMl: Int?,
)

data class RecipeIngredient(
    val id: String,
    val recipeId: String,
    val foodId: String,
    val quantity: Double,
    val unit: String,
    val baseAmountGramsOrMl: Double,
)

data class Recipe(
    val id: String,
    val name: String,
    val servingsCount: Double = 1.0,
    val instructions: String = "",
    val tags: List<String> = emptyList(),
    val isArchived: Boolean = false,
    val updatedAt: Instant,
    val ingredients: List<RecipeIngredient> = emptyList(),
)

data class RecipeNutritionSummary(
    val total: MacroTotals,
    val perServing: MacroTotals,
)

