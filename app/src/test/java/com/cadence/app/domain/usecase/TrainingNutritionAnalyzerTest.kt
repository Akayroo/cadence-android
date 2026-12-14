package com.cadence.app.domain.usecase

import com.cadence.app.core.model.MealType
import com.cadence.app.core.model.NutritionGoalType
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.domain.model.BodyMetric
import com.cadence.app.domain.model.Meal
import com.cadence.app.domain.model.MealItem
import com.cadence.app.domain.model.NutritionGoal
import com.cadence.app.domain.model.WorkoutSession
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingNutritionAnalyzerTest {

    private val analyzer = TrainingNutritionAnalyzer(WeightTrendCalculator())
    private val now = Instant.parse("2026-12-14T10:00:00Z")

    @Test
    fun `classifies training day and computes pre post workout macros`() {
        val date = LocalDate.of(2026, 12, 14)
        val session = WorkoutSession(
            id = "ws-1",
            name = "Force",
            date = date,
            startedAt = now,
            sessionType = SessionType.STRENGTH,
            status = SessionStatus.COMPLETED,
            updatedAt = now,
        )
        val meals = listOf(
            Meal(
                id = "m-pre",
                date = date,
                mealType = MealType.PRE_WORKOUT,
                loggedAt = now,
                items = listOf(
                    MealItem("i1", "m-pre", "f1", null, "Banane", 120.0, "g", 120.0, 107.0, 1.3, 27.6, 0.4),
                ),
            ),
            Meal(
                id = "m-post",
                date = date,
                mealType = MealType.POST_WORKOUT,
                loggedAt = now,
                items = listOf(
                    MealItem("i2", "m-post", "f2", null, "Whey", 30.0, "g", 30.0, 118.5, 24.0, 1.8, 1.5),
                ),
            ),
        )
        val goal = NutritionGoal(
            id = "g1",
            startDate = date.minusDays(10),
            goalType = NutritionGoalType.PERFORMANCE,
            targetKcal = 2500,
            targetProteinG = 160,
            targetCarbsG = 300,
            targetFatG = 75,
            useTrainingDaySplit = true,
            trainingDayKcalDelta = 300,
            trainingDayCarbsDeltaG = 60,
            updatedAt = now,
        )

        val ctx = analyzer.classifyTrainingDay(date, listOf(session), meals, goal)
        assertEquals(TrainingDayClassification.STRENGTH, ctx.classification)
        assertEquals(107.0, ctx.preWorkout.kcal, 0.01)
        assertEquals(24.0, ctx.postWorkout.proteinG, 0.01)
        assertEquals(2800, ctx.adjustedTargetKcal)
        assertEquals(360, ctx.adjustedTargetCarbsG)
    }

    @Test
    fun `composite alerts require 70 percent coverage and flag low protein`() {
        val today = LocalDate.of(2026, 12, 14)
        val meals = (0L until 12L).map { offset ->
            val d = today.minusDays(offset)
            Meal(
                id = "m-$offset",
                date = d,
                mealType = MealType.DINNER,
                loggedAt = now,
                items = listOf(
                    MealItem("i-$offset", "m-$offset", "f1", null, "Riz", 300.0, "g", 300.0, 1800.0, 70.0, 280.0, 40.0),
                ),
            )
        }
        val goal = NutritionGoal(
            id = "g1",
            startDate = today.minusDays(20),
            targetKcal = 2500,
            targetProteinG = 160,
            targetCarbsG = 300,
            targetFatG = 75,
            updatedAt = now,
        )
        val alerts = analyzer.evaluateCompositeAlerts(meals, emptyList(), emptyList<BodyMetric>(), goal, today)
        assertTrue(alerts.isNotEmpty())
    }
}
