package com.cadence.app.ai

import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class GeminiRequest(
    val contents: List<GeminiContent>,
)

@Serializable
private data class GeminiContent(
    val parts: List<GeminiPart>,
)

@Serializable
private data class GeminiPart(
    val text: String,
)

@Serializable
private data class GeminiResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
)

@Serializable
private data class GeminiCandidate(
    val content: GeminiContent? = null,
)

/**
 * Opt-in Cloud API assistant (Gemini REST API with user-supplied API key).
 * Never stores credentials in code; fails gracefully when offline.
 */
@Singleton
class CloudApiAiAssistant @Inject constructor() {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun predictNextLoad(
        apiKey: String,
        model: String,
        request: AiLoadPredictionRequest,
    ): AiResult<AiLoadPrediction> {
        val raw = generateText(apiKey, model, AiPromptParser.buildLoadPrompt(request))
            .getOrElse { return AiResult.Error(it.message ?: "Erreur API Cloud") }
        return AiPromptParser.parseLoadPrediction(raw).fold(
            onSuccess = { AiResult.Success(it) },
            onFailure = { AiResult.Error(it.message ?: "Réponse IA invalide") },
        )
    }

    suspend fun suggestVariant(
        apiKey: String,
        model: String,
        request: AiVariantRequest,
    ): AiResult<AiVariantSuggestion> {
        val raw = generateText(apiKey, model, AiPromptParser.buildVariantPrompt(request))
            .getOrElse { return AiResult.Error(it.message ?: "Erreur API Cloud") }
        return AiPromptParser.parseVariantSuggestion(raw).fold(
            onSuccess = { AiResult.Success(it) },
            onFailure = { AiResult.Error(it.message ?: "Réponse IA invalide") },
        )
    }

    suspend fun summarizeWeek(
        apiKey: String,
        model: String,
        request: AiWeeklySummaryRequest,
    ): AiResult<AiWeeklySummary> {
        val raw = generateText(apiKey, model, AiPromptParser.buildWeeklySummaryPrompt(request))
            .getOrElse { return AiResult.Error(it.message ?: "Erreur API Cloud") }
        return AiGuardrails.validateWeeklySummary(AiWeeklySummary(raw)).fold(
            onSuccess = { AiResult.Success(it) },
            onFailure = { AiResult.Error(it.message ?: "Réponse IA invalide") },
        )
    }

    internal suspend fun generateText(
        apiKey: String,
        model: String,
        prompt: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            require(cleanKey.isNotEmpty()) { "Clé API Cloud manquante." }
            val cleanModel = model.trim().ifBlank { "gemini-2.0-flash" }
            val endpoint =
                "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$cleanKey"
            val payload = json.encodeToString(
                GeminiRequest(contents = listOf(GeminiContent(parts = listOf(GeminiPart(prompt))))),
            )
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8_000
                readTimeout = 10_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            try {
                connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                if (code !in 200..299) {
                    error("HTTP $code depuis l'API Cloud.")
                }
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseGeminiResponseText(body).getOrThrow()
            } finally {
                connection.disconnect()
            }
        }
    }

    internal fun parseGeminiResponseText(rawJson: String): Result<String> = runCatching {
        val response = json.decodeFromString<GeminiResponse>(rawJson)
        val text = response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text
        require(!text.isNullOrBlank()) { "Réponse vide de l'API Cloud." }
        text
    }
}
