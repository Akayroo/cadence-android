package com.cadence.app.ai

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiAssistantsTest {

    @Test
    fun `NoAiAssistant always returns Disabled`() = runTest {
        val noAi = NoAiAssistant()
        val load = noAi.predictNextLoad(
            AiLoadPredictionRequest("Squat", "3x5 @ 100kg", 5, 8, 2),
        )
        val variant = noAi.suggestVariant(
            AiVariantRequest("Squat", listOf("Haltères"), "Manque de rack"),
        )
        val summary = noAi.summarizeWeek(
            AiWeeklySummaryRequest(3, 2400, 160, -0.1),
        )
        assertEquals(AiResult.Disabled, load)
        assertEquals(AiResult.Disabled, variant)
        assertEquals(AiResult.Disabled, summary)
    }

    @Test
    fun `CloudApiAiAssistant parses Gemini response and handles missing key without crash`() = runTest {
        val cloud = CloudApiAiAssistant()
        val geminiJson = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "text": "{\"suggestedWeightKg\": 102.5, \"suggestedReps\": 5, \"explanation\": \"Bonne régularité.\"}" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        val text = cloud.parseGeminiResponseText(geminiJson).getOrThrow()
        val parsed = AiPromptParser.parseLoadPrediction(text).getOrThrow()
        assertEquals(102.5, parsed.suggestedWeightKg, 0.01)

        val missingKeyResult = cloud.predictNextLoad(
            apiKey = "",
            model = "gemini-2.0-flash",
            request = AiLoadPredictionRequest("Squat", "3x5 @ 100kg", 5, 8, 2),
        )
        assertTrue(missingKeyResult is AiResult.Error)
    }

    @Test
    fun `RemoteLocalAiAssistant parses Ollama response and rejects invalid url cleanly`() = runTest {
        val local = RemoteLocalAiAssistant()
        val ollamaJson = """
            {"response": "{\"suggestedExerciseName\": \"Goblet Squat\", \"explanation\": \"Compatible haltères.\"}"}
        """.trimIndent()
        val text = local.parseOllamaResponseText(ollamaJson).getOrThrow()
        val parsed = AiPromptParser.parseVariantSuggestion(text).getOrThrow()
        assertEquals("Goblet Squat", parsed.suggestedExerciseName)

        val badUrlResult = local.suggestVariant(
            serverUrl = "not-a-url",
            model = "llama3.2",
            request = AiVariantRequest("Squat", listOf("Haltères"), "Pas de barre"),
        )
        assertTrue(badUrlResult is AiResult.Error)
    }
}
