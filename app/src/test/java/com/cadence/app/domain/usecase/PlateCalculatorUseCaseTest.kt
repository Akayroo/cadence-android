package com.cadence.app.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateCalculatorUseCaseTest {

    private val useCase = PlateCalculatorUseCase()

    @Test
    fun `calculates standard 100kg olympic barbell breakdown`() {
        val result = useCase(targetWeightKg = 100.0, barbellWeightKg = 20.0)
        assertEquals(100.0, result.achievedWeightKg, 1e-6)
        assertEquals(0.0, result.remainderKg, 1e-6)
        assertEquals(listOf(PlateCount(20.0, 2)), result.platesPerSide)
    }

    @Test
    fun `returns empty plates when target is at or below barbell weight`() {
        val result = useCase(targetWeightKg = 15.0, barbellWeightKg = 20.0)
        assertTrue(result.platesPerSide.isEmpty())
        assertEquals(20.0, result.achievedWeightKg, 1e-6)
    }

    @Test
    fun `supports 15kg barbell and mixed plates`() {
        val result = useCase(targetWeightKg = 62.5, barbellWeightKg = 15.0)
        assertEquals(62.5, result.achievedWeightKg, 1e-6)
        assertEquals(0.0, result.remainderKg, 1e-6)
        assertEquals(
            listOf(
                PlateCount(20.0, 1),
                PlateCount(2.5, 1),
                PlateCount(1.25, 1),
            ),
            result.platesPerSide,
        )
    }

    @Test
    fun `reports remainder when target cannot be matched exactly with available plates`() {
        val result = useCase(targetWeightKg = 61.0, barbellWeightKg = 20.0)
        assertEquals(60.0, result.achievedWeightKg, 1e-6)
        assertEquals(1.0, result.remainderKg, 1e-6)
    }
}
