package com.cadence.app.ai

enum class AiMode {
    DISABLED,
    CLOUD_API,
    REMOTE_LOCAL,
}

data class AiLoadPredictionRequest(
    val exerciseName: String,
    val recentHistorySummary: String,
    val targetRepsMin: Int,
    val targetRepsMax: Int,
    val fatigueLevel: Int,
)

data class AiLoadPrediction(
    val suggestedWeightKg: Double,
    val suggestedReps: Int,
    val explanation: String,
)

data class AiVariantRequest(
    val exerciseName: String,
    val availableEquipmentNames: List<String>,
    val reason: String,
)

data class AiVariantSuggestion(
    val suggestedExerciseName: String,
    val explanation: String,
)

data class AiWeeklySummaryRequest(
    val completedSessionsCount: Int,
    val avgKcal: Int?,
    val avgProteinG: Int?,
    val ewmaWeightDeltaKg: Double?,
)

data class AiWeeklySummary(
    val summaryText: String,
)

sealed interface AiResult<out T> {
    data object Disabled : AiResult<Nothing>
    data class Success<T>(val data: T, val requiresManualValidation: Boolean = true) : AiResult<T>
    data class Error(val message: String) : AiResult<Nothing>
}
