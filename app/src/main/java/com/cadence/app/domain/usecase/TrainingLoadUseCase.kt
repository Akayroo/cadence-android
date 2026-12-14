package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SetType
import com.cadence.app.domain.model.DailyCheckIn
import com.cadence.app.domain.model.WorkoutSession
import java.time.Duration
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt

enum class TrainingLoadStatus {
    OPTIMAL,
    UNDER_LOAD,
    HIGH_FATIGUE,
    INSUFFICIENT_DATA,
}

data class TrainingLoadSummary(
    val acuteLoad7d: Double,
    val chronicWeeklyAvg28d: Double,
    val acwr: Double?,
    val readinessScore: Int,
    val status: TrainingLoadStatus,
    val summaryText: String,
)

/**
 * Computes acute (7d) vs chronic (28d) training load (ACWR) and readiness score
 * by combining session sRPE/duration/volume with the latest daily recovery check-in.
 */
class TrainingLoadUseCase @Inject constructor() {

    operator fun invoke(
        sessions: List<WorkoutSession>,
        latestCheckIn: DailyCheckIn?,
        referenceDate: LocalDate = LocalDate.now(),
    ): TrainingLoadSummary {
        val start28d = referenceDate.minusDays(27)
        val start7d = referenceDate.minusDays(6)

        val recent28d = sessions.filter { !it.date.isBefore(start28d) && !it.date.isAfter(referenceDate) }
        val acute7d = recent28d
            .filter { !it.date.isBefore(start7d) }
            .sumOf(::sessionLoad)
        val chronicWeeklyAvg28d = recent28d.sumOf(::sessionLoad) / 4.0

        val acwr = if (chronicWeeklyAvg28d >= 50.0 && recent28d.size >= 4) {
            (acute7d / chronicWeeklyAvg28d).let { (it * 100.0).roundToInt() / 100.0 }
        } else {
            null
        }

        val checkInScore = computeCheckInScore(latestCheckIn)
        val acwrPenalty = when {
            acwr == null -> 0
            acwr > 1.5 -> 25
            acwr > 1.3 -> 12
            acwr < 0.7 -> 5
            else -> 0
        }
        val readiness = (checkInScore - acwrPenalty).coerceIn(10, 100)

        val status = when {
            acwr == null -> TrainingLoadStatus.INSUFFICIENT_DATA
            acwr > 1.35 || readiness < 50 -> TrainingLoadStatus.HIGH_FATIGUE
            acwr < 0.75 -> TrainingLoadStatus.UNDER_LOAD
            else -> TrainingLoadStatus.OPTIMAL
        }

        val summaryText = when (status) {
            TrainingLoadStatus.INSUFFICIENT_DATA ->
                "Enregistrez au moins 4 séances sur 28 jours pour calculer le ratio ACWR."
            TrainingLoadStatus.HIGH_FATIGUE ->
                "Charge aiguë élevée ou récupération basse : privilégiez un allègement ou du repos."
            TrainingLoadStatus.UNDER_LOAD ->
                "Charge récente inférieure à votre moyenne : marge disponible pour progresser."
            TrainingLoadStatus.OPTIMAL ->
                "Équilibre charge/récupération optimal (zone idéale 0,8 – 1,3)."
        }

        return TrainingLoadSummary(
            acuteLoad7d = acute7d.roundToInt().toDouble(),
            chronicWeeklyAvg28d = chronicWeeklyAvg28d.roundToInt().toDouble(),
            acwr = acwr,
            readinessScore = readiness,
            status = status,
            summaryText = summaryText,
        )
    }

    internal fun sessionLoad(session: WorkoutSession): Double {
        val rpe = (session.sessionRpe ?: 6.5).coerceIn(1.0, 10.0)
        val durationMin = session.endedAt?.let { end ->
            Duration.between(session.startedAt, end).toMinutes().coerceIn(10L, 240L).toDouble()
        } ?: run {
            val workingSets = session.exerciseLogs
                .filter { !it.isSkipped }
                .sumOf { log -> log.sets.count { it.setType != SetType.WARMUP && it.isCompleted } }
            (workingSets * 3.5).coerceAtLeast(20.0)
        }
        return durationMin * rpe
    }

    private fun computeCheckInScore(checkIn: DailyCheckIn?): Int {
        if (checkIn == null) return 75
        val sleepScore = ((checkIn.sleepHours ?: 7.5) / 8.0 * 30.0).coerceIn(5.0, 35.0)
        val energyScore = ((checkIn.energyLevel ?: 3) / 5.0 * 25.0)
        val lowStressScore = ((6 - (checkIn.stressLevel ?: 3)) / 5.0 * 20.0)
        val lowSorenessScore = ((6 - (checkIn.sorenessLevel ?: 3)) / 5.0 * 20.0)
        return (sleepScore + energyScore + lowStressScore + lowSorenessScore).roundToInt().coerceIn(20, 100)
    }
}
