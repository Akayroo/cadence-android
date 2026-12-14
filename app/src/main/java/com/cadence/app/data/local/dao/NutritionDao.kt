package com.cadence.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.cadence.app.data.local.entity.FoodEntity
import com.cadence.app.data.local.entity.FoodServingEntity
import com.cadence.app.data.local.entity.FoodWithServings
import com.cadence.app.data.local.entity.MealEntity
import com.cadence.app.data.local.entity.MealItemEntity
import com.cadence.app.data.local.entity.MealTemplateEntity
import com.cadence.app.data.local.entity.MealTemplateItemEntity
import com.cadence.app.data.local.entity.MealTemplateWithItems
import com.cadence.app.data.local.entity.MealWithItems
import com.cadence.app.data.local.entity.NutritionGoalEntity
import com.cadence.app.data.local.entity.RecipeEntity
import com.cadence.app.data.local.entity.RecipeIngredientEntity
import com.cadence.app.data.local.entity.RecipeWithIngredients
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface NutritionDao {

    @Query("SELECT * FROM foods WHERE barcode = :barcode AND is_archived = 0 LIMIT 1")
    suspend fun getFoodByBarcode(barcode: String): FoodEntity?

    @Transaction
    @Query("SELECT * FROM foods WHERE is_archived = 0 ORDER BY is_favorite DESC, name ASC")
    fun observeActiveFoods(): Flow<List<FoodWithServings>>

    @Transaction
    @Query("SELECT * FROM foods WHERE id = :foodId")
    suspend fun getFoodWithServings(foodId: String): FoodWithServings?

    @Query("SELECT COUNT(*) FROM foods")
    suspend fun countFoods(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFood(food: FoodEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFoods(foods: List<FoodEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFoodServings(servings: List<FoodServingEntity>)

    @Query("DELETE FROM food_servings WHERE food_id = :foodId")
    suspend fun deleteServingsForFood(foodId: String)

    @Query("UPDATE foods SET is_favorite = :isFavorite WHERE id = :foodId")
    suspend fun setFoodFavorite(foodId: String, isFavorite: Boolean)

    @Query("UPDATE foods SET is_archived = :isArchived WHERE id = :foodId")
    suspend fun setFoodArchived(foodId: String, isArchived: Boolean)

    @Transaction
    @Query("SELECT * FROM meals WHERE date = :date ORDER BY logged_at ASC")
    fun observeMealsByDate(date: LocalDate): Flow<List<MealWithItems>>

    @Transaction
    @Query("SELECT * FROM meals WHERE date < :beforeDate ORDER BY date DESC, logged_at DESC LIMIT 10")
    suspend fun getRecentMealsBefore(beforeDate: LocalDate): List<MealWithItems>

    @Transaction
    @Query("SELECT * FROM meals WHERE id = :mealId")
    suspend fun getMealWithItems(mealId: String): MealWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeal(meal: MealEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMealItem(item: MealItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMealItems(items: List<MealItemEntity>)

    @Query("DELETE FROM meal_items WHERE id = :itemId")
    suspend fun deleteMealItem(itemId: String)

    @Query("DELETE FROM meals WHERE id = :mealId")
    suspend fun deleteMeal(mealId: String)

    @Transaction
    @Query("SELECT * FROM meal_templates ORDER BY name ASC")
    fun observeMealTemplates(): Flow<List<MealTemplateWithItems>>

    @Transaction
    @Query("SELECT * FROM meal_templates WHERE id = :templateId")
    suspend fun getMealTemplateWithItems(templateId: String): MealTemplateWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMealTemplate(template: MealTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMealTemplateItems(items: List<MealTemplateItemEntity>)

    @Query("DELETE FROM meal_template_items WHERE template_id = :templateId")
    suspend fun deleteTemplateItems(templateId: String)

    @Query("DELETE FROM meal_templates WHERE id = :templateId")
    suspend fun deleteMealTemplate(templateId: String)

    @Query("SELECT * FROM nutrition_goals WHERE is_active = 1 ORDER BY start_date DESC LIMIT 1")
    fun observeActiveGoal(): Flow<NutritionGoalEntity?>

    @Query("UPDATE nutrition_goals SET is_active = 0 WHERE is_active = 1")
    suspend fun deactivateAllGoals()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: NutritionGoalEntity)

    @Transaction
    @Query("SELECT * FROM meals WHERE date >= :fromDate AND date <= :toDate ORDER BY date ASC, logged_at ASC")
    suspend fun getMealsInRange(fromDate: LocalDate, toDate: LocalDate): List<MealWithItems>

    @Transaction
    @Query("SELECT * FROM recipes WHERE is_archived = 0 ORDER BY name ASC")
    fun observeActiveRecipes(): Flow<List<RecipeWithIngredients>>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :recipeId")
    suspend fun getRecipeWithIngredients(recipeId: String): RecipeWithIngredients?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipe(recipe: RecipeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipeIngredients(ingredients: List<RecipeIngredientEntity>)

    @Query("DELETE FROM recipe_ingredients WHERE recipe_id = :recipeId")
    suspend fun deleteIngredientsForRecipe(recipeId: String)

    @Query("UPDATE recipes SET is_archived = :isArchived WHERE id = :recipeId")
    suspend fun setRecipeArchived(recipeId: String, isArchived: Boolean)
}
