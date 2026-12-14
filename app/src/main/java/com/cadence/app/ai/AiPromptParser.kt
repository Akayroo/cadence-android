package com.cadence.app.ai

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class LoadPredictionJson(
    val suggestedWeightKg: Double,
    val suggestedReps: Int,
    val explanation: String = "",
)

@Serializable
private data class VariantJson(
    val suggestedExerciseName: String,
    val explanation: String = "",
)

internal object AiPromptParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun buildLoadPrompt(request: AiLoadPredictionRequest): String = """
        Tu es un assistant d'entraînement sportif. Réponds UNIQUEMENT en JSON valide sans markdown :
        {"suggestedWeightKg": <nombre>, "suggestedReps": <entier>, "explanation": "<phrase courte en français>"}
        Ne donne aucun avis médical.
        Exercice: ${request.exerciseName}
        Historique récent: ${request.recentHistorySummary}
        Plage cible: ${request.targetRepsMin}-${request.targetRepsMax} reps
        Fatigue (1-5): ${request.fatigueLevel}
    """.trimIndent()

    fun buildVariantPrompt(request: AiVariantRequest): String = """
        Tu es un assistant d'entraînement sportif. Réponds UNIQUEMENT en JSON valide sans markdown :
        {"suggestedExerciseName": "<nom>", "explanation": "<phrase courte en français>"}
        Ne donne aucun avis médical.
        Exercice: ${request.exerciseName}
        Matériel disponible: ${request.availableEquipmentNames.joinToString(", ")}
        Raison: ${request.reason}
    """.trimIndent()

    fun buildWeeklySummaryPrompt(request: AiWeeklySummaryRequest): String = """
        Résume en 2-3 phrases factuelles et concises en français la semaine suivante sans aucun avis médical :
        Séances terminées: ${request.completedSessionsCount}
        Calories moyennes: ${request.avgKcal ?: "non renseigné"} kcal/j
        Protéines moyennes: ${request.avgProteinG ?: "non renseigné"} g/j
        Variation poids EWMA: ${request.ewmaWeightDeltaKg ?: "non renseigné"} kg
    """.trimIndent()

    fun parseLoadPrediction(rawText: String): Result<AiLoadPrediction> = runCatching {
        val cleaned = extractJsonObject(rawText)
        val dto = json.decodeFromString<LoadPredictionJson>(cleaned)
        AiGuardrails.validateLoadPrediction(
            AiLoadPrediction(
                suggestedWeightKg = dto.suggestedWeightKg,
                suggestedReps = dto.suggestedReps,
                explanation = dto.explanation,
            ),
        ).getOrThrow()
    }

    fun parseVariantSuggestion(rawText: String): Result<AiVariantSuggestion> = runCatching {
        val cleaned = extractJsonObject(rawText)
        val dto = json.decodeFromString<VariantJson>(cleaned)
        AiGuardrails.validateVariantSuggestion(
            AiVariantSuggestion(
                suggestedExerciseName = dto.suggestedExerciseName,
                explanation = dto.explanation,
            ),
        ).getOrThrow()
    }

    private fun extractJsonObject(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        require(start >= 0 && end > start) { "Réponse IA non structurée (JSON introuvable)." }
        return raw.substring(start, end + 1)
    }
}
