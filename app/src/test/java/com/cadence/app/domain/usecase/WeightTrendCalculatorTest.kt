package com.cadence.app.domain.usecase

import com.cadence.app.domain.model.BodyMetric
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightTrendCalculatorTest {

    private val calculator = WeightTrendCalculator()

    @Test
    fun `computes rolling averages and EWMA with alpha 0_12`() {
        val now = Instant.parse("2026-12-11T08:00:00Z")
        val d0 = LocalDate.of(2026, 12, 1)
        val metrics = listOf(
            BodyMetric("m1", d0, weightKg = 80.0, updatedAt = now),
            BodyMetric("m2", d0.plusDays(1), weightKg = 81.0, updatedAt = now),
            BodyMetric("m3", d0.plusDays(2), weightKg = 80.5, updatedAt = now),
        )

        val points = calculator(metrics, alpha = 0.12)
        assertEquals(3, points.size)

        // Day 0: EWMA = 80.0, avg7 = 80.0
        assertEquals(80.0, points[0].ewmaKg, 1e-6)
        assertEquals(80.0, points[0].movingAvg7dKg, 1e-6)

        // Day 1: EWMA = 0.12 * 81.0 + 0.88 * 80.0 = 80.12, avg7 = 80.5
        assertEquals(80.12, points[1].ewmaKg, 1e-6)
        assertEquals(80.5, points[1].movingAvg7dKg, 1e-6)

        // Day 2: EWMA = 0.12 * 80.5 + 0.88 * 80.12 = 80.1656
        assertEquals(80.1656, points[2].ewmaKg, 1e-6)
        assertEquals(80.5, points[2].movingAvg14dKg, 1e-6)
    }

    @Test
    fun `returns empty list when no weights present`() {
        val now = Instant.parse("2026-12-11T08:00:00Z")
        val result = calculator(listOf(BodyMetric("m1", LocalDate.now(), weightKg = null, updatedAt = now)))
        assertTrue(result.isEmpty())
    }
}
