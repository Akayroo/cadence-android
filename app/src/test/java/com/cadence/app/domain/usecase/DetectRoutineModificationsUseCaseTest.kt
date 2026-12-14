package com.cadence.app.domain.usecase

import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.model.RoutineExercise
import com.cadence.app.domain.model.WorkoutSession
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectRoutineModificationsUseCaseTest {

    private val useCase = DetectRoutineModificationsUseCase()
    private val now = Instant.parse("2026-12-11T10:00:00Z")

    private val day = RoutineDay(
        id = "d-1",
        routineId = "r-1",
        name = "Push",
        orderIndex = 0,
        exercises = listOf(
            RoutineExercise("re-1", "d-1", "ex-1", orderIndex = 0),
            RoutineExercise("re-2", "d-1", "ex-2", orderIndex = 1),
        ),
    )

    private fun sessionWith(vararg logs: ExerciseLog) = WorkoutSession(
        id = "s-1",
        routineId = "r-1",
        routineDayId = "d-1",
        name = "Push",
        date = LocalDate.of(2026, 12, 11),
        startedAt = now,
        updatedAt = now,
        exerciseLogs = logs.toList(),
    )

    @Test
    fun `returns false when performed exercises match routine day`() {
        val session = sessionWith(
            ExerciseLog("l-1", "s-1", "ex-1", orderIndex = 0),
            ExerciseLog("l-2", "s-1", "ex-2", orderIndex = 1),
        )
        assertFalse(useCase(day, session))
    }

    @Test
    fun `returns true when exercise is swapped, added or skipped`() {
        val swapped = sessionWith(
            ExerciseLog("l-1", "s-1", "ex-1", orderIndex = 0),
            ExerciseLog("l-2", "s-1", "ex-99", orderIndex = 1),
        )
        assertTrue(useCase(day, swapped))

        val skipped = sessionWith(
            ExerciseLog("l-1", "s-1", "ex-1", orderIndex = 0),
            ExerciseLog("l-2", "s-1", "ex-2", orderIndex = 1, isSkipped = true),
        )
        assertTrue(useCase(day, skipped))
    }
}
