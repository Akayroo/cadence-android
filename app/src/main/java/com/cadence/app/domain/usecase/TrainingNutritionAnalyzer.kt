package com.cadence.app.domain.usecase

import com.cadence.app.core.model.MealType
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.domain.model.BodyMetric
import com.cadence.app.domain.model.MacroTotals
import com.cadence.app.domain.model.Meal
import com.cadence.app.domain.model.NutritionGoal
import com.cadence.app.domain.model.WorkoutSession
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt

enum class TrainingDayClassification {
    REST,
    STRENGTH,
    HYPERTROPHY,
    ENDURANCE,
    CARDIO,
    SPORT,
}

data class TrainingDayNutritionContext(
    val date: LocalDate,
    val classification: TrainingDayClassification,
    val sessionsCount: Int,
    val preWorkout: MacroTotals,
    val postWorkout: MacroTotals,
    val adjustedTargetKcal: Int?,
    val adjustedTargetCarbsG: Int?,
)

data class NutritionTrendWindow(
    val days: Int,
    val loggedDaysCount: Int,
    val avgKcal: Int,
    val avgProteinG: Int,
    val completedSessionsCount: Int,
    val ewmaDeltaKg: Double?,
)

data class CompositeAlert(
    val title: String,
    val detail: String,
)

class TrainingNutritionAnalyzer @Inject constructor(
    private val weightTrendCalculator: WeightTrendCalculator,
) {

    fun classifyTrainingDay(
        date: LocalDate,
        sessions: List<WorkoutSession>,
        meals: List<Meal>,
        goal: NutritionGoal?,
    ): TrainingDayNutritionContext {
        val daySessions = sessions.filter {
            it.date == date && it.status != SessionStatus.CANCELLED
        }
        val classification = when {
            daySessions.isEmpty() -> TrainingDayClassification.REST
            daySessions.any { it.sessionType == SessionType.STRENGTH } -> TrainingDayClassification.STRENGTH
            daySessions.any { it.sessionType == SessionType.HYPERTROPHY } -> TrainingDayClassification.HYPERTROPHY
            daySessions.any {
                it.sessionType == SessionType.RUNNING ||
                    it.sessionType == SessionType.SWIMMING ||
                    it.sessionType == SessionType.CYCLING
            } -> TrainingDayClassification.CARDIO
            daySessions.any { it.sessionType == SessionType.ENDURANCE } -> TrainingDayClassification.ENDURANCE
            daySessions.any { it.sessionType == SessionType.SPORT } -> TrainingDayClassification.SPORT
            else -> TrainingDayClassification.HYPERTROPHY
        }

        val dayMeals = meals.filter { it.date == date }
        val preMeals = dayMeals.filter { it.mealType == MealType.PRE_WORKOUT }
        val postMeals = dayMeals.filter { it.mealType == MealType.POST_WORKOUT }

        val isTraining = classification != TrainingDayClassification.REST
        val adjustedKcal = goal?.let {
            if (it.useTrainingDaySplit && isTraining) it.targetKcal + it.trainingDayKcalDelta else it.targetKcal
        }
        val adjustedCarbs = goal?.let {
            if (it.useTrainingDaySplit && isTraining) it.targetCarbsG + it.trainingDayCarbsDeltaG else it.targetCarbsG
        }

        return TrainingDayNutritionContext(
            date = date,
            classification = classification,
            sessionsCount = daySessions.size,
            preWorkout = sumMeals(preMeals),
            postWorkout = sumMeals(postMeals),
            adjustedTargetKcal = adjustedKcal,
            adjustedTargetCarbsG = adjustedCarbs,
        )
    }

    fun computeTrendWindow(
        windowDays: Int,
        meals: List<Meal>,
        sessions: List<WorkoutSession>,
        bodyMetrics: List<BodyMetric>,
        referenceDate: LocalDate = LocalDate.now(),
    ): NutritionTrendWindow {
        val startDate = referenceDate.minusDays(windowDays.toLong() - 1)
        val dayKcal = meals
            .filter { !it.date.isBefore(startDate) && !it.date.isAfter(referenceDate) }
            .groupBy { it.date }
            .mapValues { (_, ms) -> sumMeals(ms) }
            .filterValues { it.kcal >= AdaptiveTdeeCalculator.MIN_VALID_DAY_KCAL }

        val loggedCount = dayKcal.size
        val avgKcal = if (loggedCount > 0) dayKcal.values.map { it.kcal }.average().roundToInt() else 0
        val avgProt = if (loggedCount > 0) dayKcal.values.map { it.proteinG }.average().roundToInt() else 0

        val completedWorkouts = sessions.count {
            it.status == SessionStatus.COMPLETED &&
                !it.date.isBefore(startDate) &&
                !it.date.isAfter(referenceDate)
        }

        val windowMetrics = bodyMetrics.filter {
            !it.date.isBefore(startDate) && !it.date.isAfter(referenceDate)
        }
        val ewma = weightTrendCalculator(windowMetrics)
        val ewmaDelta = if (ewma.size >= 2) ewma.last().ewmaKg - ewma.first().ewmaKg else null

        return NutritionTrendWindow(
            days = windowDays,
            loggedDaysCount = loggedCount,
            avgKcal = avgKcal,
            avgProteinG = avgProt,
            completedSessionsCount = completedWorkouts,
            ewmaDeltaKg = ewmaDelta,
        )
    }

    /**
     * Generates composite alerts only when data coverage >= 70% over >= 14 days.
     */
    fun evaluateCompositeAlerts(
        meals: List<Meal>,
        sessions: List<WorkoutSession>,
        bodyMetrics: List<BodyMetric>,
        goal: NutritionGoal?,
        referenceDate: LocalDate = LocalDate.now(),
    ): List<CompositeAlert> {
        val window14 = computeTrendWindow(14, meals, sessions, bodyMetrics, referenceDate)
        val coverage = window14.loggedDaysCount / 14.0
        if (coverage < 0.70) return emptyList()

        val alerts = mutableListOf<CompositeAlert>()
        val ewmaDelta = window14.ewmaDeltaKg

        if (goal != null && window14.avgKcal < goal.targetKcal - 400 && ewmaDelta != null && ewmaDelta < -1.0) {
            alerts += CompositeAlert(
                title = "Déficit calorique marqué sur 14 j",
                detail = "Moyenne ${window14.avgKcal} kcal/j (cible ${goal.targetKcal}) avec baisse EWMA de ${String.format("%.1f", -ewmaDelta)} kg. Surveillez la récupération et la force.",
            )
        }

        if (goal != null && window14.avgProteinG < (goal.targetProteinG * 0.80)) {
            alerts += CompositeAlert(
                title = "Apport protéique bas sur 14 j",
                detail = "Moyenne ${window14.avgProteinG} g/j vs cible ${goal.targetProteinG} g/j.",
            )
        }

        return alerts
    }

    private fun sumMeals(meals: List<Meal>): MacroTotals {
        val items = meals.flatMap { it.items }
        return MacroTotals(
            kcal = items.sumOf { it.kcalSnapshot },
            proteinG = items.sumOf { it.proteinSnapshot },
            carbsG = items.sumOf { it.carbsSnapshot },
            fatG = items.sumOf { it.fatSnapshot },
            fiberG = items.sumOf { it.fiberSnapshot },
        )
    }
}
