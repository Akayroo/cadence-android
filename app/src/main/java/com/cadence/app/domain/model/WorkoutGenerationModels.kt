package com.cadence.app.domain.model

import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.core.model.SessionType

enum class GenerationMode {
    SINGLE_SESSION,
    WEEKLY_PROGRAM,
}

data class WorkoutGenerationRequest(
    val mode: GenerationMode = GenerationMode.SINGLE_SESSION,
    val goal: RoutineGoal = RoutineGoal.HYPERTROPHY,
    val availableSessionsPerWeek: Int = 3,
    val availableMinutes: Int = 45,
    val availableEquipmentIds: Set<String> = emptySet(),
    val targetMuscleGroups: Set<MuscleGroup> = emptySet(),
    val fatigueLevel: Int = 2,
    val sleepQuality: Int? = null,
    val recentHistoryWindowDays: Int = 7,
    val excludedExerciseIds: Set<String> = emptySet(),
    val painMuscles: Set<MuscleGroup> = emptySet(),
    val allow48hOverride: Boolean = false,
)

data class DecisionReason(
    val code: String,
    val title: String,
    val detail: String,
)

data class GeneratedWorkoutItem(
    val exercise: Exercise,
    val orderIndex: Int,
    val sets: Int,
    val repsMin: Int?,
    val repsMax: Int?,
    val durationSeconds: Int?,
    val suggestedWeightKg: Double?,
    val targetRir: Int,
    val restSeconds: Int,
    val rationale: String,
)

data class GeneratedWorkout(
    val name: String,
    val sessionType: SessionType,
    val items: List<GeneratedWorkoutItem>,
    val estimatedDurationMinutes: Int,
    val decisions: List<DecisionReason>,
)

data class GeneratedProgram(
    val name: String,
    val goal: RoutineGoal,
    val weeklyFrequency: Int,
    val days: List<GeneratedWorkout>,
    val decisions: List<DecisionReason>,
)
