package com.cadence.app.domain.usecase

import com.cadence.app.domain.model.BodyMetric
import com.cadence.app.domain.model.WeightTrendPoint
import javax.inject.Inject

/** Computes 7-day / 14-day rolling averages and EWMA smoothed body weight. */
class WeightTrendCalculator @Inject constructor() {

    operator fun invoke(
        metrics: List<BodyMetric>,
        alpha: Double = DEFAULT_EWMA_ALPHA,
    ): List<WeightTrendPoint> {
        val weighted = metrics
            .filter { it.weightKg != null && it.weightKg > 0.0 }
            .sortedBy { it.date }

        if (weighted.isEmpty()) return emptyList()

        val safeAlpha = alpha.coerceIn(0.01, 1.0)
        var currentEwma = weighted.first().weightKg!!

        return weighted.mapIndexed { index, entry ->
            val raw = entry.weightKg!!
            currentEwma = if (index == 0) {
                raw
            } else {
                safeAlpha * raw + (1.0 - safeAlpha) * currentEwma
            }

            val window7Start = entry.date.minusDays(6)
            val window14Start = entry.date.minusDays(13)

            val avg7 = weighted
                .subList(0, index + 1)
                .filter { !it.date.isBefore(window7Start) }
                .map { it.weightKg!! }
                .average()

            val avg14 = weighted
                .subList(0, index + 1)
                .filter { !it.date.isBefore(window14Start) }
                .map { it.weightKg!! }
                .average()

            WeightTrendPoint(
                date = entry.date,
                rawWeightKg = raw,
                movingAvg7dKg = avg7,
                movingAvg14dKg = avg14,
                ewmaKg = currentEwma,
            )
        }
    }

    companion object {
        const val DEFAULT_EWMA_ALPHA = 0.12
    }
}
