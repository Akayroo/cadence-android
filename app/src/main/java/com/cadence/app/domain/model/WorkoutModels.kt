package com.cadence.app.domain.model

import com.cadence.app.core.model.PulleyRatio
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightEntryMode
import java.time.Instant
import java.time.LocalDate

data class SetLog(
    val id: String,
    val exerciseLogId: String,
    val setNumber: Int,
    val setType: SetType = SetType.NORMAL,
    val reps: Double? = null,
    val repsRight: Double? = null,
    val weightKg: Double? = null,
    val bodyWeightSnapshotKg: Double? = null,
    val durationSeconds: Int? = null,
    val distanceMeters: Double? = null,
    val inclinePercent: Double? = null,
    val avgSpeedKmh: Double? = null,
    val machineCalories: Int? = null,
    val avgHeartRate: Int? = null,
    val rir: Int? = null,
    val rirRight: Int? = null,
    val restSeconds: Int? = null,
    val isCompleted: Boolean = false,
    val isFailed: Boolean = false,
    val notes: String = "",
    val completedAt: Instant? = null,
)

data class ExerciseLog(
    val id: String,
    val workoutSessionId: String,
    val exerciseId: String,
    val orderIndex: Int,
    val supersetGroupId: String? = null,
    val isSkipped: Boolean = false,
    val weightEntryModeOverride: WeightEntryMode? = null,
    val pulleyRatio: PulleyRatio? = null,
    val gripVariant: String = "",
    val notes: String = "",
    val sets: List<SetLog> = emptyList(),
)

data class WorkoutSession(
    val id: String,
    val routineId: String? = null,
    val routineDayId: String? = null,
    val name: String,
    val date: LocalDate,
    val startedAt: Instant,
    val endedAt: Instant? = null,
    val sessionType: SessionType = SessionType.HYBRID,
    val status: SessionStatus = SessionStatus.IN_PROGRESS,
    val sessionRpe: Double? = null,
    val preFatigueLevel: Int? = null,
    val isDeload: Boolean = false,
    val notes: String = "",
    val externalSource: String? = null,
    val externalId: String? = null,
    val avgHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
    val elevationGainMeters: Double? = null,
    val updatedAt: Instant,
    val exerciseLogs: List<ExerciseLog> = emptyList(),
)

data class DailyCheckIn(
    val id: String,
    val date: LocalDate,
    val sleepHours: Double? = null,
    val sleepQuality: Int? = null,
    val energyLevel: Int? = null,
    val stressLevel: Int? = null,
    val sorenessLevel: Int? = null,
    val painNotes: String? = null,
    val waterMl: Int = 0,
    val restingHeartRate: Int? = null,
    val notes: String = "",
    val updatedAt: Instant,
)

data class PreviousExercisePerformance(
    val exerciseId: String,
    val date: LocalDate,
    val sets: List<SetLog>,
    val weightEntryModeOverride: WeightEntryMode? = null,
    val pulleyRatio: PulleyRatio? = null,
    val gripVariant: String = "",
)
