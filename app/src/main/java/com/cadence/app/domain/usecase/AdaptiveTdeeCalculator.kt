package com.cadence.app.domain.usecase

import com.cadence.app.domain.model.BodyMetric
import com.cadence.app.domain.model.Meal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.roundToInt

enum class TdeeConfidence {
    INSUFFICIENT_DATA,
    LOW,
    MEDIUM,
    HIGH,
}

data class AdaptiveTdeeEstimate(
    val estimatedTdeeKcal: Int?,
    val averageIntakeKcal: Int?,
    val ewmaStartKg: Double?,
    val ewmaEndKg: Double?,
    val loggedFoodDaysCount: Int,
    val weighInDaysCount: Int,
    val windowDays: Int,
    val confidence: TdeeConfidence,
    val explanation: String,
)

/**
 * Computes empirical adaptive TDEE over a 14-28 day window using:
 * TDEE = avg_kcal - ((EWMA_end - EWMA_start) * 7700) / delta_days
 */
class AdaptiveTdeeCalculator @Inject constructor(
    private val weightTrendCalculator: WeightTrendCalculator,
) {

    fun calculate(
        meals: List<Meal>,
        bodyMetrics: List<BodyMetric>,
        referenceDate: LocalDate = LocalDate.now(),
        windowDays: Int = 21,
    ): AdaptiveTdeeEstimate {
        val safeWindow = windowDays.coerceIn(14, 28)
        val startDate = referenceDate.minusDays(safeWindow.toLong() - 1)

        val kcalByDate = meals
            .filter { !it.date.isBefore(startDate) && !it.date.isAfter(referenceDate) }
            .groupBy { it.date }
            .mapValues { (_, dayMeals) -> dayMeals.sumOf { m -> m.items.sumOf { it.kcalSnapshot } } }
            .filterValues { it >= MIN_VALID_DAY_KCAL }

        val windowMetrics = bodyMetrics
            .filter { !it.date.isBefore(startDate) && !it.date.isAfter(referenceDate) }
            .filter { it.weightKg != null && it.weightKg > 0.0 }

        val loggedFoodDays = kcalByDate.size
        val weighInDays = windowMetrics.distinctBy { it.date }.size

        if (loggedFoodDays < MIN_FOOD_DAYS || weighInDays < MIN_WEIGH_INS) {
            return AdaptiveTdeeEstimate(
                estimatedTdeeKcal = null,
                averageIntakeKcal = if (loggedFoodDays > 0) kcalByDate.values.average().roundToInt() else null,
                ewmaStartKg = null,
                ewmaEndKg = null,
                loggedFoodDaysCount = loggedFoodDays,
                weighInDaysCount = weighInDays,
                windowDays = safeWindow,
                confidence = TdeeConfidence.INSUFFICIENT_DATA,
                explanation = "Données insuffisantes ($loggedFoodDays/$MIN_FOOD_DAYS j alimentaires, $weighInDays/$MIN_WEIGH_INS pesées sur $safeWindow j).",
            )
        }

        val ewmaSeries = weightTrendCalculator(windowMetrics)
        val startPoint = ewmaSeries.first()
        val endPoint = ewmaSeries.last()
        val deltaDays = ChronoUnit.DAYS.between(startPoint.date, endPoint.date).toInt().coerceAtLeast(1)

        val avgKcal = kcalByDate.values.average()
        val ewmaDeltaKg = endPoint.ewmaKg - startPoint.ewmaKg
        val rawTdee = avgKcal - ((ewmaDeltaKg * KCAL_PER_KG_BODY_WEIGHT) / deltaDays.toDouble())
        val boundedTdee = rawTdee.roundToInt().coerceIn(1000, 6000)

        val confidence = when {
            loggedFoodDays >= 18 && weighInDays >= 10 && deltaDays >= 14 -> TdeeConfidence.HIGH
            loggedFoodDays >= 13 && weighInDays >= 8 -> TdeeConfidence.MEDIUM
            else -> TdeeConfidence.LOW
        }

        return AdaptiveTdeeEstimate(
            estimatedTdeeKcal = boundedTdee,
            averageIntakeKcal = avgKcal.roundToInt(),
            ewmaStartKg = startPoint.ewmaKg,
            ewmaEndKg = endPoint.ewmaKg,
            loggedFoodDaysCount = loggedFoodDays,
            weighInDaysCount = weighInDays,
            windowDays = safeWindow,
            confidence = confidence,
            explanation = "Basé sur $loggedFoodDays j alimentaires (moy. ${avgKcal.roundToInt()} kcal/j) et $weighInDays pesées sur $deltaDays j.",
        )
    }

    companion object {
        const val MIN_FOOD_DAYS = 10
        const val MIN_WEIGH_INS = 6
        const val MIN_VALID_DAY_KCAL = 300.0
        const val KCAL_PER_KG_BODY_WEIGHT = 7700.0
    }
}
