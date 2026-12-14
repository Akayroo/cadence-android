package com.cadence.app.ai

interface AiAssistant {
    suspend fun predictNextLoad(request: AiLoadPredictionRequest): AiResult<AiLoadPrediction>
    suspend fun suggestVariant(request: AiVariantRequest): AiResult<AiVariantSuggestion>
    suspend fun summarizeWeek(request: AiWeeklySummaryRequest): AiResult<AiWeeklySummary>
}
