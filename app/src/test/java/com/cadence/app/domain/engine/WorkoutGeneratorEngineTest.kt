package com.cadence.app.domain.engine

import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseEquipmentRequirement
import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.GenerationMode
import com.cadence.app.domain.model.SetLog
import com.cadence.app.domain.model.WorkoutGenerationRequest
import com.cadence.app.domain.model.WorkoutSession
import com.cadence.app.domain.usecase.FilterExercisesUseCase
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutGeneratorEngineTest {

    private val engine = WorkoutGeneratorEngine(FilterExercisesUseCase())
    private val now = Instant.parse("2026-12-14T10:00:00Z")

    private fun exercise(
        id: String,
        name: String,
        muscle: MuscleGroup,
        pattern: MovementPattern,
        equipmentReqs: List<ExerciseEquipmentRequirement> = emptyList(),
    ) = Exercise(
        id = id,
        name = name,
        primaryMuscle = muscle,
        movementPattern = pattern,
        trackingType = ExerciseTrackingType.WEIGHT_REPS,
        difficulty = DifficultyLevel.INTERMEDIATE,
        equipmentRequirements = equipmentReqs,
        updatedAt = now,
    )

    private val samplePool = listOf(
        exercise(
            id = "bench-bb",
            name = "Développé couché barre",
            muscle = MuscleGroup.CHEST,
            pattern = MovementPattern.HORIZONTAL_PUSH,
            equipmentReqs = listOf(
                ExerciseEquipmentRequirement("eq-barbell", isRequired = true),
                ExerciseEquipmentRequirement("eq-bench", isRequired = true),
            ),
        ),
        exercise(
            id = "bench-db",
            name = "Développé couché haltères",
            muscle = MuscleGroup.CHEST,
            pattern = MovementPattern.HORIZONTAL_PUSH,
            equipmentReqs = listOf(
                ExerciseEquipmentRequirement("eq-dumbbell", isRequired = true, alternativeGroup = 1),
                ExerciseEquipmentRequirement("eq-bench", isRequired = true),
            ),
        ),
        exercise(
            id = "row-db",
            name = "Rowing haltère",
            muscle = MuscleGroup.UPPER_BACK,
            pattern = MovementPattern.HORIZONTAL_PULL,
            equipmentReqs = listOf(
                ExerciseEquipmentRequirement("eq-dumbbell", isRequired = true),
            ),
        ),
        exercise(
            id = "curl-db",
            name = "Curl biceps haltères",
            muscle = MuscleGroup.BICEPS,
            pattern = MovementPattern.ISOLATION,
            equipmentReqs = listOf(
                ExerciseEquipmentRequirement("eq-dumbbell", isRequired = true),
            ),
        ),
        exercise(
            id = "plank",
            name = "Gainage planche",
            muscle = MuscleGroup.ABS,
            pattern = MovementPattern.CORE,
            equipmentReqs = emptyList(),
        ),
        exercise(
            id = "squat-bb",
            name = "Squat barre",
            muscle = MuscleGroup.QUADS,
            pattern = MovementPattern.SQUAT,
            equipmentReqs = listOf(
                ExerciseEquipmentRequirement("eq-barbell", isRequired = true),
            ),
        ),
    )

    @Test
    fun `respects available equipment time budget compound-first ordering and decision reasons`() {
        val request = WorkoutGenerationRequest(
            mode = GenerationMode.SINGLE_SESSION,
            goal = RoutineGoal.HYPERTROPHY,
            availableMinutes = 45,
            availableEquipmentIds = setOf("eq-dumbbell", "eq-bench"),
            targetMuscleGroups = setOf(
                MuscleGroup.CHEST,
                MuscleGroup.UPPER_BACK,
                MuscleGroup.BICEPS,
                MuscleGroup.ABS,
            ),
            fatigueLevel = 2,
        )

        val program = engine.generate(request, samplePool, emptyList(), now)
        val workout = program.days.single()

        // Barbell-only exercises must be excluded
        assertFalse(workout.items.any { it.exercise.id == "bench-bb" })
        assertFalse(workout.items.any { it.exercise.id == "squat-bb" })
        assertTrue(workout.items.any { it.exercise.id == "bench-db" })

        // Time budget strictly respected
        assertTrue(workout.estimatedDurationMinutes <= 45)

        // Compounds before isolation/core
        val firstIsolationIdx = workout.items.indexOfFirst {
            it.exercise.movementPattern == MovementPattern.ISOLATION ||
                it.exercise.movementPattern == MovementPattern.CORE
        }
        val lastCompoundIdx = workout.items.indexOfLast {
            it.exercise.movementPattern == MovementPattern.HORIZONTAL_PUSH ||
                it.exercise.movementPattern == MovementPattern.HORIZONTAL_PULL
        }
        if (firstIsolationIdx >= 0 && lastCompoundIdx >= 0) {
            assertTrue(lastCompoundIdx < firstIsolationIdx)
        }

        // Justifications present
        assertTrue(workout.decisions.isNotEmpty())
        assertTrue(workout.items.all { it.rationale.isNotBlank() })
    }

    @Test
    fun `skips muscles trained in last 48h when rested alternatives exist`() {
        val recentSession = WorkoutSession(
            id = "ws-recent",
            name = "Push récent",
            date = LocalDate.of(2026, 12, 13),
            startedAt = now.minusSeconds(20 * 3600L),
            endedAt = now.minusSeconds(19 * 3600L),
            sessionType = SessionType.HYPERTROPHY,
            status = SessionStatus.COMPLETED,
            updatedAt = now.minusSeconds(19 * 3600L),
            exerciseLogs = listOf(
                ExerciseLog(
                    id = "log-1",
                    workoutSessionId = "ws-recent",
                    exerciseId = "bench-db",
                    orderIndex = 0,
                    sets = listOf(
                        SetLog("s1", "log-1", 1, SetType.NORMAL, reps = 10.0, weightKg = 20.0, isCompleted = true),
                        SetLog("s2", "log-1", 2, SetType.NORMAL, reps = 10.0, weightKg = 20.0, isCompleted = true),
                    ),
                ),
            ),
        )

        val request = WorkoutGenerationRequest(
            mode = GenerationMode.SINGLE_SESSION,
            goal = RoutineGoal.HYPERTROPHY,
            availableMinutes = 45,
            availableEquipmentIds = setOf("eq-dumbbell", "eq-bench"),
            targetMuscleGroups = emptySet(),
            fatigueLevel = 2,
        )

        val workout = engine.generate(request, samplePool, listOf(recentSession), now).days.single()
        assertFalse(workout.items.any { it.exercise.primaryMuscle == MuscleGroup.CHEST })
        assertTrue(workout.decisions.any { it.code == "RECOVERY_48H" })
    }

    @Test
    fun `high fatigue reduces volume and raises RIR while double progression increases load`() {
        val prevSession = WorkoutSession(
            id = "ws-old",
            name = "Old upper",
            date = LocalDate.of(2026, 12, 5),
            startedAt = now.minusSeconds(9 * 24 * 3600L),
            endedAt = now.minusSeconds(9 * 24 * 3600L - 3600),
            sessionType = SessionType.HYPERTROPHY,
            status = SessionStatus.COMPLETED,
            updatedAt = now.minusSeconds(9 * 24 * 3600L),
            exerciseLogs = listOf(
                ExerciseLog(
                    id = "log-old",
                    workoutSessionId = "ws-old",
                    exerciseId = "bench-db",
                    orderIndex = 0,
                    sets = listOf(
                        SetLog("s1", "log-old", 1, SetType.NORMAL, reps = 12.0, weightKg = 24.0, isCompleted = true),
                        SetLog("s2", "log-old", 2, SetType.NORMAL, reps = 12.0, weightKg = 24.0, isCompleted = true),
                    ),
                ),
            ),
        )

        val normalFatigueReq = WorkoutGenerationRequest(
            goal = RoutineGoal.HYPERTROPHY,
            availableMinutes = 60,
            availableEquipmentIds = setOf("eq-dumbbell", "eq-bench"),
            targetMuscleGroups = setOf(MuscleGroup.CHEST),
            fatigueLevel = 2,
        )
        val highFatigueReq = normalFatigueReq.copy(fatigueLevel = 5)

        val normalItem = engine.generate(normalFatigueReq, samplePool, listOf(prevSession), now)
            .days.single().items.first { it.exercise.id == "bench-db" }
        val fatiguedItem = engine.generate(highFatigueReq, samplePool, listOf(prevSession), now)
            .days.single().items.first { it.exercise.id == "bench-db" }

        assertTrue(fatiguedItem.sets < normalItem.sets)
        assertTrue(fatiguedItem.targetRir > normalItem.targetRir)
        assertEquals(26.5, normalItem.suggestedWeightKg ?: 0.0, 0.01)
    }

    @Test
    fun `weekly program with 4 sessions generates upper-lower split`() {
        val request = WorkoutGenerationRequest(
            mode = GenerationMode.WEEKLY_PROGRAM,
            goal = RoutineGoal.STRENGTH,
            availableSessionsPerWeek = 4,
            availableMinutes = 60,
            availableEquipmentIds = setOf("eq-barbell", "eq-dumbbell", "eq-bench"),
        )

        val program = engine.generate(request, samplePool, emptyList(), now)
        assertEquals(4, program.days.size)
        assertTrue(program.decisions.any { it.code == "WEEKLY_SPLIT" })
    }

    @Test
    fun `full-body 45min session balances movement patterns instead of stacking pushes`() {
        val pushHeavyPool = samplePool + listOf(
            exercise("dips", "Dips", MuscleGroup.CHEST, MovementPattern.VERTICAL_PUSH),
            exercise("dips-rings", "Dips aux anneaux", MuscleGroup.CHEST, MovementPattern.VERTICAL_PUSH),
            exercise("arnold", "Développé Arnold", MuscleGroup.FRONT_DELTS, MovementPattern.VERTICAL_PUSH),
            exercise("ohp", "Développé militaire", MuscleGroup.FRONT_DELTS, MovementPattern.VERTICAL_PUSH),
            exercise("rdl", "Soulevé de terre roumain", MuscleGroup.HAMSTRINGS, MovementPattern.HINGE),
            exercise("pullup", "Tractions", MuscleGroup.LATS, MovementPattern.VERTICAL_PULL),
        )
        val request = WorkoutGenerationRequest(
            mode = GenerationMode.SINGLE_SESSION,
            goal = RoutineGoal.HYPERTROPHY,
            availableMinutes = 45,
            availableEquipmentIds = setOf("eq-barbell", "eq-dumbbell", "eq-bench"),
            targetMuscleGroups = emptySet(),
            fatigueLevel = 2,
        )

        val workout = engine.generate(request, pushHeavyPool, emptyList(), now).days.single()
        val distinctPatterns = workout.items.map { it.exercise.movementPattern }.toSet()
        assertTrue(
            "Expected at least 3 distinct movement patterns, got $distinctPatterns (${workout.items.map { it.exercise.name }})",
            distinctPatterns.size >= 3,
        )
        assertTrue(
            "Expected at most 2 push exercises in a balanced 45min session, got ${workout.items.map { it.exercise.name }}",
            workout.items.count {
                it.exercise.movementPattern == MovementPattern.HORIZONTAL_PUSH ||
                    it.exercise.movementPattern == MovementPattern.VERTICAL_PUSH
            } <= 2,
        )
    }
}
