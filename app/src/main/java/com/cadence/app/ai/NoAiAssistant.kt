package com.cadence.app.ai

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoAiAssistant @Inject constructor() : AiAssistant {
    override suspend fun predictNextLoad(request: AiLoadPredictionRequest): AiResult<AiLoadPrediction> =
        AiResult.Disabled

    override suspend fun suggestVariant(request: AiVariantRequest): AiResult<AiVariantSuggestion> =
        AiResult.Disabled

    override suspend fun summarizeWeek(request: AiWeeklySummaryRequest): AiResult<AiWeeklySummary> =
        AiResult.Disabled
}
