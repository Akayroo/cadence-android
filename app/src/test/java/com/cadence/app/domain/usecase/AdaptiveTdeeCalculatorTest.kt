package com.cadence.app.domain.usecase

import com.cadence.app.core.model.MealType
import com.cadence.app.domain.model.BodyMetric
import com.cadence.app.domain.model.Meal
import com.cadence.app.domain.model.MealItem
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AdaptiveTdeeCalculatorTest {

    private val calculator = AdaptiveTdeeCalculator(WeightTrendCalculator())
    private val now = Instant.parse("2026-12-14T10:00:00Z")

    @Test
    fun `returns insufficient data when below minimum thresholds`() {
        val today = LocalDate.of(2026, 12, 14)
        val result = calculator.calculate(
            meals = emptyList(),
            bodyMetrics = emptyList(),
            referenceDate = today,
        )
        assertNull(result.estimatedTdeeKcal)
        assertEquals(TdeeConfidence.INSUFFICIENT_DATA, result.confidence)
    }

    @Test
    fun `calculates empirical tdee when sufficient food days and weigh-ins exist`() {
        val today = LocalDate.of(2026, 12, 14)
        val meals = (0L until 15L).map { offset ->
            val date = today.minusDays(offset)
            Meal(
                id = "m-$offset",
                date = date,
                mealType = MealType.LUNCH,
                loggedAt = now,
                items = listOf(
                    MealItem(
                        id = "i-$offset",
                        mealId = "m-$offset",
                        foodId = "f-1",
                        displayNameSnapshot = "Repas",
                        quantity = 100.0,
                        unit = "g",
                        baseAmountGramsOrMl = 100.0,
                        kcalSnapshot = 2200.0,
                        proteinSnapshot = 150.0,
                        carbsSnapshot = 220.0,
                        fatSnapshot = 70.0,
                    ),
                ),
            )
        }
        val metrics = (0L until 15L step 2L).map { offset ->
            BodyMetric(
                id = "bm-$offset",
                date = today.minusDays(14L - offset),
                weightKg = 76.0 - (offset * 0.05),
                updatedAt = now,
            )
        }

        val estimate = calculator.calculate(
            meals = meals,
            bodyMetrics = metrics,
            referenceDate = today,
            windowDays = 21,
        )
        assertNotNull(estimate.estimatedTdeeKcal)
        assertEquals(2200, estimate.averageIntakeKcal)
        // Since weight decreased slightly while eating 2200 kcal, estimated TDEE must exceed 2200.
        assertEquals(true, (estimate.estimatedTdeeKcal ?: 0) > 2200)
    }
}
