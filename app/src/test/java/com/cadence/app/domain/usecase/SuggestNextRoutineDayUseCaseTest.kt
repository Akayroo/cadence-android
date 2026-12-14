package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SessionStatus
import com.cadence.app.domain.model.Routine
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.model.WorkoutSession
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SuggestNextRoutineDayUseCaseTest {

    private val useCase = SuggestNextRoutineDayUseCase()
    private val now = Instant.parse("2026-12-11T10:00:00Z")

    private fun routineWithDays(vararg days: RoutineDay) = Routine(
        id = "r-1",
        name = "PPL",
        isActive = true,
        updatedAt = now,
        days = days.toList(),
    )

    @Test
    fun `returns null when routine is null or has no days`() {
        assertNull(useCase(null, emptyList()))
        assertNull(useCase(routineWithDays(), emptyList()))
    }

    @Test
    fun `rotates sequentially and wraps around after last completed day`() {
        val d1 = RoutineDay("d1", "r-1", "Push", orderIndex = 0)
        val d2 = RoutineDay("d2", "r-1", "Pull", orderIndex = 1)
        val d3 = RoutineDay("d3", "r-1", "Legs", orderIndex = 2)
        val routine = routineWithDays(d1, d2, d3)

        val today = LocalDate.of(2026, 12, 11) // Friday
        assertEquals(d1, useCase(routine, emptyList(), today))

        val afterD1 = listOf(
            WorkoutSession("s1", "r-1", "d1", "Push", today.minusDays(1), now, status = SessionStatus.COMPLETED, updatedAt = now),
        )
        assertEquals(d2, useCase(routine, afterD1, today))

        val afterD3 = listOf(
            WorkoutSession("s2", "r-1", "d3", "Legs", today.minusDays(1), now, status = SessionStatus.COMPLETED, updatedAt = now),
        )
        assertEquals(d1, useCase(routine, afterD3, today))
    }

    @Test
    fun `prefers day scheduled for today weekday unless already completed today`() {
        val today = LocalDate.of(2026, 12, 11) // Friday = 5
        val d1 = RoutineDay("d1", "r-1", "Monday", dayOfWeek = 1, orderIndex = 0)
        val d2 = RoutineDay("d2", "r-1", "Friday", dayOfWeek = 5, orderIndex = 1)
        val routine = routineWithDays(d1, d2)

        assertEquals(d2, useCase(routine, emptyList(), today))

        val doneToday = listOf(
            WorkoutSession("s1", "r-1", "d2", "Friday", today, now, status = SessionStatus.COMPLETED, updatedAt = now),
        )
        assertEquals(d1, useCase(routine, doneToday, today))
    }
}
