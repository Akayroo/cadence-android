package com.cadence.app.data.serialization

import com.cadence.app.data.local.entity.BodyMetricEntity
import com.cadence.app.data.local.entity.ExerciseEntity
import com.cadence.app.data.local.entity.FoodEntity
import com.cadence.app.data.local.entity.MealWithItems
import com.cadence.app.data.local.entity.WorkoutSessionWithLogs
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CsvExporter @Inject constructor() {

    fun exportWorkoutSetsCsv(
        workouts: List<WorkoutSessionWithLogs>,
        exercisesById: Map<String, ExerciseEntity>,
    ): String {
        val sb = StringBuilder()
        sb.appendLine(
            listOf(
                "session_id",
                "session_date",
                "session_name",
                "session_type",
                "session_status",
                "exercise_order",
                "exercise_id",
                "exercise_name",
                "primary_muscle",
                "set_number",
                "set_type",
                "reps",
                "weight_kg",
                "duration_seconds",
                "distance_meters",
                "incline_percent",
                "avg_speed_kmh",
                "machine_calories",
                "avg_heart_rate",
                "rir",
                "rest_seconds",
                "is_completed",
                "is_failed",
                "notes",
            ).joinToString(","),
        )

        val sortedWorkouts = workouts.sortedWith(
            compareByDescending<WorkoutSessionWithLogs> { it.session.date }
                .thenByDescending { it.session.startedAt },
        )

        for (workout in sortedWorkouts) {
            val session = workout.session
            val sortedLogs = workout.exerciseLogs.sortedBy { it.exerciseLog.orderIndex }
            for (logWithSets in sortedLogs) {
                val log = logWithSets.exerciseLog
                val exercise = exercisesById[log.exerciseId]
                val exerciseName = exercise?.name ?: log.exerciseId
                val primaryMuscle = exercise?.primaryMuscle?.name.orEmpty()
                val sortedSets = logWithSets.sets.sortedBy { it.setNumber }

                for (set in sortedSets) {
                    val row = listOf(
                        session.id,
                        session.date.toString(),
                        session.name,
                        session.sessionType.name,
                        session.status.name,
                        log.orderIndex.toString(),
                        log.exerciseId,
                        exerciseName,
                        primaryMuscle,
                        set.setNumber.toString(),
                        set.setType.name,
                        formatDouble(set.reps),
                        formatDouble(set.weightKg),
                        set.durationSeconds?.toString().orEmpty(),
                        formatDouble(set.distanceMeters),
                        formatDouble(set.inclinePercent),
                        formatDouble(set.avgSpeedKmh),
                        set.machineCalories?.toString().orEmpty(),
                        set.avgHeartRate?.toString().orEmpty(),
                        set.rir?.toString().orEmpty(),
                        set.restSeconds?.toString().orEmpty(),
                        set.isCompleted.toString(),
                        set.isFailed.toString(),
                        set.notes,
                    ).joinToString(",") { escapeCsvField(it) }
                    sb.appendLine(row)
                }
            }
        }
        return sb.toString()
    }

    fun exportBodyMetricsCsv(metrics: List<BodyMetricEntity>): String {
        val sb = StringBuilder()
        sb.appendLine(
            listOf(
                "id",
                "date",
                "weight_kg",
                "waist_cm",
                "arm_cm",
                "chest_cm",
                "thigh_cm",
                "calf_cm",
                "notes",
                "updated_at",
            ).joinToString(","),
        )

        val sorted = metrics.sortedWith(
            compareByDescending<BodyMetricEntity> { it.date }
                .thenByDescending { it.updatedAt },
        )

        for (metric in sorted) {
            val row = listOf(
                metric.id,
                metric.date.toString(),
                formatDouble(metric.weightKg),
                formatDouble(metric.waistCm),
                formatDouble(metric.armCm),
                formatDouble(metric.chestCm),
                formatDouble(metric.thighCm),
                formatDouble(metric.calfCm),
                metric.notes,
                metric.updatedAt.toString(),
            ).joinToString(",") { escapeCsvField(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun exportFoodsCsv(foods: List<FoodEntity>): String {
        val sb = StringBuilder()
        sb.appendLine(
            listOf(
                "id",
                "name",
                "brand",
                "barcode",
                "source",
                "reference_amount",
                "reference_unit",
                "kcal_per_100",
                "protein_per_100",
                "carbs_per_100",
                "fat_per_100",
                "fiber_per_100",
                "is_favorite",
                "is_verified_by_user",
                "updated_at",
            ).joinToString(","),
        )
        for (food in foods.sortedBy { it.name }) {
            val row = listOf(
                food.id,
                food.name,
                food.brand.orEmpty(),
                food.barcode.orEmpty(),
                food.source.name,
                formatDouble(food.referenceAmount),
                food.referenceUnit.name,
                formatDouble(food.kcalPer100),
                formatDouble(food.proteinPer100),
                formatDouble(food.carbsPer100),
                formatDouble(food.fatPer100),
                formatDouble(food.fiberPer100),
                food.isFavorite.toString(),
                food.isVerifiedByUser.toString(),
                food.updatedAt.toString(),
            ).joinToString(",") { escapeCsvField(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun exportNutritionDailyCsv(meals: List<MealWithItems>): String {
        val sb = StringBuilder()
        sb.appendLine("date,meals_count,kcal,protein_g,carbs_g,fat_g,fiber_g")
        val byDate = meals.groupBy { it.meal.date }.toSortedMap(compareByDescending { it })
        for ((date, dayMeals) in byDate) {
            val items = dayMeals.flatMap { it.items }
            val row = listOf(
                date.toString(),
                dayMeals.size.toString(),
                formatDouble(items.sumOf { it.kcalSnapshot }),
                formatDouble(items.sumOf { it.proteinSnapshot }),
                formatDouble(items.sumOf { it.carbsSnapshot }),
                formatDouble(items.sumOf { it.fatSnapshot }),
                formatDouble(items.sumOf { it.fiberSnapshot }),
            ).joinToString(",") { escapeCsvField(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    internal fun escapeCsvField(value: String): String {
        val needsQuotes = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        if (!needsQuotes) return value
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun formatDouble(value: Double?): String {
        if (value == null) return ""
        val rounded = String.format(Locale.US, "%.2f", value)
        return rounded.trimEnd('0').trimEnd('.')
    }
}
