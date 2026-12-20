package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SessionStatus
import com.cadence.app.domain.model.WorkoutSession
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt

data class EnduranceRecordsSummary(
    val totalDistanceKm30d: Double,
    val longestDistanceKm: Double?,
    val bestPaceSecPerKm: Int?,
    val best5kSeconds: Int?,
    val best10kSeconds: Int?,
    val cardioSessionsCount: Int,
)

/**
 * Computes endurance records and 30-day distance from completed sessions containing
 * distance + duration sets (manual cardio logs or imported Garmin .FIT / .GPX activities).
 */
class EnduranceRecordsUseCase @Inject constructor() {

    operator fun invoke(
        sessions: List<WorkoutSession>,
        referenceDate: LocalDate = LocalDate.now(),
    ): EnduranceRecordsSummary {
        val start30d = referenceDate.minusDays(29)
        var totalMeters30d = 0.0
        var longestMeters = 0.0
        var bestPaceSecPerKm: Int? = null
        var best5kSeconds: Int? = null
        var best10kSeconds: Int? = null
        var cardioCount = 0

        sessions
            .filter { it.status == SessionStatus.COMPLETED }
            .forEach { session ->
                var sessionMeters = 0.0
                var sessionSeconds = 0

                session.exerciseLogs
                    .filter { !it.isSkipped }
                    .forEach { log ->
                        log.sets
                            .filter { it.isCompleted }
                            .forEach { set ->
                                val dist = set.distanceMeters
                                val dur = set.durationSeconds
                                if (dist != null && dist > 0.0) {
                                    sessionMeters += dist
                                    if (dur != null && dur > 0) {
                                        sessionSeconds += dur
                                        if (dist >= 1000.0) {
                                            val setPace = (dur / (dist / 1000.0)).roundToInt()
                                            if (setPace in 90..1200) {
                                                if (bestPaceSecPerKm == null || setPace < bestPaceSecPerKm!!) {
                                                    bestPaceSecPerKm = setPace
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                    }

                if (sessionMeters <= 0.0) return@forEach

                cardioCount += 1
                if (!session.date.isBefore(start30d) && !session.date.isAfter(referenceDate)) {
                    totalMeters30d += sessionMeters
                }
                if (sessionMeters > longestMeters) {
                    longestMeters = sessionMeters
                }
                if (sessionSeconds > 0) {
                    val sessionKm = sessionMeters / 1000.0
                    val sessionPace = sessionSeconds / sessionKm
                    if (sessionPace in 90.0..1200.0) {
                        val paceInt = sessionPace.roundToInt()
                        if (bestPaceSecPerKm == null || paceInt < bestPaceSecPerKm!!) {
                            bestPaceSecPerKm = paceInt
                        }
                        if (sessionKm >= 5.0) {
                            val est5k = (sessionPace * 5.0).roundToInt()
                            if (best5kSeconds == null || est5k < best5kSeconds!!) {
                                best5kSeconds = est5k
                            }
                        }
                        if (sessionKm >= 10.0) {
                            val est10k = (sessionPace * 10.0).roundToInt()
                            if (best10kSeconds == null || est10k < best10kSeconds!!) {
                                best10kSeconds = est10k
                            }
                        }
                    }
                }
            }

        return EnduranceRecordsSummary(
            totalDistanceKm30d = ((totalMeters30d / 100.0).roundToInt() / 10.0),
            longestDistanceKm = if (longestMeters > 0.0) ((longestMeters / 100.0).roundToInt() / 10.0) else null,
            bestPaceSecPerKm = bestPaceSecPerKm,
            best5kSeconds = best5kSeconds,
            best10kSeconds = best10kSeconds,
            cardioSessionsCount = cardioCount,
        )
    }
}
