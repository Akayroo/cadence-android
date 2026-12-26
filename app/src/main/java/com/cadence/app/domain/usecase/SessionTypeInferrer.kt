package com.cadence.app.domain.usecase

import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseLog
import javax.inject.Inject

/** Infers the appropriate SessionType from the exercises logged in a session. */
class SessionTypeInferrer @Inject constructor() {

    fun infer(
        exerciseLogs: List<ExerciseLog>,
        exercisesById: Map<String, Exercise>,
    ): SessionType {
        val activeLogs = exerciseLogs.filter { !it.isSkipped }
        if (activeLogs.isEmpty()) return SessionType.HYPERTROPHY

        val logsWithCompletedSets = activeLogs.filter { log ->
            log.sets.any { it.isCompleted }
        }
        val effectiveLogs = logsWithCompletedSets.ifEmpty { activeLogs }

        val exercises = effectiveLogs.mapNotNull { exercisesById[it.exerciseId] }
        if (exercises.isEmpty()) return SessionType.HYPERTROPHY

        val cardioExercises = exercises.filter(::isCardioExercise)
        val strengthExercises = exercises.filterNot(::isCardioExercise)

        val hasCardio = cardioExercises.isNotEmpty()
        val hasStrength = strengthExercises.isNotEmpty()

        return when {
            hasStrength && hasCardio -> SessionType.HYBRID
            hasStrength -> {
                val strengthIds = strengthExercises.map { it.id }.toSet()
                val workReps = effectiveLogs
                    .filter { it.exerciseId in strengthIds }
                    .flatMap { it.sets }
                    .filter { it.isCompleted && it.setType != SetType.WARMUP }
                    .mapNotNull { it.reps }
                    .filter { it > 0.0 }
                val avgReps = if (workReps.isNotEmpty()) workReps.average() else null
                if (avgReps != null && avgReps in 1.0..5.5) {
                    SessionType.STRENGTH
                } else {
                    SessionType.HYPERTROPHY
                }
            }
            hasCardio -> inferCardioType(cardioExercises)
            else -> SessionType.HYPERTROPHY
        }
    }

    private fun isCardioExercise(exercise: Exercise): Boolean =
        exercise.primaryMuscle == MuscleGroup.CARDIO ||
            exercise.movementPattern == MovementPattern.CONDITIONING ||
            exercise.trackingType == ExerciseTrackingType.DISTANCE_TIME

    private fun inferCardioType(cardioExercises: List<Exercise>): SessionType {
        val combined = cardioExercises.joinToString(" ") { ex ->
            (listOf(ex.name) + ex.alternativeNames + ex.tags).joinToString(" ")
        }.lowercase()
        val hasRun = "course" in combined || "run" in combined || "trail" in combined || "footing" in combined || "sprint" in combined
        val hasSwim = "natation" in combined || "crawl" in combined || "brasse" in combined || "swim" in combined || "piscine" in combined
        val hasCycle = "vélo" in combined || "velo" in combined || "cycl" in combined || "bike" in combined || "home-trainer" in combined
        val matched = listOf(hasRun, hasSwim, hasCycle).count { it }
        return when {
            matched > 1 -> SessionType.ENDURANCE
            hasRun -> SessionType.RUNNING
            hasSwim -> SessionType.SWIMMING
            hasCycle -> SessionType.CYCLING
            else -> SessionType.ENDURANCE
        }
    }
}
