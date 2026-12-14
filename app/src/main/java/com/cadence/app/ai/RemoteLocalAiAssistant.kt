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
private data class OllamaRequest(
    val model: String,
    val prompt: String,
    val stream: Boolean = false,
)

@Serializable
private data class OllamaResponse(
    val response: String? = null,
)

/**
 * Local LAN assistant (Ollama / llama.cpp HTTP server on user's home network).
 */
@Singleton
class RemoteLocalAiAssistant @Inject constructor() {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun predictNextLoad(
        serverUrl: String,
        model: String,
        request: AiLoadPredictionRequest,
    ): AiResult<AiLoadPrediction> {
        val raw = generateText(serverUrl, model, AiPromptParser.buildLoadPrompt(request))
            .getOrElse { return AiResult.Error(it.message ?: "Serveur local inaccessible") }
        return AiPromptParser.parseLoadPrediction(raw).fold(
            onSuccess = { AiResult.Success(it) },
            onFailure = { AiResult.Error(it.message ?: "Réponse locale invalide") },
        )
    }

    suspend fun suggestVariant(
        serverUrl: String,
        model: String,
        request: AiVariantRequest,
    ): AiResult<AiVariantSuggestion> {
        val raw = generateText(serverUrl, model, AiPromptParser.buildVariantPrompt(request))
            .getOrElse { return AiResult.Error(it.message ?: "Serveur local inaccessible") }
        return AiPromptParser.parseVariantSuggestion(raw).fold(
            onSuccess = { AiResult.Success(it) },
            onFailure = { AiResult.Error(it.message ?: "Réponse locale invalide") },
        )
    }

    suspend fun summarizeWeek(
        serverUrl: String,
        model: String,
        request: AiWeeklySummaryRequest,
    ): AiResult<AiWeeklySummary> {
        val raw = generateText(serverUrl, model, AiPromptParser.buildWeeklySummaryPrompt(request))
            .getOrElse { return AiResult.Error(it.message ?: "Serveur local inaccessible") }
        return AiGuardrails.validateWeeklySummary(AiWeeklySummary(raw)).fold(
            onSuccess = { AiResult.Success(it) },
            onFailure = { AiResult.Error(it.message ?: "Réponse locale invalide") },
        )
    }

    internal suspend fun generateText(
        serverUrl: String,
        model: String,
        prompt: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = serverUrl.trim().trimEnd('/')
            require(base.startsWith("http://") || base.startsWith("https://")) {
                "URL serveur local invalide."
            }
            val cleanModel = model.trim().ifBlank { "llama3.2" }
            val endpoint = "$base/api/generate"
            val payload = json.encodeToString(
                OllamaRequest(model = cleanModel, prompt = prompt, stream = false),
            )
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5_000
                readTimeout = 12_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            try {
                connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                if (code !in 200..299) {
                    error("HTTP $code depuis le serveur local.")
                }
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseOllamaResponseText(body).getOrThrow()
            } finally {
                connection.disconnect()
            }
        }
    }

    internal fun parseOllamaResponseText(rawJson: String): Result<String> = runCatching {
        val response = json.decodeFromString<OllamaResponse>(rawJson)
        val text = response.response
        require(!text.isNullOrBlank()) { "Réponse vide du serveur local." }
        text
    }
}
