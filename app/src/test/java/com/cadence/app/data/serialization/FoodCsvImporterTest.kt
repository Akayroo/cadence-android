package com.cadence.app.data.serialization

import com.cadence.app.core.model.FoodSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodCsvImporterTest {

    private val importer = FoodCsvImporter()

    @Test
    fun `parses semicolon csv with french decimal commas`() {
        val csv = """
            nom;marque;kcal;proteines;glucides;lipides;fibres
            Skyr nature;Yoplait;63,0;11,0;4,0;0,2;0
            "Beurre de cacahuète, crunchy";Bio;590;25;14;50;8,5
        """.trimIndent()

        val foods = importer.parseCsv(csv).getOrThrow()
        assertEquals(2, foods.size)
        assertEquals("Skyr nature", foods[0].name)
        assertEquals("Yoplait", foods[0].brand)
        assertEquals(FoodSource.CSV_IMPORT, foods[0].source)
        assertEquals(63.0, foods[0].kcalPer100, 0.01)
        assertEquals("Beurre de cacahuète, crunchy", foods[1].name)
        assertEquals(8.5, foods[1].fiberPer100 ?: 0.0, 0.01)
    }

    @Test
    fun `rejects empty csv`() {
        assertTrue(importer.parseCsv("   ").isFailure)
    }
}
