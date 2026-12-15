package com.cadence.app.ui.screen.nutrition

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.R
import com.cadence.app.core.model.FoodSource
import com.cadence.app.core.model.MealType
import com.cadence.app.core.model.NutritionGoalType
import com.cadence.app.core.model.NutritionReferenceUnit
import com.cadence.app.data.serialization.FoodCsvImporter
import com.cadence.app.domain.model.DailyCheckIn
import com.cadence.app.domain.model.DailyNutritionSummary
import com.cadence.app.domain.model.Food
import com.cadence.app.domain.model.FoodServing
import com.cadence.app.domain.model.MacroTotals
import com.cadence.app.domain.model.Meal
import com.cadence.app.domain.model.MealTemplate
import com.cadence.app.domain.model.NutritionGoal
import com.cadence.app.domain.model.Recipe
import com.cadence.app.domain.model.RecipeIngredient
import com.cadence.app.domain.model.RecipeNutritionSummary
import com.cadence.app.domain.model.WorkoutSession
import com.cadence.app.domain.repository.DailyCheckInRepository
import com.cadence.app.domain.repository.NutritionRepository
import com.cadence.app.domain.repository.WorkoutRepository
import com.cadence.app.domain.usecase.CalorieBurnEstimator
import com.cadence.app.domain.usecase.NutritionCalculator
import com.cadence.app.domain.usecase.TrainingDayClassification
import com.cadence.app.domain.usecase.TrainingDayNutritionContext
import com.cadence.app.domain.usecase.TrainingNutritionAnalyzer
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NutritionUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val summary: DailyNutritionSummary = DailyNutritionSummary(
        date = LocalDate.now(),
        consumed = MacroTotals(),
        waterMl = 0,
        activeGoal = null,
        remainingKcal = null,
        remainingProteinG = null,
        remainingCarbsG = null,
        remainingFatG = null,
        remainingFiberG = null,
        remainingWaterMl = null,
    ),
    val meals: List<Meal> = emptyList(),
    val foods: List<Food> = emptyList(),
    val templates: List<MealTemplate> = emptyList(),
    val recentMeals: List<Meal> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    val trainingContext: TrainingDayNutritionContext? = null,
    val estimatedWorkoutKcal: Int = 0,
    val csvImportStatus: String? = null,
)

