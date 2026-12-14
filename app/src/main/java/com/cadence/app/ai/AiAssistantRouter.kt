package com.cadence.app.ai

import com.cadence.app.data.preferences.UserPreferences
import com.cadence.app.data.preferences.UserPreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

@Singleton
class AiAssistantRouter @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val noAiAssistant: NoAiAssistant,
    private val cloudApiAiAssistant: CloudApiAiAssistant,
    private val remoteLocalAiAssistant: RemoteLocalAiAssistant,
) : AiAssistant {

    override suspend fun predictNextLoad(request: AiLoadPredictionRequest): AiResult<AiLoadPrediction> {
        return route(
            onDisabled = { noAiAssistant.predictNextLoad(request) },
            onCloud = { prefs ->
                cloudApiAiAssistant.predictNextLoad(prefs.aiCloudApiKey, prefs.aiCloudModel, request)
            },
            onLocal = { prefs ->
                remoteLocalAiAssistant.predictNextLoad(prefs.aiLocalServerUrl, prefs.aiLocalModel, request)
            },
        )
    }

    override suspend fun suggestVariant(request: AiVariantRequest): AiResult<AiVariantSuggestion> {
        return route(
            onDisabled = { noAiAssistant.suggestVariant(request) },
            onCloud = { prefs ->
                cloudApiAiAssistant.suggestVariant(prefs.aiCloudApiKey, prefs.aiCloudModel, request)
            },
            onLocal = { prefs ->
                remoteLocalAiAssistant.suggestVariant(prefs.aiLocalServerUrl, prefs.aiLocalModel, request)
            },
        )
    }

    override suspend fun summarizeWeek(request: AiWeeklySummaryRequest): AiResult<AiWeeklySummary> {
        return route(
            onDisabled = { noAiAssistant.summarizeWeek(request) },
            onCloud = { prefs ->
                cloudApiAiAssistant.summarizeWeek(prefs.aiCloudApiKey, prefs.aiCloudModel, request)
            },
            onLocal = { prefs ->
                remoteLocalAiAssistant.summarizeWeek(prefs.aiLocalServerUrl, prefs.aiLocalModel, request)
            },
        )
    }

    private suspend fun <T> route(
        onDisabled: suspend () -> AiResult<T>,
        onCloud: suspend (UserPreferences) -> AiResult<T>,
        onLocal: suspend (UserPreferences) -> AiResult<T>,
    ): AiResult<T> {
        val prefs = preferencesRepository.userPreferences.first()
        return when (prefs.aiMode) {
            AiMode.DISABLED -> onDisabled()
            AiMode.CLOUD_API -> onCloud(prefs)
            AiMode.REMOTE_LOCAL -> onLocal(prefs)
        }
    }
}
