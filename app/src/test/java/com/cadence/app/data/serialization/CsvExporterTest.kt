package com.cadence.app.data.serialization

import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MediaType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.data.local.entity.BodyMetricEntity
import com.cadence.app.data.local.entity.ExerciseEntity
import com.cadence.app.data.local.entity.ExerciseLogEntity
import com.cadence.app.data.local.entity.ExerciseLogWithSets
import com.cadence.app.data.local.entity.SetLogEntity
import com.cadence.app.data.local.entity.WorkoutSessionEntity
import com.cadence.app.data.local.entity.WorkoutSessionWithLogs
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    private val exporter = CsvExporter()

    @Test
    fun `exportWorkoutSetsCsv escapes special characters and formats decimals with dot`() {
        val exercise = ExerciseEntity(
            id = "ex-1",
            name = "Développé couché, barre",
            alternativeNames = emptyList(),
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.HORIZONTAL_PUSH,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            weightEntryMode = WeightEntryMode.TOTAL_LOAD,
            paceUnit = null,
            difficulty = DifficultyLevel.INTERMEDIATE,
            instructions = "",
            commonMistakes = "",
            variantsNotes = "",
            progressionNotes = "",
            tags = emptyList(),
            mediaPath = null,
            mediaType = MediaType.NONE,
            mediaLicense = "",
            isBuiltIn = true,
            isArchived = false,
            updatedAt = Instant.EPOCH,
        )
        val workout = WorkoutSessionWithLogs(
            session = WorkoutSessionEntity(
                id = "ws-1",
                name = "Séance \"Force\"",
                date = LocalDate.of(2026, 12, 14),
                startedAt = Instant.ofEpochMilli(1_700_000_000_000L),
                sessionType = SessionType.STRENGTH,
                status = SessionStatus.COMPLETED,
                updatedAt = Instant.ofEpochMilli(1_700_003_600_000L),
            ),
            exerciseLogs = listOf(
                ExerciseLogWithSets(
                    exerciseLog = ExerciseLogEntity(
                        id = "log-1",
                        workoutSessionId = "ws-1",
                        exerciseId = "ex-1",
                        orderIndex = 0,
                    ),
                    sets = listOf(
                        SetLogEntity(
                            id = "set-1",
                            exerciseLogId = "log-1",
                            setNumber = 1,
                            setType = SetType.NORMAL,
                            reps = 5.0,
                            weightKg = 102.5,
                            rir = 2,
                            isCompleted = true,
                            notes = "Pause 1s, propre",
                        ),
                    ),
                ),
            ),
        )

        val csv = exporter.exportWorkoutSetsCsv(listOf(workout), mapOf("ex-1" to exercise))
        val lines = csv.trim().lines()
        assertTrue(lines[0].startsWith("session_id,session_date,session_name"))
        assertTrue(lines[1].contains("\"Séance \"\"Force\"\"\""))
        assertTrue(lines[1].contains("\"Développé couché, barre\""))
        assertTrue(lines[1].contains(",102.5,"))
        assertTrue(lines[1].contains("\"Pause 1s, propre\""))
    }

    @Test
    fun `exportBodyMetricsCsv formats headers and measurements`() {
        val metrics = listOf(
            BodyMetricEntity(
                id = "bm-1",
                date = LocalDate.of(2026, 12, 14),
                weightKg = 76.25,
                waistCm = 80.5,
                notes = "À jeun",
                updatedAt = Instant.parse("2026-12-14T07:00:00Z"),
            ),
        )
        val csv = exporter.exportBodyMetricsCsv(metrics)
        val lines = csv.trim().lines()
        assertTrue(lines[0] == "id,date,weight_kg,waist_cm,arm_cm,chest_cm,thigh_cm,calf_cm,notes,updated_at")
        assertTrue(lines[1].contains("bm-1,2026-12-14,76.25,80.5,,,,,À jeun,2026-12-14T07:00:00Z"))
    }
}