@HiltViewModel
class NutritionViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val nutritionRepository: NutritionRepository,
    private val dailyCheckInRepository: DailyCheckInRepository,
    private val workoutRepository: WorkoutRepository,
    private val nutritionCalculator: NutritionCalculator,
    private val trainingNutritionAnalyzer: TrainingNutritionAnalyzer,
    private val calorieBurnEstimator: CalorieBurnEstimator,
    private val foodCsvImporter: FoodCsvImporter,
) : ViewModel() {

    private val selectedDateState = MutableStateFlow(LocalDate.now())
    private val recentMealsState = MutableStateFlow<List<Meal>>(emptyList())
    private val csvStatusState = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val mealsFlow = selectedDateState.flatMapLatest { date ->
        nutritionRepository.observeMealsByDate(date)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val checkInFlow = selectedDateState.flatMapLatest { date ->
        dailyCheckInRepository.observeByDate(date)
    }

    val uiState: StateFlow<NutritionUiState> = combine(
        selectedDateState,
        mealsFlow,
        checkInFlow,
        nutritionRepository.observeActiveGoal(),
        nutritionRepository.observeActiveFoods(),
        nutritionRepository.observeMealTemplates(),
        recentMealsState,
        nutritionRepository.observeActiveRecipes(),
        workoutRepository.observeCompletedSessions(),
        csvStatusState,
    ) { values ->
        val date = values[0] as LocalDate
        @Suppress("UNCHECKED_CAST")
        val meals = values[1] as List<Meal>
        val checkIn = values[2] as DailyCheckIn?
        val goal = values[3] as NutritionGoal?
        @Suppress("UNCHECKED_CAST")
        val foods = values[4] as List<Food>
        @Suppress("UNCHECKED_CAST")
        val templates = values[5] as List<MealTemplate>
        @Suppress("UNCHECKED_CAST")
        val recentMeals = values[6] as List<Meal>
        @Suppress("UNCHECKED_CAST")
        val recipes = values[7] as List<Recipe>
        @Suppress("UNCHECKED_CAST")
        val sessions = values[8] as List<WorkoutSession>
        val csvStatus = values[9] as String?

        val summary = nutritionCalculator.calculateDailySummary(
            date = date,
            meals = meals,
            waterMl = checkIn?.waterMl ?: 0,
            goal = goal,
        )
        val trainingContext = trainingNutritionAnalyzer.classifyTrainingDay(
            date = date,
            sessions = sessions,
            meals = meals,
            goal = goal,
        )
        val workoutKcal = sessions
            .filter { it.date == date }
            .sumOf { calorieBurnEstimator.estimateKcal(it) }
        NutritionUiState(
            selectedDate = date,
            summary = summary,
            meals = meals,
            foods = foods,
            templates = templates,
            recentMeals = recentMeals,
            recipes = recipes,
            trainingContext = trainingContext,
            estimatedWorkoutKcal = workoutKcal,
            csvImportStatus = csvStatus,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NutritionUiState(),
    )

    init {
        viewModelScope.launch {
            nutritionRepository.ensureDefaultFoodsSeeded()
            recentMealsState.value = nutritionRepository.getRecentMealsBefore(selectedDateState.value)
        }
    }

    fun selectDate(date: LocalDate) {
        selectedDateState.value = date
        viewModelScope.launch {
            recentMealsState.value = nutritionRepository.getRecentMealsBefore(date)
        }
    }

    fun addWater(deltaMl: Int) {
        val date = selectedDateState.value
        viewModelScope.launch {
            val existing = dailyCheckInRepository.getByDate(date)
            val updated = existing?.copy(
                waterMl = (existing.waterMl + deltaMl).coerceAtLeast(0),
                updatedAt = Instant.now(),
            ) ?: DailyCheckIn(
                id = UUID.randomUUID().toString(),
                date = date,
                waterMl = deltaMl.coerceAtLeast(0),
                updatedAt = Instant.now(),
            )
            dailyCheckInRepository.upsert(updated)
        }
    }

    fun addFoodToMeal(
        mealType: MealType,
        food: Food,
        quantity: Double,
        unit: String,
        serving: FoodServing?,
    ) {
        val date = selectedDateState.value
        viewModelScope.launch {
            nutritionRepository.addFoodToMeal(
                date = date,
                mealType = mealType,
                food = food,
                quantity = quantity,
                unit = unit,
                serving = serving,
            )
        }
    }

    fun deleteMealItem(itemId: String) {
        viewModelScope.launch {
            nutritionRepository.deleteMealItem(itemId)
        }
    }

    fun duplicateMealToToday(sourceMealId: String, targetMealType: MealType) {
        val date = selectedDateState.value
        viewModelScope.launch {
            nutritionRepository.duplicateMealToDate(sourceMealId, date, targetMealType)
        }
    }

    fun saveMealAsTemplate(mealId: String, templateName: String) {
        viewModelScope.launch {
            nutritionRepository.createTemplateFromMeal(mealId, templateName)
        }
    }

    fun applyTemplate(templateId: String, targetMealType: MealType? = null) {
        val date = selectedDateState.value
        viewModelScope.launch {
            nutritionRepository.applyMealTemplate(templateId, date, targetMealType)
        }
    }

    fun deleteTemplate(templateId: String) {
        viewModelScope.launch {
            nutritionRepository.deleteMealTemplate(templateId)
        }
    }

    fun toggleFoodFavorite(food: Food) {
        viewModelScope.launch {
            nutritionRepository.setFoodFavorite(food.id, !food.isFavorite)
        }
    }

    fun archiveFood(foodId: String) {
        viewModelScope.launch {
            nutritionRepository.setFoodArchived(foodId, true)
        }
    }

    fun saveFood(
        existingId: String?,
        name: String,
        brand: String?,
        referenceUnit: NutritionReferenceUnit,
        kcalPer100: Double,
        proteinPer100: Double,
        carbsPer100: Double,
        fatPer100: Double,
        fiberPer100: Double?,
        isVerifiedByUser: Boolean,
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val existing = existingId?.let { nutritionRepository.getFoodById(it) }
            val food = Food(
                id = existing?.id ?: UUID.randomUUID().toString(),
                name = cleanName,
                brand = brand?.trim()?.takeIf { it.isNotEmpty() },
                barcode = existing?.barcode,
                source = existing?.source ?: FoodSource.USER,
                referenceAmount = existing?.referenceAmount ?: 100.0,
                referenceUnit = referenceUnit,
                densityGramsPerMl = existing?.densityGramsPerMl,
                kcalPer100 = kcalPer100.coerceAtLeast(0.0),
                proteinPer100 = proteinPer100.coerceAtLeast(0.0),
                carbsPer100 = carbsPer100.coerceAtLeast(0.0),
                fatPer100 = fatPer100.coerceAtLeast(0.0),
                fiberPer100 = fiberPer100?.coerceAtLeast(0.0),
                isFavorite = existing?.isFavorite ?: false,
                isVerifiedByUser = isVerifiedByUser,
                isArchived = false,
                notes = existing?.notes.orEmpty(),
                updatedAt = Instant.now(),
                servings = existing?.servings ?: emptyList(),
            )
            nutritionRepository.saveFood(food)
        }
    }

    fun saveGoal(
        goalType: NutritionGoalType,
        targetKcal: Int,
        targetProteinG: Int,
        targetCarbsG: Int,
        targetFatG: Int,
        targetFiberG: Int,
        targetWaterMl: Int,
    ) {
        viewModelScope.launch {
            val goal = NutritionGoal(
                id = UUID.randomUUID().toString(),
                startDate = LocalDate.now(),
                goalType = goalType,
                targetKcal = targetKcal.coerceAtLeast(500),
                targetProteinG = targetProteinG.coerceAtLeast(0),
                targetCarbsG = targetCarbsG.coerceAtLeast(0),
                targetFatG = targetFatG.coerceAtLeast(0),
                targetFiberG = targetFiberG.coerceAtLeast(0),
                targetWaterMl = targetWaterMl.coerceAtLeast(500),
                isActive = true,
                updatedAt = Instant.now(),
            )
            nutritionRepository.saveActiveGoal(goal)
        }
    }

    fun calculateRecipeNutrition(recipe: Recipe): RecipeNutritionSummary {
        val foodsById = uiState.value.foods.associateBy { it.id }
        return nutritionCalculator.calculateRecipeNutrition(recipe, foodsById)
    }

    fun saveRecipe(
        name: String,
        servingsCount: Double,
        ingredients: List<RecipeIngredient>,
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || ingredients.isEmpty()) return
        val recipeId = UUID.randomUUID().toString()
        val recipe = Recipe(
            id = recipeId,
            name = cleanName,
            servingsCount = servingsCount.coerceAtLeast(1.0),
            updatedAt = Instant.now(),
            ingredients = ingredients.map { it.copy(recipeId = recipeId) },
        )
        viewModelScope.launch {
            nutritionRepository.saveRecipe(recipe)
        }
    }

    fun addRecipeToToday(recipe: Recipe, mealType: MealType = MealType.LUNCH, servings: Double = 1.0) {
        val date = selectedDateState.value
        viewModelScope.launch {
            nutritionRepository.addRecipeToMeal(date, mealType, recipe, servings)
        }
    }

    fun archiveRecipe(recipeId: String) {
        viewModelScope.launch {
            nutritionRepository.archiveRecipe(recipeId)
        }
    }

    fun importFoodsCsv(uri: Uri) {
        viewModelScope.launch {
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error("Impossible de lire le CSV.")
                    val foods = foodCsvImporter.parseCsv(raw).getOrThrow()
                    foods.forEach { nutritionRepository.saveFood(it) }
                    foods.size
                }
            }
            csvStatusState.value = result.fold(
                onSuccess = { count -> context.getString(R.string.food_import_csv_result, count) },
                onFailure = { err -> err.message ?: "Erreur CSV" },
            )
        }
    }
}
