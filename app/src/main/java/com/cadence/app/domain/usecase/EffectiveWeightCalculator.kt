package com.cadence.app.domain.usecase

import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.SetLog
import javax.inject.Inject
import kotlin.math.max

/** Computes effective load and tonnage for strength, dumbbell, and bodyweight sets. */
class EffectiveWeightCalculator @Inject constructor() {

    fun effectiveWeightKg(exercise: Exercise, set: SetLog): Double? {
        val entered = set.weightKg
        val bw = set.bodyWeightSnapshotKg
        return when (exercise.trackingType) {
            ExerciseTrackingType.WEIGHT_REPS,
            ExerciseTrackingType.WEIGHT_DISTANCE -> entered

            ExerciseTrackingType.BODYWEIGHT_REPS -> bw
            ExerciseTrackingType.WEIGHTED_BODYWEIGHT -> {
                if (bw == null && entered == null) null else (bw ?: 0.0) + (entered ?: 0.0)
            }

            ExerciseTrackingType.ASSISTED_BODYWEIGHT -> {
                if (bw == null) null else max(0.0, bw - (entered ?: 0.0))
            }

            ExerciseTrackingType.TIME,
            ExerciseTrackingType.DISTANCE_TIME -> null
        }
    }

    fun setTonnageKg(exercise: Exercise, set: SetLog): Double {
        if (!set.isCompleted || set.setType == SetType.WARMUP) return 0.0
        val reps = set.reps ?: return 0.0
        if (reps <= 0) return 0.0

        val baseWeight = effectiveWeightKg(exercise, set) ?: return 0.0
        val multiplier = if (exercise.weightEntryMode == WeightEntryMode.PER_DUMBBELL_BILATERAL) {
            2.0
        } else {
            1.0
        }
        return baseWeight * multiplier * reps
    }
}
