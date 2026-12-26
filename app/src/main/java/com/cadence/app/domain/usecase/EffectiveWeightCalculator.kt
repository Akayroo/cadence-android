package com.cadence.app.domain.usecase

import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.PulleyRatio
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.SetLog
import javax.inject.Inject
import kotlin.math.max

/** Computes effective load and tonnage for strength, dumbbell, cable pulley, and bodyweight sets. */
class EffectiveWeightCalculator @Inject constructor() {

    fun effectiveWeightKg(
        exercise: Exercise,
        set: SetLog,
        pulleyRatio: PulleyRatio? = null,
    ): Double? {
        val entered = set.weightKg
        val bw = set.bodyWeightSnapshotKg
        val pulleyFactor = if (pulleyRatio == PulleyRatio.DOUBLE_2_TO_1) 0.5 else 1.0
        return when (exercise.trackingType) {
            ExerciseTrackingType.WEIGHT_REPS,
            ExerciseTrackingType.WEIGHT_DISTANCE -> entered?.let { it * pulleyFactor }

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

    fun setTonnageKg(
        exercise: Exercise,
        set: SetLog,
        weightEntryModeOverride: WeightEntryMode? = null,
        pulleyRatio: PulleyRatio? = null,
    ): Double {
        if (!set.isCompleted || set.setType == SetType.WARMUP) return 0.0
        val repsLeft = set.reps ?: 0.0
        val repsRight = set.repsRight
        if (repsLeft <= 0.0 && (repsRight == null || repsRight <= 0.0)) return 0.0

        val baseWeight = effectiveWeightKg(exercise, set, pulleyRatio) ?: return 0.0
        val mode = weightEntryModeOverride ?: exercise.weightEntryMode
        return when (mode) {
            WeightEntryMode.PER_DUMBBELL_BILATERAL -> baseWeight * 2.0 * repsLeft
            WeightEntryMode.UNILATERAL_PER_SIDE -> {
                if (repsRight != null) {
                    baseWeight * (repsLeft.coerceAtLeast(0.0) + repsRight.coerceAtLeast(0.0))
                } else {
                    baseWeight * 2.0 * repsLeft
                }
            }
            WeightEntryMode.TOTAL_LOAD -> baseWeight * repsLeft
        }
    }
}
