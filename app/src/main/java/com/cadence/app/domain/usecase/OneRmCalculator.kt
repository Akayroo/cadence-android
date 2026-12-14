package com.cadence.app.domain.usecase

import com.cadence.app.core.model.OneRmFormula
import com.cadence.app.core.model.SetType
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.SetLog
import javax.inject.Inject

/** Estimates 1-Repetition Maximum using Epley or Brzycki formulas. */
class OneRmCalculator @Inject constructor(
    private val effectiveWeightCalculator: EffectiveWeightCalculator,
) {

    fun estimate1Rm(
        weightKg: Double,
        reps: Int,
        formula: OneRmFormula = OneRmFormula.EPLEY,
    ): Double? {
        if (weightKg <= 0.0 || reps <= 0) return null
        if (reps == 1) return weightKg

        return when (formula) {
            OneRmFormula.EPLEY -> weightKg * (1.0 + reps / 30.0)
            OneRmFormula.BRZYCKI -> {
                if (reps <= BRZYCKI_MAX_REPS) {
                    weightKg * (36.0 / (37.0 - reps))
                } else {
                    // Brzycki diverges near 37 reps; fall back explicitly to Epley
                    weightKg * (1.0 + reps / 30.0)
                }
            }
        }
    }

    fun estimateSet1Rm(
        exercise: Exercise,
        set: SetLog,
        formula: OneRmFormula = OneRmFormula.EPLEY,
    ): Double? {
        if (!set.isCompleted || set.setType == SetType.WARMUP) return null
        val reps = set.reps ?: return null
        val effectiveWeight = effectiveWeightCalculator.effectiveWeightKg(exercise, set) ?: return null
        return estimate1Rm(effectiveWeight, reps, formula)
    }

    companion object {
        const val BRZYCKI_MAX_REPS = 12
    }
}
