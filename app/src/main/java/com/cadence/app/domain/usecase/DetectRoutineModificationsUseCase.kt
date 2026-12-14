package com.cadence.app.domain.usecase

import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.model.WorkoutSession
import javax.inject.Inject

/** Detects whether exercises in a workout session differ from the originating routine day. */
class DetectRoutineModificationsUseCase @Inject constructor() {

    operator fun invoke(
        routineDay: RoutineDay?,
        session: WorkoutSession?,
    ): Boolean {
        if (routineDay == null || session == null) return false

        val plannedExerciseIds = routineDay.exercises
            .sortedBy { it.orderIndex }
            .map { it.exerciseId }

        val performedExerciseIds = session.exerciseLogs
            .filter { !it.isSkipped }
            .sortedBy { it.orderIndex }
            .map { it.exerciseId }

        return plannedExerciseIds != performedExerciseIds
    }
}
