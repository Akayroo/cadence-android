package com.cadence.app.domain.model

import com.cadence.app.core.model.RecordType
import java.time.Instant
import java.time.LocalDate

data class PersonalRecord(
    val id: String,
    val exerciseId: String,
    val recordType: RecordType,
    val value: Double,
    val date: LocalDate,
    val setLogId: String? = null,
    val workoutSessionId: String? = null,
)

data class BodyMetric(
    val id: String,
    val date: LocalDate,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val armCm: Double? = null,
    val chestCm: Double? = null,
    val thighCm: Double? = null,
    val calfCm: Double? = null,
    val notes: String = "",
    val updatedAt: Instant,
)

data class ExerciseSessionStats(
    val sessionId: String,
    val date: LocalDate,
    val bestWeightKg: Double?,
    val bestE1RmKg: Double?,
    val totalTonnageKg: Double,
    val maxReps: Double?,
    val totalDurationSeconds: Int,
    val totalDistanceMeters: Double,
)

data class StagnationAlert(
    val exerciseId: String,
    val exerciseName: String,
    val sessionsAnalyzed: Int,
    val lastSessionDate: LocalDate,
)

data class WeightTrendPoint(
    val date: LocalDate,
    val rawWeightKg: Double,
    val movingAvg7dKg: Double,
    val movingAvg14dKg: Double,
    val ewmaKg: Double,
)
