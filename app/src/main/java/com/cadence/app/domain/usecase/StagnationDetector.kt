package com.cadence.app.domain.usecase

import com.cadence.app.core.model.OneRmFormula
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SetType
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.StagnationAlert
import com.cadence.app.domain.model.WorkoutSession
import java.time.LocalDate
import javax.inject.Inject

/**
 * Detects strength/volume stagnation over >= 3 consecutive non-deload sessions
 * in the last 6 weeks while ignoring false positives where RIR improved significantly.
 */
class StagnationDetector @Inject constructor(
    private val effectiveWeightCalculator: EffectiveWeightCalculator,
    private val oneRmCalculator: OneRmCalculator,
) {

    fun detectAll(
        sessions: List<WorkoutSession>,
        exercisesById: Map<String, Exercise>,
        referenceDate: LocalDate = LocalDate.now(),
    ): List<StagnationAlert> {
        val windowStart = referenceDate.minusWeeks(WINDOW_WEEKS)
        val recentSessions = sessions
            .filter {
                it.status == SessionStatus.COMPLETED &&
                    !it.isDeload &&
                    !it.date.isBefore(windowStart) &&
                    !it.date.isAfter(referenceDate)
            }
            .sortedWith(compareBy({ it.date }, { it.startedAt }))

        val alerts = mutableListOf<StagnationAlert>()

        for (exercise in exercisesById.values) {
            if (exercise.isArchived) continue

            val points = recentSessions.mapNotNull { session ->
                val log = session.exerciseLogs.firstOrNull {
                    it.exerciseId == exercise.id && !it.isSkipped
                } ?: return@mapNotNull null

                val workSets = log.sets.filter { it.isCompleted && it.setType != SetType.WARMUP }
                if (workSets.isEmpty()) return@mapNotNull null

                val bestE1Rm = workSets.mapNotNull {
                    oneRmCalculator.estimateSet1Rm(
                        exercise = exercise,
                        set = it,
                        formula = OneRmFormula.EPLEY,
                        pulleyRatio = log.pulleyRatio,
                    )
                }.maxOrNull() ?: return@mapNotNull null

                val tonnage = workSets.sumOf {
                    effectiveWeightCalculator.setTonnageKg(
                        exercise = exercise,
                        set = it,
                        weightEntryModeOverride = log.weightEntryModeOverride,
                        pulleyRatio = log.pulleyRatio,
                    )
                }
                val rirs = workSets.mapNotNull { it.rir }
                val avgRir = if (rirs.isNotEmpty()) rirs.average() else null

                SessionPerfPoint(
                    date = session.date,
                    bestE1Rm = bestE1Rm,
                    tonnage = tonnage,
                    avgRir = avgRir,
                )
            }

            if (points.size < MIN_CONSECUTIVE_SESSIONS) continue
            val lastThree = points.takeLast(MIN_CONSECUTIVE_SESSIONS)
            val baseline = lastThree.first()
            val mid = lastThree[1]
            val latest = lastThree.last()

            val e1RmStalled = mid.bestE1Rm <= baseline.bestE1Rm + EPSILON &&
                latest.bestE1Rm <= baseline.bestE1Rm + EPSILON
            val volumeStalled = mid.tonnage <= baseline.tonnage + EPSILON &&
                latest.tonnage <= baseline.tonnage + EPSILON

            if (!e1RmStalled || !volumeStalled) continue

            // If RIR increased by more than 1 rep in reserve, effort dropped -> not stagnation
            val rirImprovedSignificantly = baseline.avgRir != null &&
                latest.avgRir != null &&
                (latest.avgRir - baseline.avgRir) > 1.0

            if (!rirImprovedSignificantly) {
                alerts += StagnationAlert(
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    sessionsAnalyzed = MIN_CONSECUTIVE_SESSIONS,
                    lastSessionDate = latest.date,
                )
            }
        }

        return alerts.sortedBy { it.exerciseName }
    }

    private data class SessionPerfPoint(
        val date: LocalDate,
        val bestE1Rm: Double,
        val tonnage: Double,
        val avgRir: Double?,
    )

    companion object {
        const val MIN_CONSECUTIVE_SESSIONS = 3
        const val WINDOW_WEEKS = 6L
        private const val EPSILON = 1e-4
    }
}
