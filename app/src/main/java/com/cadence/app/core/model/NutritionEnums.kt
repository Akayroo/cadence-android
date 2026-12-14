package com.cadence.app.core.model

enum class FoodSource {
    MANUAL,
    CSV_IMPORT,
    JSON_IMPORT,
    OPEN_FOOD_FACTS,
    USER,
}

enum class NutritionReferenceUnit {
    GRAM,
    MILLILITER,
}

enum class MealType {
    BREAKFAST,
    LUNCH,
    DINNER,
    SNACK,
    PRE_WORKOUT,
    POST_WORKOUT,
}

enum class ValueSource {
    DATABASE,
    ESTIMATED,
    USER_CORRECTED,
}

enum class NutritionGoalType {
    BULK,
    MAINTENANCE,
    CUT,
    PERFORMANCE,
    RECOMPOSITION,
}
