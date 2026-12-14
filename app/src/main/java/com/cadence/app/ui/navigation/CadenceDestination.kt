package com.cadence.app.ui.navigation

import kotlinx.serialization.Serializable

sealed interface CadenceDestination {
    @Serializable
    data object HomeRoute : CadenceDestination

    @Serializable
    data object TrainingRoute : CadenceDestination

    @Serializable
    data object ProgressRoute : CadenceDestination

    @Serializable
    data object SettingsRoute : CadenceDestination

    @Serializable
    data object ExerciseListRoute : CadenceDestination

    @Serializable
    data class ExerciseDetailRoute(val exerciseId: String) : CadenceDestination

    @Serializable
    data class ExerciseEditRoute(val exerciseId: String? = null) : CadenceDestination

    @Serializable
    data object EquipmentRoute : CadenceDestination

    @Serializable
    data object ActiveWorkoutRoute : CadenceDestination

    @Serializable
    data object HistoryRoute : CadenceDestination

    @Serializable
    data class HistoryDetailRoute(val sessionId: String) : CadenceDestination

    @Serializable
    data object RoutineListRoute : CadenceDestination

    @Serializable
    data class RoutineDetailRoute(val routineId: String) : CadenceDestination

    @Serializable
    data object GarminSyncRoute : CadenceDestination

    @Serializable
    data object BackupRoute : CadenceDestination

    @Serializable
    data object WorkoutGeneratorRoute : CadenceDestination

    @Serializable
    data object NutritionRoute : CadenceDestination

    @Serializable
    data object FoodLibraryRoute : CadenceDestination

    @Serializable
    data object NutritionGoalRoute : CadenceDestination

    @Serializable
    data object MealTemplatesRoute : CadenceDestination

    @Serializable
    data object RecipesRoute : CadenceDestination

    @Serializable
    data object BarcodeScannerRoute : CadenceDestination

    @Serializable
    data object NutritionInsightsRoute : CadenceDestination
}
