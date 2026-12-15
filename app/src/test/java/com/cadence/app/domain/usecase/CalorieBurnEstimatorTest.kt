package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.domain.model.WorkoutSession
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Test

class CalorieBurnEstimatorTest {

    private val estimator = CalorieBurnEstimator()

    @Test
    fun `running burns more than strength for same duration`() {
        val start = Instant.parse("2026-12-15T10:00:00Z")
        val end = start.plusSeconds(3600)
        val strength = WorkoutSession(
            id = "s1",
            name = "Muscu",
            date = LocalDate.of(2026, 12, 15),
            startedAt = start,
            endedAt = end,
            sessionType = SessionType.STRENGTH,
            status = SessionStatus.COMPLETED,
            updatedAt = end,
        )
        val running = strength.copy(id = "s2", sessionType = SessionType.RUNNING)

        val kcalStrength = estimator.estimateKcal(strength, 75.0)
        val kcalRun = estimator.estimateKcal(running, 75.0)

        assertTrue(kcalStrength in 300..450)
        assertTrue(kcalRun > kcalStrength)
    }

    @Test
    fun `higher rpe increases estimated calorie burn`() {
        val start = Instant.parse("2026-12-15T10:00:00Z")
        val end = start.plusSeconds(3600)
        val easy = WorkoutSession(
            id = "s1",
            name = "Hybride",
            date = LocalDate.of(2026, 12, 15),
            startedAt = start,
            endedAt = end,
            sessionType = SessionType.HYBRID,
            sessionRpe = 5.0,
            status = SessionStatus.COMPLETED,
            updatedAt = end,
        )
        val hard = easy.copy(id = "s2", sessionRpe = 9.0)

        assertTrue(estimator.estimateKcal(hard, 80.0) > estimator.estimateKcal(easy, 80.0))
    }
}
