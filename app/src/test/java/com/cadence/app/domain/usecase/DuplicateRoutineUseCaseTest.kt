package com.cadence.app.domain.usecase

import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.domain.model.Routine
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.model.RoutineExercise
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DuplicateRoutineUseCaseTest {

    private val useCase = DuplicateRoutineUseCase()

    @Test
    fun `deep-copies routine with fresh UUIDs and preserves targets and supersets`() {
        val now = Instant.parse("2026-12-11T10:00:00Z")
        val source = Routine(
            id = "r-1",
            name = "Push Pull Legs",
            goal = RoutineGoal.HYPERTROPHY,
            weeklyFrequency = 3,
            estimatedDurationMinutes = 60,
            equipmentIds = setOf("eq-1", "eq-2"),
            isActive = true,
            updatedAt = now,
            days = listOf(
                RoutineDay(
                    id = "d-1",
                    routineId = "r-1",
                    name = "Push",
                    orderIndex = 0,
                    exercises = listOf(
                        RoutineExercise(
                            id = "re-1",
                            routineDayId = "d-1",
                            exerciseId = "ex-1",
                            orderIndex = 0,
                            supersetGroupId = "A",
                            targetSets = 4,
                            targetRepsMin = 6,
                            targetRepsMax = 8,
                            restSeconds = 120,
                        ),
                    ),
                ),
            ),
        )

        val copy = useCase(source)

        assertNotEquals(source.id, copy.id)
        assertEquals("Push Pull Legs (copie)", copy.name)
        assertFalse(copy.isActive)
        assertEquals(source.equipmentIds, copy.equipmentIds)

        val copiedDay = copy.days.single()
        assertNotEquals("d-1", copiedDay.id)
        assertEquals(copy.id, copiedDay.routineId)

        val copiedEx = copiedDay.exercises.single()
        assertNotEquals("re-1", copiedEx.id)
        assertEquals(copiedDay.id, copiedEx.routineDayId)
        assertEquals("A", copiedEx.supersetGroupId)
        assertEquals(4, copiedEx.targetSets)
        assertEquals(120, copiedEx.restSeconds)
    }
}
