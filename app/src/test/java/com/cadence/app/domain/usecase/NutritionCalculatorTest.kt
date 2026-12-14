package com.cadence.app.domain.usecase

import com.cadence.app.core.model.FoodSource
import com.cadence.app.core.model.MealType
import com.cadence.app.core.model.NutritionGoalType
import com.cadence.app.core.model.NutritionReferenceUnit
import com.cadence.app.domain.model.Food
import com.cadence.app.domain.model.FoodServing
import com.cadence.app.domain.model.Meal
import com.cadence.app.domain.model.NutritionGoal
import com.cadence.app.domain.model.Recipe
import com.cadence.app.domain.model.RecipeIngredient
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class NutritionCalculatorTest {

    private val calculator = NutritionCalculator()
    private val now = Instant.parse("2026-12-14T10:00:00Z")

    private val milk = Food(
        id = "food-milk",
        name = "Lait demi-écrémé",
        source = FoodSource.MANUAL,
        referenceUnit = NutritionReferenceUnit.MILLILITER,
        densityGramsPerMl = 1.03,
        kcalPer100 = 46.0,
        proteinPer100 = 3.2,
        carbsPer100 = 4.8,
        fatPer100 = 1.5,
        fiberPer100 = 0.0,
        updatedAt = now,
    )

    private val oats = Food(
        id = "food-oats",
        name = "Flocons d'avoine",
        source = FoodSource.MANUAL,
        referenceUnit = NutritionReferenceUnit.GRAM,
        kcalPer100 = 370.0,
        proteinPer100 = 13.0,
        carbsPer100 = 60.0,
        fatPer100 = 7.0,
        fiberPer100 = 10.0,
        updatedAt = now,
    )

    @Test
    fun `converts servings and density-aware units to reference base`() {
        val serving = FoodServing("s1", "food-oats", "1 bol", 1.0, "bol", 80.0)
        assertEquals(80.0, calculator.toBaseAmount(1.0, "bol", oats, serving), 0.01)
        assertEquals(160.0, calculator.toBaseAmount(2.0, "bol", oats, serving), 0.01)
        assertEquals(250.0, calculator.toBaseAmount(0.25, "L", milk), 0.01)
        assertEquals(100.0, calculator.toBaseAmount(103.0, "g", milk), 0.01)
    }

    @Test
    fun `calculates meal and daily summary and preserves snapshot invariance`() {
        val oatItem = calculator.buildMealItemSnapshot(
            mealId = "meal-1",
            food = oats,
            quantity = 100.0,
            unit = "g",
        )
        // Simulate later edit of FoodEntity macros
        val editedOats = oats.copy(kcalPer100 = 500.0, proteinPer100 = 20.0)
        assertEquals(370.0, oatItem.kcalSnapshot, 0.01)
        assertEquals(13.0, oatItem.proteinSnapshot, 0.01)
        assertEquals(500.0, editedOats.kcalPer100, 0.01)

        val meal = Meal(
            id = "meal-1",
            date = LocalDate.of(2026, 12, 14),
            mealType = MealType.BREAKFAST,
            loggedAt = now,
            items = listOf(oatItem),
        )
        val goal = NutritionGoal(
            id = "goal-1",
            startDate = LocalDate.of(2026, 12, 1),
            goalType = NutritionGoalType.MAINTENANCE,
            targetKcal = 2400,
            targetProteinG = 160,
            targetCarbsG = 260,
            targetFatG = 75,
            targetFiberG = 30,
            targetWaterMl = 2500,
            updatedAt = now,
        )

        val summary = calculator.calculateDailySummary(
            date = LocalDate.of(2026, 12, 14),
            meals = listOf(meal),
            waterMl = 1000,
            goal = goal,
        )

        assertEquals(370.0, summary.consumed.kcal, 0.01)
        assertEquals(13.0, summary.consumed.proteinG, 0.01)
        assertEquals(10.0, summary.consumed.fiberG, 0.01)
        assertEquals(2030.0, summary.remainingKcal ?: 0.0, 0.01)
        assertEquals(147.0, summary.remainingProteinG ?: 0.0, 0.01)
        assertEquals(1500, summary.remainingWaterMl)
    }

    @Test
    fun `calculates multi-ingredient recipe total and per serving macros`() {
        val recipe = Recipe(
            id = "rec-1",
            name = "Porridge protéiné",
            servingsCount = 2.0,
            updatedAt = now,
            ingredients = listOf(
                RecipeIngredient("ri-1", "rec-1", "food-oats", 100.0, "g", 100.0),
                RecipeIngredient("ri-2", "rec-1", "food-milk", 200.0, "ml", 200.0),
            ),
        )
        val foodsById = mapOf(oats.id to oats, milk.id to milk)
        val summary = calculator.calculateRecipeNutrition(recipe, foodsById)

        // 370 + 2*46 = 462 kcal total -> 231 kcal per serving
        assertEquals(462.0, summary.total.kcal, 0.01)
        assertEquals(231.0, summary.perServing.kcal, 0.01)
        // 13 + 2*3.2 = 19.4g protein -> 9.7g per serving
        assertEquals(19.4, summary.total.proteinG, 0.01)
        assertEquals(9.7, summary.perServing.proteinG, 0.01)
    }
}
