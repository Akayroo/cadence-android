package com.cadence.app.data.mapper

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
import com.cadence.app.domain.model.Food
import com.cadence.app.domain.model.FoodServing
import com.cadence.app.domain.model.Meal
import com.cadence.app.domain.model.MealItem
import com.cadence.app.domain.model.MealTemplate
import com.cadence.app.domain.model.MealTemplateItem
import com.cadence.app.domain.model.NutritionGoal
import com.cadence.app.domain.model.Recipe
import com.cadence.app.domain.model.RecipeIngredient

fun FoodServingEntity.toDomain(): FoodServing = FoodServing(
    id = id,
    foodId = foodId,
    label = label,
    quantity = quantity,
    unit = unit,
    equivalentBaseAmount = equivalentBaseAmount,
)

fun FoodServing.toEntity(): FoodServingEntity = FoodServingEntity(
    id = id,
    foodId = foodId,
    label = label,
    quantity = quantity,
    unit = unit,
    equivalentBaseAmount = equivalentBaseAmount,
)

fun FoodWithServings.toDomain(): Food = Food(
    id = food.id,
    name = food.name,
    brand = food.brand,
    barcode = food.barcode,
    source = food.source,
    referenceAmount = food.referenceAmount,
    referenceUnit = food.referenceUnit,
    densityGramsPerMl = food.densityGramsPerMl,
    kcalPer100 = food.kcalPer100,
    proteinPer100 = food.proteinPer100,
    carbsPer100 = food.carbsPer100,
    fatPer100 = food.fatPer100,
    fiberPer100 = food.fiberPer100,
    sugarsPer100 = food.sugarsPer100,
    starchPer100 = food.starchPer100,
    sodiumMgPer100 = food.sodiumMgPer100,
    potassiumMgPer100 = food.potassiumMgPer100,
    calciumMgPer100 = food.calciumMgPer100,
    ironMgPer100 = food.ironMgPer100,
    magnesiumMgPer100 = food.magnesiumMgPer100,
    zincMgPer100 = food.zincMgPer100,
    vitaminDUgPer100 = food.vitaminDUgPer100,
    isFavorite = food.isFavorite,
    isVerifiedByUser = food.isVerifiedByUser,
    isArchived = food.isArchived,
    notes = food.notes,
    updatedAt = food.updatedAt,
    servings = servings.map { it.toDomain() },
)

fun Food.toEntity(): FoodEntity = FoodEntity(
    id = id,
    name = name,
    brand = brand,
    barcode = barcode,
    source = source,
    referenceAmount = referenceAmount,
    referenceUnit = referenceUnit,
    densityGramsPerMl = densityGramsPerMl,
    kcalPer100 = kcalPer100,
    proteinPer100 = proteinPer100,
    carbsPer100 = carbsPer100,
    fatPer100 = fatPer100,
    fiberPer100 = fiberPer100,
    sugarsPer100 = sugarsPer100,
    starchPer100 = starchPer100,
    sodiumMgPer100 = sodiumMgPer100,
    potassiumMgPer100 = potassiumMgPer100,
    calciumMgPer100 = calciumMgPer100,
    ironMgPer100 = ironMgPer100,
    magnesiumMgPer100 = magnesiumMgPer100,
    zincMgPer100 = zincMgPer100,
    vitaminDUgPer100 = vitaminDUgPer100,
    isFavorite = isFavorite,
    isVerifiedByUser = isVerifiedByUser,
    isArchived = isArchived,
    notes = notes,
    updatedAt = updatedAt,
)

fun MealItemEntity.toDomain(): MealItem = MealItem(
    id = id,
    mealId = mealId,
    foodId = foodId,
    recipeId = recipeId,
    displayNameSnapshot = displayNameSnapshot,
    quantity = quantity,
    unit = unit,
    baseAmountGramsOrMl = baseAmountGramsOrMl,
    kcalSnapshot = kcalSnapshot,
    proteinSnapshot = proteinSnapshot,
    carbsSnapshot = carbsSnapshot,
    fatSnapshot = fatSnapshot,
    fiberSnapshot = fiberSnapshot,
    microsSnapshotJson = microsSnapshotJson,
    valueSource = valueSource,
)

