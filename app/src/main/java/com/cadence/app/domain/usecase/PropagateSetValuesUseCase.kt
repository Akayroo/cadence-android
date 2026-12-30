package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SetType
import com.cadence.app.domain.model.SetLog
import javax.inject.Inject

/**
 * Propagates edited working-set values (weight/reps) down to subsequent incomplete working sets
 * of the same exercise log so users never re-enter identical values repeatedly.
 */
class PropagateSetValuesUseCase @Inject constructor() {

    operator fun invoke(
        allSets: List<SetLog>,
        editedSet: SetLog,
        propagateWeight: Boolean = false,
        propagateReps: Boolean = false,
        propagateRepsRight: Boolean = false,
    ): List<SetLog> {
        if (editedSet.setType == SetType.WARMUP) return emptyList()
        if (!propagateWeight && !propagateReps && !propagateRepsRight) return emptyList()

        return allSets
            .filter { s ->
                s.id != editedSet.id &&
                    s.setNumber > editedSet.setNumber &&
                    !s.isCompleted &&
                    s.setType != SetType.WARMUP
            }
            .mapNotNull { target ->
                val nextWeight = if (propagateWeight && editedSet.weightKg != null) {
                    editedSet.weightKg
                } else {
                    target.weightKg
                }
                val nextReps = if (propagateReps && editedSet.reps != null) {
                    editedSet.reps
                } else {
                    target.reps
                }
                val nextRepsRight = if (propagateRepsRight && editedSet.repsRight != null) {
                    editedSet.repsRight
                } else {
                    target.repsRight
                }

                val updated = target.copy(
                    weightKg = nextWeight,
                    reps = nextReps,
                    repsRight = nextRepsRight,
                )
                if (updated != target) updated else null
            }
    }
}
