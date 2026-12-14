package com.cadence.app.domain.usecase

import com.cadence.app.domain.model.Routine
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

/** Deep-copies a routine with fresh UUIDs while preserving day order, targets and supersets. */
class DuplicateRoutineUseCase @Inject constructor() {

    operator fun invoke(
        source: Routine,
        copyName: String = "${source.name} (copie)",
        now: Instant = Instant.now(),
    ): Routine {
        val newRoutineId = UUID.randomUUID().toString()
        val copiedDays = source.days
            .sortedBy { it.orderIndex }
            .map { day ->
                val newDayId = UUID.randomUUID().toString()
                val copiedExercises = day.exercises
                    .sortedBy { it.orderIndex }
                    .map { exercise ->
                        exercise.copy(
                            id = UUID.randomUUID().toString(),
                            routineDayId = newDayId,
                        )
                    }
                day.copy(
                    id = newDayId,
                    routineId = newRoutineId,
                    exercises = copiedExercises,
                )
            }

        return source.copy(
            id = newRoutineId,
            name = copyName,
            isActive = false,
            isArchived = false,
            updatedAt = now,
            days = copiedDays,
        )
    }
}
