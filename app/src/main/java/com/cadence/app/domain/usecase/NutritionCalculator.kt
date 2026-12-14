package com.cadence.app.domain.usecase

import com.cadence.app.core.model.NutritionReferenceUnit
import com.cadence.app.core.model.ValueSource
import com.cadence.app.domain.model.DailyNutritionSummary
import com.cadence.app.domain.model.Food
import com.cadence.app.domain.model.FoodServing
import com.cadence.app.domain.model.MacroTotals
import com.cadence.app.domain.model.Meal
import com.cadence.app.domain.model.MealItem
import com.cadence.app.domain.model.NutritionGoal
import com.cadence.app.domain.model.Recipe
import com.cadence.app.domain.model.RecipeNutritionSummary
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/**
 * Pure deterministic nutrition calculator:
 * - Converts servings and standard units (g, kg, ml, L) to the food's reference base.
 * - Produces immutable MealItem snapshots so editing a Food never alters past logs.
 * - Aggregates meal and daily totals against NutritionGoal and hydration.
 */
class NutritionCalculator @Inject constructor() {

    fun toBaseAmount(
        quantity: Double,
        unit: String,
        food: Food,
        serving: FoodServing? = null,
    ): Double {
        val safeQty = quantity.coerceAtLeast(0.0)
        if (serving != null) {
            val servingQty = serving.quantity.takeIf { it > 0.0 } ?: 1.0
            return safeQty * (serving.equivalentBaseAmount / servingQty)
        }

        val normalized = unit.trim().lowercase()
        val rawGramsOrMl = when (normalized) {
            "g", "gr", "gramme", "grammes" -> safeQty
            "kg" -> safeQty * 1000.0
            "ml" -> safeQty
            "cl" -> safeQty * 10.0
            "l", "litre", "litres" -> safeQty * 1000.0
            else -> safeQty
        }

        val isVolumeInput = normalized in setOf("ml", "cl", "l", "litre", "litres")
        val isMassInput = normalized in setOf("g", "gr", "gramme", "grammes", "kg")
        val density = food.densityGramsPerMl?.takeIf { it > 0.0 }

        return when (food.referenceUnit) {
            NutritionReferenceUnit.GRAM -> {
                if (isVolumeInput && density != null) rawGramsOrMl * density else rawGramsOrMl
            }

            NutritionReferenceUnit.MILLILITER -> {
                if (isMassInput && density != null) rawGramsOrMl / density else rawGramsOrMl
            }
        }
    }

    fun buildMealItemSnapshot(
        mealId: String,
        food: Food,
        quantity: Double,
        unit: String,
        serving: FoodServing? = null,
        itemId: String = UUID.randomUUID().toString(),
    ): MealItem {
        val baseAmount = toBaseAmount(quantity = quantity, unit = unit, food = food, serving = serving)
        val ref = food.referenceAmount.takeIf { it > 0.0 } ?: 100.0
        val factor = baseAmount / ref

        return MealItem(
            id = itemId,
            mealId = mealId,
            foodId = food.id,
            recipeId = null,
            displayNameSnapshot = food.name,
            quantity = quantity.coerceAtLeast(0.0),
            unit = unit,
            baseAmountGramsOrMl = baseAmount,
            kcalSnapshot = food.kcalPer100 * factor,
            proteinSnapshot = food.proteinPer100 * factor,
            carbsSnapshot = food.carbsPer100 * factor,
            fatSnapshot = food.fatPer100 * factor,
            fiberSnapshot = (food.fiberPer100 ?: 0.0) * factor,
            valueSource = if (food.isVerifiedByUser) ValueSource.USER_CORRECTED else ValueSource.DATABASE,
        )
    }

    fun calculateMealTotals(meal: Meal): MacroTotals {
        return MacroTotals(
            kcal = meal.items.sumOf { it.kcalSnapshot },
            proteinG = meal.items.sumOf { it.proteinSnapshot },
            carbsG = meal.items.sumOf { it.carbsSnapshot },
            fatG = meal.items.sumOf { it.fatSnapshot },
            fiberG = meal.items.sumOf { it.fiberSnapshot },
        )
    }

