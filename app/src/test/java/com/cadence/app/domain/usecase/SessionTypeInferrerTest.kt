package com.cadence.app.domain.usecase

import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.SessionType
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.SetLog
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionTypeInferrerTest {

    private val inferrer = SessionTypeInferrer()
    private val now = Instant.parse("2026-12-26T10:00:00Z")

    private val curl = Exercise(
        id = "curl",
        name = "Curl pupitre",
        primaryMuscle = MuscleGroup.BICEPS,
        movementPattern = MovementPattern.ISOLATION,
        trackingType = ExerciseTrackingType.WEIGHT_REPS,
        updatedAt = now,
    )
    private val run = Exercise(
        id = "run",
        name = "Course à pied",
        primaryMuscle = MuscleGroup.CARDIO,
        movementPattern = MovementPattern.CONDITIONING,
        trackingType = ExerciseTrackingType.DISTANCE_TIME,
        updatedAt = now,
    )
    private val exMap = mapOf(curl.id to curl, run.id to run)

    @Test
    fun `infers hypertrophy for pure strength session with moderate reps`() {
        val logs = listOf(
            ExerciseLog(
                id = "l1",
                workoutSessionId = "s1",
                exerciseId = curl.id,
                orderIndex = 0,
                sets = listOf(SetLog("set1", "l1", 1, reps = 10.0, weightKg = 14.0, isCompleted = true)),
            ),
        )
        assertEquals(SessionType.HYPERTROPHY, inferrer.infer(logs, exMap))
    }

    @Test
    fun `infers strength for pure strength session with low reps`() {
        val logs = listOf(
            ExerciseLog(
                id = "l1",
                workoutSessionId = "s1",
                exerciseId = curl.id,
                orderIndex = 0,
                sets = listOf(SetLog("set1", "l1", 1, reps = 4.0, weightKg = 20.0, isCompleted = true)),
            ),
        )
        assertEquals(SessionType.STRENGTH, inferrer.infer(logs, exMap))
    }

    @Test
    fun `infers running for pure run session and hybrid for mixed session`() {
        val runLog = ExerciseLog(
            id = "l2",
            workoutSessionId = "s1",
            exerciseId = run.id,
            orderIndex = 0,
            sets = listOf(SetLog("set2", "l2", 1, distanceMeters = 5000.0, durationSeconds = 1500, isCompleted = true)),
        )
        assertEquals(SessionType.RUNNING, inferrer.infer(listOf(runLog), exMap))

        val strengthLog = ExerciseLog(
            id = "l1",
            workoutSessionId = "s1",
            exerciseId = curl.id,
            orderIndex = 1,
            sets = listOf(SetLog("set1", "l1", 1, reps = 10.0, weightKg = 14.0, isCompleted = true)),
        )
        assertEquals(SessionType.HYBRID, inferrer.infer(listOf(strengthLog, runLog), exMap))
    }
}
