package com.cadence.app.data.nutrition

import com.cadence.app.core.model.FoodSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenFoodFactsClientTest {

    private val client = OpenFoodFactsClient()

    @Test
    fun `parses valid Open Food Facts v2 response`() {
        val json = """
            {
              "status": 1,
              "product": {
                "product_name_fr": "Flocons d'avoine bio",
                "brands": "Bjorg, Autre",
                "nutriments": {
                  "energy-kcal_100g": 365.0,
                  "proteins_100g": 12.5,
                  "carbohydrates_100g": 58.0,
                  "fat_100g": 6.8,
                  "fiber_100g": 9.5
                }
              }
            }
        """.trimIndent()

        val food = client.parseProductJson("3229820019307", json).getOrThrow()
        assertEquals("Flocons d'avoine bio", food.name)
        assertEquals("Bjorg", food.brand)
        assertEquals("3229820019307", food.barcode)
        assertEquals(FoodSource.OPEN_FOOD_FACTS, food.source)
        assertEquals(365.0, food.kcalPer100, 0.01)
        assertEquals(12.5, food.proteinPer100, 0.01)
    }

    @Test
    fun `rejects missing product status`() {
        val json = """{"status":0}"""
        assertTrue(client.parseProductJson("000000", json).isFailure)
    }
}
