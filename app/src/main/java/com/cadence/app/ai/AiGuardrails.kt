package com.cadence.app.ai

/**
 * Strict safety guardrails for AI outputs:
 * - No medical diagnosis, injury prescription, or eating disorder advice.
 * - Numeric bounds on suggested weights and reps.
 * - Read-only: suggestions never mutate the Room database directly.
 */
object AiGuardrails {

    private val FORBIDDEN_TOPICS = listOf(
        "diagnostic",
        "diagnostiquer",
        "prescription",
        "prescrire",
        "anorexie",
        "boulimie",
        "trouble alimentaire",
        "avis médical",
        "médicament",
        "anti-inflammatoire",
    )

    fun containsForbiddenMedicalOrEdContent(text: String): Boolean {
        val lower = text.lowercase()
        return FORBIDDEN_TOPICS.any { keyword -> lower.contains(keyword) }
    }

    fun validateLoadPrediction(prediction: AiLoadPrediction): Result<AiLoadPrediction> = runCatching {
        require(!containsForbiddenMedicalOrEdContent(prediction.explanation)) {
            "Sortie IA bloquée par les garde-fous (contenu médical/nutritionnel sensible)."
        }
        require(prediction.suggestedWeightKg in 0.0..500.0) {
            "Charge suggérée hors bornes raisonnables (${prediction.suggestedWeightKg} kg)."
        }
        require(prediction.suggestedReps in 1..100) {
            "Répétitions suggérées hors bornes raisonnables (${prediction.suggestedReps})."
        }
        prediction.copy(explanation = prediction.explanation.trim().take(300))
    }

    fun validateVariantSuggestion(suggestion: AiVariantSuggestion): Result<AiVariantSuggestion> = runCatching {
        require(suggestion.suggestedExerciseName.isNotBlank()) { "Nom de variante vide." }
        require(!containsForbiddenMedicalOrEdContent(suggestion.explanation)) {
            "Sortie IA bloquée par les garde-fous (contenu médical sensible)."
        }
        suggestion.copy(
            suggestedExerciseName = suggestion.suggestedExerciseName.trim().take(100),
            explanation = suggestion.explanation.trim().take(300),
        )
    }

    fun validateWeeklySummary(summary: AiWeeklySummary): Result<AiWeeklySummary> = runCatching {
        require(summary.summaryText.isNotBlank()) { "Résumé IA vide." }
        require(!containsForbiddenMedicalOrEdContent(summary.summaryText)) {
            "Sortie IA bloquée par les garde-fous (contenu médical/nutritionnel sensible)."
        }
        summary.copy(summaryText = summary.summaryText.trim().take(800))
    }
}
