package com.cadence.app.data.repository

import androidx.room.withTransaction
import com.cadence.app.core.model.FoodSource
import com.cadence.app.core.model.MealType
import com.cadence.app.core.model.NutritionReferenceUnit
import com.cadence.app.data.local.CadenceDatabase
import com.cadence.app.data.local.dao.NutritionDao
import com.cadence.app.data.local.entity.FoodEntity
import com.cadence.app.data.local.entity.FoodServingEntity
import com.cadence.app.data.local.entity.MealEntity
import com.cadence.app.data.local.entity.MealItemEntity
import com.cadence.app.data.local.entity.MealTemplateEntity
import com.cadence.app.data.local.entity.MealTemplateItemEntity
import com.cadence.app.data.local.entity.RecipeEntity
import com.cadence.app.data.local.entity.RecipeIngredientEntity
import com.cadence.app.data.mapper.toDomain
import com.cadence.app.data.mapper.toEntity
import com.cadence.app.domain.model.Food
import com.cadence.app.domain.model.FoodServing
import com.cadence.app.domain.model.Meal
import com.cadence.app.domain.model.MealTemplate
import com.cadence.app.domain.model.NutritionGoal
import com.cadence.app.domain.model.Recipe
import com.cadence.app.domain.repository.NutritionRepository
import com.cadence.app.domain.usecase.NutritionCalculator
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Singleton
class NutritionRepositoryImpl @Inject constructor(
    private val database: CadenceDatabase,
    private val nutritionDao: NutritionDao,
    private val calculator: NutritionCalculator,
) : NutritionRepository {

    override fun observeActiveFoods(): Flow<List<Food>> {
        return nutritionDao.observeActiveFoods().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getFoodById(foodId: String): Food? {
        return nutritionDao.getFoodWithServings(foodId)?.toDomain()
    }

    override suspend fun getFoodByBarcode(barcode: String): Food? {
        val entity = nutritionDao.getFoodByBarcode(barcode) ?: return null
        return nutritionDao.getFoodWithServings(entity.id)?.toDomain()
    }

    override suspend fun ensureDefaultFoodsSeeded() {
        if (nutritionDao.countFoods() > 0) return
        val now = Instant.now()
        val foods = listOf(
            FoodEntity(
                id = "food-oats",
                name = "Flocons d’avoine",
                source = FoodSource.MANUAL,
                kcalPer100 = 370.0,
                proteinPer100 = 13.0,
                carbsPer100 = 60.0,
                fatPer100 = 7.0,
                fiberPer100 = 10.0,
                updatedAt = now,
            ),
            FoodEntity(
                id = "food-chicken",
                name = "Blanc de poulet (cuit)",
                source = FoodSource.MANUAL,
                kcalPer100 = 165.0,
                proteinPer100 = 31.0,
                carbsPer100 = 0.0,
                fatPer100 = 3.6,
                fiberPer100 = 0.0,
                updatedAt = now,
            ),
            FoodEntity(
                id = "food-rice",
                name = "Riz basmati (cuit)",
                source = FoodSource.MANUAL,
                kcalPer100 = 130.0,
                proteinPer100 = 2.7,
                carbsPer100 = 28.0,
                fatPer100 = 0.3,
                fiberPer100 = 0.4,
                updatedAt = now,
            ),
            FoodEntity(
                id = "food-egg",
                name = "Œuf entier",
                source = FoodSource.MANUAL,
                kcalPer100 = 143.0,
                proteinPer100 = 12.6,
                carbsPer100 = 0.7,
                fatPer100 = 9.5,
                fiberPer100 = 0.0,
                updatedAt = now,
            ),
            FoodEntity(
                id = "food-banana",
                name = "Banane",
                source = FoodSource.MANUAL,
                kcalPer100 = 89.0,
                proteinPer100 = 1.1,
                carbsPer100 = 23.0,
                fatPer100 = 0.3,
                fiberPer100 = 2.6,
                updatedAt = now,
            ),
            FoodEntity(
                id = "food-whey",
                name = "Whey protéine",
                source = FoodSource.MANUAL,
                kcalPer100 = 395.0,
                proteinPer100 = 80.0,
                carbsPer100 = 6.0,
                fatPer100 = 5.0,
                fiberPer100 = 0.0,
                updatedAt = now,
            ),
            FoodEntity(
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
            ),
            FoodEntity(
                id = "food-olive-oil",
                name = "Huile d’olive",
                source = FoodSource.MANUAL,
                kcalPer100 = 884.0,
                proteinPer100 = 0.0,
                carbsPer100 = 0.0,
                fatPer100 = 100.0,
                fiberPer100 = 0.0,
                updatedAt = now,
            ),
        )
        val servings = listOf(
            FoodServingEntity("srv-egg-1", "food-egg", "1 œuf moyen", 1.0, "pièce", 60.0),
            FoodServingEntity("srv-banana-1", "food-banana", "1 banane moyenne", 1.0, "pièce", 120.0),
            FoodServingEntity("srv-whey-1", "food-whey", "1 dosette (30 g)", 1.0, "dosette", 30.0),
            FoodServingEntity("srv-oil-1", "food-olive-oil", "1 c. à soupe", 1.0, "c.à.s", 10.0),
        )
        database.withTransaction {
            nutritionDao.upsertFoods(foods)
            nutritionDao.upsertFoodServings(servings)
        }
    }

    override suspend fun saveFood(food: Food) {
        database.withTransaction {
            nutritionDao.upsertFood(food.toEntity())
            nutritionDao.deleteServingsForFood(food.id)
            if (food.servings.isNotEmpty()) {
                nutritionDao.upsertFoodServings(food.servings.map { it.toEntity() })
            }
        }
    }

    override suspend fun setFoodFavorite(foodId: String, isFavorite: Boolean) {
        nutritionDao.setFoodFavorite(foodId, isFavorite)
    }

    override suspend fun setFoodArchived(foodId: String, isArchived: Boolean) {
        nutritionDao.setFoodArchived(foodId, isArchived)
    }

    override fun observeMealsByDate(date: LocalDate): Flow<List<Meal>> {
        return nutritionDao.observeMealsByDate(date).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getRecentMealsBefore(beforeDate: LocalDate): List<Meal> {
        return nutritionDao.getRecentMealsBefore(beforeDate).map { it.toDomain() }
    }

    override suspend fun addFoodToMeal(
        date: LocalDate,
        mealType: MealType,
        food: Food,
        quantity: Double,
        unit: String,
        serving: FoodServing?,
    ) {
        database.withTransaction {
            val existingMeals = nutritionDao.observeMealsByDate(date).first()
            val meal = existingMeals.firstOrNull { it.meal.mealType == mealType }?.meal
                ?: MealEntity(
                    id = UUID.randomUUID().toString(),
                    date = date,
                    mealType = mealType,
                    loggedAt = Instant.now(),
                ).also { nutritionDao.upsertMeal(it) }

            val snapshotItem = calculator.buildMealItemSnapshot(
                mealId = meal.id,
                food = food,
                quantity = quantity,
                unit = unit,
                serving = serving,
            )
            nutritionDao.upsertMealItem(snapshotItem.toEntity())
        }
    }

    override suspend fun duplicateMealToDate(
        sourceMealId: String,
        targetDate: LocalDate,
        targetMealType: MealType,
    ) {
        val source = nutritionDao.getMealWithItems(sourceMealId) ?: return
        database.withTransaction {
            val existingMeals = nutritionDao.observeMealsByDate(targetDate).first()
            val targetMeal = existingMeals.firstOrNull { it.meal.mealType == targetMealType }?.meal
                ?: MealEntity(
                    id = UUID.randomUUID().toString(),
                    date = targetDate,
                    mealType = targetMealType,
                    loggedAt = Instant.now(),
                ).also { nutritionDao.upsertMeal(it) }

            val copiedItems = source.items.map { item ->
                item.copy(
                    id = UUID.randomUUID().toString(),
                    mealId = targetMeal.id,
                )
            }
            if (copiedItems.isNotEmpty()) {
                nutritionDao.upsertMealItems(copiedItems)
            }
        }
    }

    override suspend fun deleteMealItem(itemId: String) {
        nutritionDao.deleteMealItem(itemId)
    }

    override suspend fun deleteMeal(mealId: String) {
        nutritionDao.deleteMeal(mealId)
    }

    override fun observeMealTemplates(): Flow<List<MealTemplate>> {
        return nutritionDao.observeMealTemplates().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun saveMealTemplate(template: MealTemplate) {
        database.withTransaction {
            nutritionDao.upsertMealTemplate(
                MealTemplateEntity(
                    id = template.id,
                    name = template.name,
                    defaultMealType = template.defaultMealType,
                    notes = template.notes,
                    updatedAt = template.updatedAt,
                ),
            )
            nutritionDao.deleteTemplateItems(template.id)
            if (template.items.isNotEmpty()) {
                nutritionDao.upsertMealTemplateItems(
                    template.items.map { item ->
                        MealTemplateItemEntity(
                            id = item.id,
                            templateId = template.id,
                            foodId = item.foodId,
                            quantity = item.quantity,
                            unit = item.unit,
                            baseAmountGramsOrMl = item.baseAmountGramsOrMl,
                        )
                    },
                )
            }
        }
    }

    override suspend fun createTemplateFromMeal(mealId: String, templateName: String) {
        val source = nutritionDao.getMealWithItems(mealId) ?: return
        val templateId = UUID.randomUUID().toString()
        val templateItems = source.items.mapNotNull { item ->
            val fId = item.foodId ?: return@mapNotNull null
            MealTemplateItemEntity(
                id = UUID.randomUUID().toString(),
                templateId = templateId,
                foodId = fId,
                quantity = item.quantity,
                unit = item.unit,
                baseAmountGramsOrMl = item.baseAmountGramsOrMl,
            )
        }
        database.withTransaction {
            nutritionDao.upsertMealTemplate(
                MealTemplateEntity(
                    id = templateId,
                    name = templateName.trim().ifBlank { "Repas type" },
                    defaultMealType = source.meal.mealType,
                    notes = source.meal.notes,
                    updatedAt = Instant.now(),
                ),
            )
            if (templateItems.isNotEmpty()) {
                nutritionDao.upsertMealTemplateItems(templateItems)
            }
        }
    }

    override suspend fun applyMealTemplate(
        templateId: String,
        targetDate: LocalDate,
        targetMealType: MealType?,
    ) {
        val template = nutritionDao.getMealTemplateWithItems(templateId) ?: return
        val mealType = targetMealType ?: template.template.defaultMealType
        database.withTransaction {
            val existingMeals = nutritionDao.observeMealsByDate(targetDate).first()
            val targetMeal = existingMeals.firstOrNull { it.meal.mealType == mealType }?.meal
                ?: MealEntity(
                    id = UUID.randomUUID().toString(),
                    date = targetDate,
                    mealType = mealType,
                    loggedAt = Instant.now(),
                ).also { nutritionDao.upsertMeal(it) }

            val itemsToInsert = mutableListOf<MealItemEntity>()
            for (tItem in template.items) {
                val food = nutritionDao.getFoodWithServings(tItem.foodId)?.toDomain() ?: continue
                val snapshot = calculator.buildMealItemSnapshot(
                    mealId = targetMeal.id,
                    food = food,
                    quantity = tItem.baseAmountGramsOrMl,
                    unit = if (food.referenceUnit == NutritionReferenceUnit.MILLILITER) "ml" else "g",
                ).copy(
                    quantity = tItem.quantity,
                    unit = tItem.unit,
                )
                itemsToInsert += snapshot.toEntity()
            }
            if (itemsToInsert.isNotEmpty()) {
                nutritionDao.upsertMealItems(itemsToInsert)
            }
        }
    }

    override suspend fun deleteMealTemplate(templateId: String) {
        nutritionDao.deleteMealTemplate(templateId)
    }

    override fun observeActiveGoal(): Flow<NutritionGoal?> {
        return nutritionDao.observeActiveGoal().map { it?.toDomain() }
    }

    override suspend fun saveActiveGoal(goal: NutritionGoal) {
        database.withTransaction {
            nutritionDao.deactivateAllGoals()
            nutritionDao.upsertGoal(goal.copy(isActive = true).toEntity())
        }
    }

    override suspend fun getMealsInRange(fromDate: LocalDate, toDate: LocalDate): List<Meal> {
        return nutritionDao.getMealsInRange(fromDate, toDate).map { it.toDomain() }
    }

    override fun observeActiveRecipes(): Flow<List<Recipe>> {
        return nutritionDao.observeActiveRecipes().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun saveRecipe(recipe: Recipe) {
        database.withTransaction {
            nutritionDao.upsertRecipe(
                RecipeEntity(
                    id = recipe.id,
                    name = recipe.name,
                    servingsCount = recipe.servingsCount,
                    instructions = recipe.instructions,
                    tags = recipe.tags,
                    isArchived = recipe.isArchived,
                    updatedAt = recipe.updatedAt,
                ),
            )
            nutritionDao.deleteIngredientsForRecipe(recipe.id)
            if (recipe.ingredients.isNotEmpty()) {
                nutritionDao.upsertRecipeIngredients(
                    recipe.ingredients.map { ing ->
                        RecipeIngredientEntity(
                            id = ing.id,
                            recipeId = recipe.id,
                            foodId = ing.foodId,
                            quantity = ing.quantity,
                            unit = ing.unit,
                            baseAmountGramsOrMl = ing.baseAmountGramsOrMl,
                        )
                    },
                )
            }
        }
    }

    override suspend fun archiveRecipe(recipeId: String) {
        nutritionDao.setRecipeArchived(recipeId, true)
    }

    override suspend fun addRecipeToMeal(
        date: LocalDate,
        mealType: MealType,
        recipe: Recipe,
        servings: Double,
    ) {
        val foods = nutritionDao.observeActiveFoods().first().associate { it.food.id to it.toDomain() }
        database.withTransaction {
            val existingMeals = nutritionDao.observeMealsByDate(date).first()
            val meal = existingMeals.firstOrNull { it.meal.mealType == mealType }?.meal
                ?: MealEntity(
                    id = UUID.randomUUID().toString(),
                    date = date,
                    mealType = mealType,
                    loggedAt = Instant.now(),
                ).also { nutritionDao.upsertMeal(it) }

            val snapshot = calculator.buildRecipeMealItemSnapshot(
                mealId = meal.id,
                recipe = recipe,
                servingsConsumed = servings,
                foodsById = foods,
            )
            nutritionDao.upsertMealItem(snapshot.toEntity())
        }
    }
}
