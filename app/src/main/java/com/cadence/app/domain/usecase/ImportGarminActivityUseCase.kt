package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.domain.model.ImportedActivity
import com.cadence.app.domain.model.WorkoutSession
import javax.inject.Inject

/** Maps imported Garmin activities to built-in exercises and detects same-day session matches. */
class ImportGarminActivityUseCase @Inject constructor() {

    fun findMatchingCandidate(
        activity: ImportedActivity,
        sameDaySessions: List<WorkoutSession>,
    ): WorkoutSession? = sameDaySessions.firstOrNull { session ->
        (session.status == SessionStatus.PLANNED || session.status == SessionStatus.IN_PROGRESS) &&
            (session.sessionType == activity.sessionType ||
                session.sessionType == SessionType.ENDURANCE ||
                session.sessionType == SessionType.HYBRID)
    }

    fun defaultBuiltInExerciseIdFor(sessionType: SessionType): String = when (sessionType) {
        SessionType.RUNNING -> "20000000-0000-4000-8000-000000000043" // Course à pied — Endurance fondamentale
        SessionType.SWIMMING -> "20000000-0000-4000-8000-000000000049" // Natation — Crawl continu
        SessionType.CYCLING -> "20000000-0000-4000-8000-000000000055" // Vélo — Endurance continue
        SessionType.ENDURANCE, SessionType.SPORT -> "20000000-0000-4000-8000-000000000057" // Rameur — Endurance continue
        else -> "20000000-0000-4000-8000-000000000043"
    }
}
