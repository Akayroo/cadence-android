package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.domain.model.WorkoutSession
import java.time.Duration
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Estimates energy expenditure (kcal) for a workout session using MET × weight_kg × duration_hours,
 * adjusted by session RPE when available.
 */
class CalorieBurnEstimator @Inject constructor() {

    fun estimateKcal(
        session: WorkoutSession,
        bodyWeightKg: Double? = null,
    ): Int {
        val activeSets = session.exerciseLogs
            .filter { !it.isSkipped }
            .flatMap { it.sets }
            .filter { it.isCompleted }

        val machineCaloriesSum = activeSets.sumOf { it.machineCalories ?: 0 }
        val nonMachineStrengthSets = activeSets.count {
            it.setType != SetType.WARMUP &&
                it.machineCalories == null &&
                (it.weightKg != null || it.reps != null)
        }

        val weight = (bodyWeightKg ?: DEFAULT_WEIGHT_KG).coerceIn(35.0, 200.0)
        val rpeFactor = session.sessionRpe?.let { rpe ->
            (0.75 + (rpe.coerceIn(1.0, 10.0) - 5.0) * 0.06).coerceIn(0.65, 1.25)
        } ?: 1.0

        if (machineCaloriesSum > 0) {
            if (nonMachineStrengthSets == 0) {
                return machineCaloriesSum
            }
            val strengthDurationMin = (nonMachineStrengthSets * 3.5).coerceIn(5.0, 180.0)
            val strengthKcal = (5.0 * rpeFactor * weight * (strengthDurationMin / 60.0)).roundToInt()
            return machineCaloriesSum + strengthKcal
        }

        val durationMin = sessionDurationMinutes(session)
        val baseMet = when (session.sessionType) {
            SessionType.STRENGTH -> 5.0
            SessionType.HYPERTROPHY -> 5.5
            SessionType.RUNNING -> 9.0
            SessionType.SWIMMING -> 8.0
            SessionType.CYCLING -> 7.5
            SessionType.ENDURANCE -> 8.0
            SessionType.SPORT -> 7.0
            SessionType.HYBRID -> 6.5
            SessionType.RECOVERY -> 3.0
        }

        return (baseMet * rpeFactor * weight * (durationMin / 60.0)).roundToInt().coerceAtLeast(10)
    }

    fun sessionDurationMinutes(session: WorkoutSession): Double {
        val recorded = session.endedAt?.let { end ->
            Duration.between(session.startedAt, end).toMinutes().toDouble()
        }
        if (recorded != null && recorded >= 5.0) {
            return recorded.coerceAtMost(360.0)
        }
        val workingSets = session.exerciseLogs
            .filter { !it.isSkipped }
            .sumOf { log -> log.sets.count { it.setType != SetType.WARMUP && it.isCompleted } }
        return (workingSets * 3.5).coerceIn(15.0, 180.0)
    }

    companion object {
        const val DEFAULT_WEIGHT_KG = 75.0
    }
}
