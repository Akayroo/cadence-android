package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.domain.model.ImportedActivity
import com.cadence.app.domain.model.WorkoutSession
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImportGarminActivityUseCaseTest {

    private val useCase = ImportGarminActivityUseCase()
    private val now = Instant.parse("2026-12-11T10:00:00Z")
    private val today = LocalDate.of(2026, 12, 11)

    @Test
    fun `matches planned or in-progress endurance session on the same day`() {
        val activity = ImportedActivity(
            externalSource = "GARMIN_GPX",
            externalId = "gpx-1",
            title = "Footing",
            sessionType = SessionType.RUNNING,
            date = today,
            startedAt = now,
            endedAt = now.plusSeconds(1800),
            durationSeconds = 1800,
        )

        val completedRun = WorkoutSession("s1", name = "Done", date = today, startedAt = now, sessionType = SessionType.RUNNING, status = SessionStatus.COMPLETED, updatedAt = now)
        val plannedRun = WorkoutSession("s2", name = "Planned", date = today, startedAt = now, sessionType = SessionType.RUNNING, status = SessionStatus.PLANNED, updatedAt = now)
        val strengthSession = WorkoutSession("s3", name = "Push", date = today, startedAt = now, sessionType = SessionType.STRENGTH, status = SessionStatus.IN_PROGRESS, updatedAt = now)

        assertNull(useCase.findMatchingCandidate(activity, listOf(completedRun, strengthSession)))
        assertEquals("s2", useCase.findMatchingCandidate(activity, listOf(completedRun, plannedRun))?.id)
    }
}