    fun calculateDailySummary(
        date: LocalDate,
        meals: List<Meal>,
        waterMl: Int,
        goal: NutritionGoal?,
    ): DailyNutritionSummary {
        val mealTotals = meals.map(::calculateMealTotals)
        val consumed = MacroTotals(
            kcal = mealTotals.sumOf { it.kcal },
            proteinG = mealTotals.sumOf { it.proteinG },
            carbsG = mealTotals.sumOf { it.carbsG },
            fatG = mealTotals.sumOf { it.fatG },
            fiberG = mealTotals.sumOf { it.fiberG },
        )

        return DailyNutritionSummary(
            date = date,
            consumed = consumed,
            waterMl = waterMl.coerceAtLeast(0),
            activeGoal = goal,
            remainingKcal = goal?.let { it.targetKcal - consumed.kcal },
            remainingProteinG = goal?.let { it.targetProteinG - consumed.proteinG },
            remainingCarbsG = goal?.let { it.targetCarbsG - consumed.carbsG },
            remainingFatG = goal?.let { it.targetFatG - consumed.fatG },
            remainingFiberG = goal?.let { it.targetFiberG - consumed.fiberG },
            remainingWaterMl = goal?.let { it.targetWaterMl - waterMl.coerceAtLeast(0) },
        )
    }

    fun calculateRecipeNutrition(
        recipe: Recipe,
        foodsById: Map<String, Food>,
    ): RecipeNutritionSummary {
        var totalKcal = 0.0
        var totalProtein = 0.0
        var totalCarbs = 0.0
        var totalFat = 0.0
        var totalFiber = 0.0

        for (ingredient in recipe.ingredients) {
            val food = foodsById[ingredient.foodId] ?: continue
            val ref = food.referenceAmount.takeIf { it > 0.0 } ?: 100.0
            val factor = ingredient.baseAmountGramsOrMl / ref
            totalKcal += food.kcalPer100 * factor
            totalProtein += food.proteinPer100 * factor
            totalCarbs += food.carbsPer100 * factor
            totalFat += food.fatPer100 * factor
            totalFiber += (food.fiberPer100 ?: 0.0) * factor
        }

        val servings = recipe.servingsCount.takeIf { it > 0.0 } ?: 1.0
        val total = MacroTotals(totalKcal, totalProtein, totalCarbs, totalFat, totalFiber)
        val perServing = MacroTotals(
            kcal = totalKcal / servings,
            proteinG = totalProtein / servings,
            carbsG = totalCarbs / servings,
            fatG = totalFat / servings,
            fiberG = totalFiber / servings,
        )
        return RecipeNutritionSummary(total = total, perServing = perServing)
    }

    fun buildRecipeMealItemSnapshot(
        mealId: String,
        recipe: Recipe,
        servingsConsumed: Double,
        foodsById: Map<String, Food>,
        itemId: String = UUID.randomUUID().toString(),
    ): MealItem {
        val summary = calculateRecipeNutrition(recipe, foodsById)
        val safeServings = servingsConsumed.coerceAtLeast(0.0)
        return MealItem(
            id = itemId,
            mealId = mealId,
            foodId = null,
            recipeId = recipe.id,
            displayNameSnapshot = recipe.name,
            quantity = safeServings,
            unit = "portion",
            baseAmountGramsOrMl = safeServings,
            kcalSnapshot = summary.perServing.kcal * safeServings,
            proteinSnapshot = summary.perServing.proteinG * safeServings,
            carbsSnapshot = summary.perServing.carbsG * safeServings,
            fatSnapshot = summary.perServing.fatG * safeServings,
            fiberSnapshot = summary.perServing.fiberG * safeServings,
            valueSource = ValueSource.DATABASE,
        )
    }
}
