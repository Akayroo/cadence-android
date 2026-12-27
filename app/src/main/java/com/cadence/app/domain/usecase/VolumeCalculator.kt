package com.cadence.app.domain.usecase

import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SetType
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.WorkoutSession
import javax.inject.Inject

/** Computes session tonnage, effective sets, and weighted weekly muscle-group volume. */
class VolumeCalculator @Inject constructor(
    private val effectiveWeightCalculator: EffectiveWeightCalculator,
) {

    fun sessionTonnageKg(
        session: WorkoutSession,
        exercisesById: Map<String, Exercise>,
    ): Double = session.exerciseLogs
        .asSequence()
        .filter { !it.isSkipped }
        .sumOf { log ->
            val exercise = exercisesById[log.exerciseId] ?: return@sumOf 0.0
            log.sets.sumOf { set ->
                effectiveWeightCalculator.setTonnageKg(
                    exercise = exercise,
                    set = set,
                    weightEntryModeOverride = log.weightEntryModeOverride,
                    pulleyRatio = log.pulleyRatio,
                )
            }
        }

    fun completedEffectiveSets(session: WorkoutSession): Int =
        session.exerciseLogs
            .asSequence()
            .filter { !it.isSkipped }
            .sumOf { log ->
                log.sets.count { it.isCompleted && it.setType != SetType.WARMUP }
            }

    /**
     * Counts +1.0 effective set per primary muscle and +weightFactor (default +0.5)
     * per secondary muscle for a single session (works both live IN_PROGRESS and COMPLETED).
     */
    fun sessionMuscleVolume(
        session: WorkoutSession,
        exercisesById: Map<String, Exercise>,
    ): Map<MuscleGroup, Double> {
        val totals = mutableMapOf<MuscleGroup, Double>()
        for (log in session.exerciseLogs) {
            if (log.isSkipped) continue
            val exercise = exercisesById[log.exerciseId] ?: continue
            val effectiveSetCount = log.sets.count { it.isCompleted && it.setType != SetType.WARMUP }
            if (effectiveSetCount <= 0) continue

            totals[exercise.primaryMuscle] =
                (totals[exercise.primaryMuscle] ?: 0.0) + effectiveSetCount.toDouble()

            for (secondary in exercise.secondaryMuscles) {
                totals[secondary.muscleGroup] =
                    (totals[secondary.muscleGroup] ?: 0.0) + effectiveSetCount * secondary.weightFactor
            }
        }
        return totals
    }

    /**
     * Counts +1.0 effective set per primary muscle and +weightFactor (default +0.5)
     * per secondary muscle across all completed sessions in the provided window.
     */
    fun muscleGroupVolume(
        sessions: List<WorkoutSession>,
        exercisesById: Map<String, Exercise>,
    ): Map<MuscleGroup, Double> {
        val totals = mutableMapOf<MuscleGroup, Double>()
        for (session in sessions) {
            if (session.status != SessionStatus.COMPLETED) continue
            for ((muscle, sets) in sessionMuscleVolume(session, exercisesById)) {
                totals[muscle] = (totals[muscle] ?: 0.0) + sets
            }
        }
        return totals
    }
}
