package com.cadence.app.domain.model

import com.cadence.app.core.model.RoutineGoal
import java.time.Instant

data class RoutineExercise(
    val id: String,
    val routineDayId: String,
    val exerciseId: String,
    val orderIndex: Int,
    val supersetGroupId: String? = null,
    val targetSets: Int = 3,
    val targetRepsMin: Int? = null,
    val targetRepsMax: Int? = null,
    val targetWeightKg: Double? = null,
    val targetDurationSeconds: Int? = null,
    val targetDistanceMeters: Double? = null,
    val targetRir: Int? = null,
    val restSeconds: Int = 90,
    val notes: String = "",
)

data class RoutineDay(
    val id: String,
    val routineId: String,
    val name: String,
    val dayOfWeek: Int? = null,
    val orderIndex: Int,
    val notes: String = "",
    val exercises: List<RoutineExercise> = emptyList(),
)

data class Routine(
    val id: String,
    val name: String,
    val goal: RoutineGoal = RoutineGoal.HYPERTROPHY,
    val weeklyFrequency: Int = 3,
    val estimatedDurationMinutes: Int = 60,
    val equipmentIds: Set<String> = emptySet(),
    val notes: String = "",
    val isActive: Boolean = false,
    val isArchived: Boolean = false,
    val updatedAt: Instant,
    val days: List<RoutineDay> = emptyList(),
)
