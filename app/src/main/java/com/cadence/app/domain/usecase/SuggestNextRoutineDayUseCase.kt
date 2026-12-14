package com.cadence.app.domain.usecase

import com.cadence.app.domain.model.Routine
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.model.WorkoutSession
import java.time.LocalDate
import javax.inject.Inject

/** Selects the next suggested training day from the active routine based on weekday or rotation. */
class SuggestNextRoutineDayUseCase @Inject constructor() {

    operator fun invoke(
        activeRoutine: Routine?,
        completedSessions: List<WorkoutSession>,
        today: LocalDate = LocalDate.now(),
    ): RoutineDay? {
        if (activeRoutine == null || activeRoutine.days.isEmpty()) return null
        val orderedDays = activeRoutine.days.sortedBy { it.orderIndex }

        // 1. If a day is explicitly scheduled for today's dayOfWeek and not yet completed today, suggest it.
        val todayDow = today.dayOfWeek.value
        val scheduledForToday = orderedDays.firstOrNull { it.dayOfWeek == todayDow }
        if (scheduledForToday != null) {
            val alreadyDoneToday = completedSessions.any {
                it.date == today && it.routineDayId == scheduledForToday.id
            }
            if (!alreadyDoneToday) return scheduledForToday
        }

        // 2. Otherwise rotate sequentially after the most recent completed session of this routine.
        val lastRoutineSession = completedSessions.firstOrNull {
            it.routineId == activeRoutine.id && it.routineDayId != null
        } ?: return orderedDays.first()

        val lastIndex = orderedDays.indexOfFirst { it.id == lastRoutineSession.routineDayId }
        if (lastIndex == -1) return orderedDays.first()

        return orderedDays[(lastIndex + 1) % orderedDays.size]
    }
}
