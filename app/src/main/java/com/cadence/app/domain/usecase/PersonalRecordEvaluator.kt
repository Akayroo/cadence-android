package com.cadence.app.domain.usecase

import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.OneRmFormula
import com.cadence.app.core.model.RecordType
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SetType
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.PersonalRecord
import com.cadence.app.domain.model.WorkoutSession
import java.util.UUID
import javax.inject.Inject

/** Deterministically evaluates all personal records from completed workout sessions. */
class PersonalRecordEvaluator @Inject constructor(
    private val effectiveWeightCalculator: EffectiveWeightCalculator,
    private val oneRmCalculator: OneRmCalculator,
) {

    fun evaluateAll(
        completedSessions: List<WorkoutSession>,
        exercisesById: Map<String, Exercise>,
    ): List<PersonalRecord> {
        val bestMap = mutableMapOf<Pair<String, RecordType>, PersonalRecord>()

        val validSessions = completedSessions
            .filter { it.status == SessionStatus.COMPLETED }
            .sortedWith(compareBy({ it.date }, { it.startedAt }))

        for (session in validSessions) {
            for (log in session.exerciseLogs) {
                if (log.isSkipped) continue
                val exercise = exercisesById[log.exerciseId] ?: continue

                for (set in log.sets) {
                    if (!set.isCompleted || set.setType == SetType.WARMUP) continue

                    val effectiveWeight = effectiveWeightCalculator.effectiveWeightKg(
                        exercise = exercise,
                        set = set,
                        pulleyRatio = log.pulleyRatio,
                    )
                    if (effectiveWeight != null && effectiveWeight > 0.0) {
                        recordMax(
                            map = bestMap,
                            exerciseId = exercise.id,
                            type = RecordType.BEST_SET_WEIGHT,
                            value = effectiveWeight,
                            date = session.date,
                            setLogId = set.id,
                            sessionId = session.id,
                        )
                    }

                    val e1rm = oneRmCalculator.estimateSet1Rm(
                        exercise = exercise,
                        set = set,
                        formula = OneRmFormula.EPLEY,
                        pulleyRatio = log.pulleyRatio,
                    )
                    if (e1rm != null && e1rm > 0.0) {
                        recordMax(
                            map = bestMap,
                            exerciseId = exercise.id,
                            type = RecordType.ESTIMATED_1RM,
                            value = e1rm,
                            date = session.date,
                            setLogId = set.id,
                            sessionId = session.id,
                        )
                    }

                    val setVolume = effectiveWeightCalculator.setTonnageKg(
                        exercise = exercise,
                        set = set,
                        weightEntryModeOverride = log.weightEntryModeOverride,
                        pulleyRatio = log.pulleyRatio,
                    )
                    if (setVolume > 0.0) {
                        recordMax(
                            map = bestMap,
                            exerciseId = exercise.id,
                            type = RecordType.BEST_VOLUME,
                            value = setVolume,
                            date = session.date,
                            setLogId = set.id,
                            sessionId = session.id,
                        )
                    }

                    val reps = when {
                        set.reps != null && set.repsRight != null -> maxOf(set.reps, set.repsRight)
                        set.reps != null -> set.reps
                        else -> set.repsRight
                    }
                    if (reps != null && reps > 0.0) {
                        recordMax(
                            map = bestMap,
                            exerciseId = exercise.id,
                            type = RecordType.MAX_REPS,
                            value = reps,
                            date = session.date,
                            setLogId = set.id,
                            sessionId = session.id,
                        )
                    }

                    val dist = set.distanceMeters
                    if (dist != null && dist > 0.0) {
                        recordMax(
                            map = bestMap,
                            exerciseId = exercise.id,
                            type = RecordType.BEST_DISTANCE,
                            value = dist,
                            date = session.date,
                            setLogId = set.id,
                            sessionId = session.id,
                        )
                    }

                    val dur = set.durationSeconds
                    if (dur != null && dur > 0 && exercise.trackingType == ExerciseTrackingType.TIME) {
                        recordMax(
                            map = bestMap,
                            exerciseId = exercise.id,
                            type = RecordType.BEST_TIME,
                            value = dur.toDouble(),
                            date = session.date,
                            setLogId = set.id,
                            sessionId = session.id,
                        )
                    }

                    if (dur != null && dur > 0 && dist != null && dist > 0.0 &&
                        exercise.trackingType == ExerciseTrackingType.DISTANCE_TIME
                    ) {
                        // Best pace stored as fastest speed in m/s (higher = better)
                        val speedMps = dist / dur.toDouble()
                        recordMax(
                            map = bestMap,
                            exerciseId = exercise.id,
                            type = RecordType.BEST_PACE,
                            value = speedMps,
                            date = session.date,
                            setLogId = set.id,
                            sessionId = session.id,
                        )
                    }
                }
            }
        }

        return bestMap.values.toList()
    }

    private fun recordMax(
        map: MutableMap<Pair<String, RecordType>, PersonalRecord>,
        exerciseId: String,
        type: RecordType,
        value: Double,
        date: java.time.LocalDate,
        setLogId: String,
        sessionId: String,
    ) {
        val key = exerciseId to type
        val existing = map[key]
        if (existing == null || value > existing.value) {
            map[key] = PersonalRecord(
                id = UUID.randomUUID().toString(),
                exerciseId = exerciseId,
                recordType = type,
                value = value,
                date = date,
                setLogId = setLogId,
                workoutSessionId = sessionId,
            )
        }
    }
}
