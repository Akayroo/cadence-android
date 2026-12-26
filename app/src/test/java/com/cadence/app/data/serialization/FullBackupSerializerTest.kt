package com.cadence.app.data.serialization

import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.EquipmentCategory
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.RecordType
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FullBackupSerializerTest {

    private val serializer = FullBackupSerializer()

    @Test
    fun `encode decode and preview round-trip succeeds`() {
        val payload = FullBackupPayload(
            exportSchemaVersion = 1,
            exportedAt = "2026-12-14T10:00:00Z",
            appVersion = "1.0.0",
            databaseVersion = 5,
            equipment = listOf(
                EquipmentDto(
                    id = "eq-1",
                    name = "Barre olympique",
                    category = EquipmentCategory.BARBELL,
                    isAvailable = true,
                    updatedAtEpochMillis = 1_700_000_000_000L,
                ),
            ),
            exercises = listOf(
                ExerciseDto(
                    id = "ex-1",
                    name = "Développé couché",
                    primaryMuscle = MuscleGroup.CHEST,
                    secondaryMuscles = listOf(SecondaryMuscleDto(MuscleGroup.TRICEPS, 0.5)),
                    movementPattern = MovementPattern.HORIZONTAL_PUSH,
                    trackingType = ExerciseTrackingType.WEIGHT_REPS,
                    difficulty = DifficultyLevel.INTERMEDIATE,
                    equipmentRequirements = listOf(ExerciseEquipmentDto("eq-1", isRequired = true)),
                    updatedAtEpochMillis = 1_700_000_000_000L,
                ),
            ),
            routines = listOf(
                RoutineBackupDto(
                    id = "r-1",
                    name = "Upper / Lower",
                    goal = RoutineGoal.STRENGTH,
                    weeklyFrequency = 4,
                    estimatedDurationMinutes = 60,
                    isActive = true,
                    updatedAtEpochMillis = 1_700_000_000_000L,
                    equipmentIds = listOf("eq-1"),
                    days = listOf(
                        RoutineDayBackupDto(
                            id = "rd-1",
                            name = "Upper A",
                            orderIndex = 0,
                            exercises = listOf(
                                RoutineExerciseBackupDto(
                                    id = "re-1",
                                    exerciseId = "ex-1",
                                    orderIndex = 0,
                                    targetSets = 4,
                                    targetRepsMin = 5,
                                    targetRepsMax = 8,
                                    restSeconds = 120,
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            workoutSessions = listOf(
                WorkoutSessionBackupDto(
                    id = "ws-1",
                    routineId = "r-1",
                    routineDayId = "rd-1",
                    name = "Upper A",
                    date = "2026-12-14",
                    startedAtEpochMillis = 1_700_000_000_000L,
                    endedAtEpochMillis = 1_700_003_600_000L,
                    sessionType = SessionType.STRENGTH,
                    status = SessionStatus.COMPLETED,
                    updatedAtEpochMillis = 1_700_003_600_000L,
                    exerciseLogs = listOf(
                        ExerciseLogBackupDto(
                            id = "log-1",
                            exerciseId = "ex-1",
                            orderIndex = 0,
                            setLogs = listOf(
                                SetLogBackupDto(
                                    id = "set-1",
                                    setNumber = 1,
                                    setType = SetType.NORMAL,
                                    reps = 6.0,
                                    weightKg = 80.0,
                                    isCompleted = true,
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            dailyCheckIns = listOf(
                DailyCheckInBackupDto(
                    id = "ci-1",
                    date = "2026-12-14",
                    sleepHours = 7.5,
                    waterMl = 2000,
                    updatedAtEpochMillis = 1_700_000_000_000L,
                ),
            ),
            personalRecords = listOf(
                PersonalRecordBackupDto(
                    id = "pr-1",
                    exerciseId = "ex-1",
                    recordType = RecordType.ESTIMATED_1RM,
                    value = 96.0,
                    date = "2026-12-14",
                    setLogId = "set-1",
                    workoutSessionId = "ws-1",
                ),
            ),
            bodyMetrics = listOf(
                BodyMetricBackupDto(
                    id = "bm-1",
                    date = "2026-12-14",
                    weightKg = 76.4,
                    updatedAtEpochMillis = 1_700_000_000_000L,
                ),
            ),
        )

        val encoded = serializer.encode(payload)
        val decoded = serializer.decode(encoded).getOrThrow()
        assertEquals(payload, decoded)

        val summary = serializer.preview(encoded).getOrThrow()
        assertEquals(1, summary.equipmentCount)
        assertEquals(1, summary.exerciseCount)
        assertEquals(1, summary.routineCount)
        assertEquals(1, summary.workoutSessionCount)
        assertEquals(1, summary.setCount)
        assertEquals(1, summary.dailyCheckInCount)
        assertEquals(1, summary.personalRecordCount)
        assertEquals(1, summary.bodyMetricCount)
    }

    @Test
    fun `decode rejects unsupported schema version and malformed json`() {
        val futureJson = """{"exportSchemaVersion":99,"exportedAt":"2026-12-14T10:00:00Z"}"""
        assertTrue(serializer.decode(futureJson).isFailure)
        assertTrue(serializer.decode("   ").isFailure)
        assertTrue(serializer.decode("{not-json").isFailure)
    }
}
