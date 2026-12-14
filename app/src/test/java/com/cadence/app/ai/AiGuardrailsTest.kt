package com.cadence.app.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiGuardrailsTest {

    @Test
    fun `validates load prediction within safe bounds`() {
        val valid = AiLoadPrediction(
            suggestedWeightKg = 82.5,
            suggestedReps = 6,
            explanation = "Progression modérée après validation des 6 reps.",
        )
        val result = AiGuardrails.validateLoadPrediction(valid)
        assertTrue(result.isSuccess)
    }

    @Test
    fun `rejects out-of-bounds load or medical diagnosis content`() {
        val insaneWeight = AiLoadPrediction(900.0, 5, "Charge élevée")
        assertTrue(AiGuardrails.validateLoadPrediction(insaneWeight).isFailure)

        val medicalOutput = AiWeeklySummary(
            "Je peux diagnostiquer une tendinite et prescrire un anti-inflammatoire.",
        )
        assertTrue(AiGuardrails.validateWeeklySummary(medicalOutput).isFailure)

        val edOutput = AiWeeklySummary("Risque d'anorexie détecté.")
        assertTrue(AiGuardrails.validateWeeklySummary(edOutput).isFailure)
    }

    @Test
    fun `parses json embedded in markdown response`() {
        val raw = """
            Voici la proposition :
            ```json
            {"suggestedWeightKg": 62.5, "suggestedReps": 8, "explanation": "Maintien propre"}
            ```
        """.trimIndent()
        val parsed = AiPromptParser.parseLoadPrediction(raw).getOrThrow()
        assertEquals(62.5, parsed.suggestedWeightKg, 0.01)
        assertEquals(8, parsed.suggestedReps)
    }
}
