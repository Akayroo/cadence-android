package com.cadence.app.domain.repository

import com.cadence.app.core.model.MealType
import com.cadence.app.domain.model.Food
import com.cadence.app.domain.model.FoodServing
import com.cadence.app.domain.model.Meal
import com.cadence.app.domain.model.MealItem
import com.cadence.app.domain.model.MealTemplate
import com.cadence.app.domain.model.NutritionGoal
import com.cadence.app.domain.model.Recipe
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface NutritionRepository {
    fun observeActiveFoods(): Flow<List<Food>>
    suspend fun getFoodById(foodId: String): Food?
    suspend fun getFoodByBarcode(barcode: String): Food?
    suspend fun ensureDefaultFoodsSeeded()
    suspend fun saveFood(food: Food)
    suspend fun setFoodFavorite(foodId: String, isFavorite: Boolean)
    suspend fun setFoodArchived(foodId: String, isArchived: Boolean)

    fun observeMealsByDate(date: LocalDate): Flow<List<Meal>>
    suspend fun getRecentMealsBefore(beforeDate: LocalDate): List<Meal>
    suspend fun addFoodToMeal(
        date: LocalDate,
        mealType: MealType,
        food: Food,
        quantity: Double,
        unit: String,
        serving: FoodServing? = null,
    )
    suspend fun duplicateMealToDate(sourceMealId: String, targetDate: LocalDate, targetMealType: MealType)
    suspend fun deleteMealItem(itemId: String)
    suspend fun deleteMeal(mealId: String)

    fun observeMealTemplates(): Flow<List<MealTemplate>>
    suspend fun saveMealTemplate(template: MealTemplate)
    suspend fun createTemplateFromMeal(mealId: String, templateName: String)
    suspend fun applyMealTemplate(templateId: String, targetDate: LocalDate, targetMealType: MealType? = null)
    suspend fun deleteMealTemplate(templateId: String)

    fun observeActiveGoal(): Flow<NutritionGoal?>
    suspend fun saveActiveGoal(goal: NutritionGoal)

    suspend fun getMealsInRange(fromDate: LocalDate, toDate: LocalDate): List<Meal>
    fun observeActiveRecipes(): Flow<List<Recipe>>
    suspend fun saveRecipe(recipe: Recipe)
    suspend fun archiveRecipe(recipeId: String)
    suspend fun addRecipeToMeal(date: LocalDate, mealType: MealType, recipe: Recipe, servings: Double)
}