fun MealItem.toEntity(): MealItemEntity = MealItemEntity(
    id = id,
    mealId = mealId,
    foodId = foodId,
    recipeId = recipeId,
    displayNameSnapshot = displayNameSnapshot,
    quantity = quantity,
    unit = unit,
    baseAmountGramsOrMl = baseAmountGramsOrMl,
    kcalSnapshot = kcalSnapshot,
    proteinSnapshot = proteinSnapshot,
    carbsSnapshot = carbsSnapshot,
    fatSnapshot = fatSnapshot,
    fiberSnapshot = fiberSnapshot,
    microsSnapshotJson = microsSnapshotJson,
    valueSource = valueSource,
)

fun MealWithItems.toDomain(): Meal = Meal(
    id = meal.id,
    date = meal.date,
    mealType = meal.mealType,
    loggedAt = meal.loggedAt,
    notes = meal.notes,
    items = items.map { it.toDomain() },
)

fun MealTemplateItemEntity.toDomain(): MealTemplateItem = MealTemplateItem(
    id = id,
    templateId = templateId,
    foodId = foodId,
    quantity = quantity,
    unit = unit,
    baseAmountGramsOrMl = baseAmountGramsOrMl,
)

fun MealTemplateWithItems.toDomain(): MealTemplate = MealTemplate(
    id = template.id,
    name = template.name,
    defaultMealType = template.defaultMealType,
    notes = template.notes,
    updatedAt = template.updatedAt,
    items = items.map { it.toDomain() },
)

fun NutritionGoalEntity.toDomain(): NutritionGoal = NutritionGoal(
    id = id,
    startDate = startDate,
    endDate = endDate,
    goalType = goalType,
    targetKcal = targetKcal,
    targetProteinG = targetProteinG,
    targetCarbsG = targetCarbsG,
    targetFatG = targetFatG,
    targetFiberG = targetFiberG,
    maxSodiumMg = maxSodiumMg,
    targetWaterMl = targetWaterMl,
    useTrainingDaySplit = useTrainingDaySplit,
    trainingDayKcalDelta = trainingDayKcalDelta,
    trainingDayCarbsDeltaG = trainingDayCarbsDeltaG,
    isActive = isActive,
    updatedAt = updatedAt,
)

fun NutritionGoal.toEntity(): NutritionGoalEntity = NutritionGoalEntity(
    id = id,
    startDate = startDate,
    endDate = endDate,
    goalType = goalType,
    targetKcal = targetKcal,
    targetProteinG = targetProteinG,
    targetCarbsG = targetCarbsG,
    targetFatG = targetFatG,
    targetFiberG = targetFiberG,
    maxSodiumMg = maxSodiumMg,
    targetWaterMl = targetWaterMl,
    useTrainingDaySplit = useTrainingDaySplit,
    trainingDayKcalDelta = trainingDayKcalDelta,
    trainingDayCarbsDeltaG = trainingDayCarbsDeltaG,
    isActive = isActive,
    updatedAt = updatedAt,
)

fun RecipeIngredientEntity.toDomain(): RecipeIngredient = RecipeIngredient(
    id = id,
    recipeId = recipeId,
    foodId = foodId,
    quantity = quantity,
    unit = unit,
    baseAmountGramsOrMl = baseAmountGramsOrMl,
)

fun RecipeWithIngredients.toDomain(): Recipe = Recipe(
    id = recipe.id,
    name = recipe.name,
    servingsCount = recipe.servingsCount,
    instructions = recipe.instructions,
    tags = recipe.tags,
    isArchived = recipe.isArchived,
    updatedAt = recipe.updatedAt,
    ingredients = ingredients.map { it.toDomain() },
)

