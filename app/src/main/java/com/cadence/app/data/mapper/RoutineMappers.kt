package com.cadence.app.data.mapper

import com.cadence.app.data.local.entity.RoutineDayEntity
import com.cadence.app.data.local.entity.RoutineDayWithExercises
import com.cadence.app.data.local.entity.RoutineEntity
import com.cadence.app.data.local.entity.RoutineEquipmentCrossRef
import com.cadence.app.data.local.entity.RoutineExerciseEntity
import com.cadence.app.data.local.entity.RoutineWithDetails
import com.cadence.app.domain.model.Routine
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.model.RoutineExercise

fun RoutineExerciseEntity.toDomain(): RoutineExercise = RoutineExercise(
    id = id,
    routineDayId = routineDayId,
    exerciseId = exerciseId,
    orderIndex = orderIndex,
    supersetGroupId = supersetGroupId,
    targetSets = targetSets,
    targetRepsMin = targetRepsMin,
    targetRepsMax = targetRepsMax,
    targetWeightKg = targetWeightKg,
    targetDurationSeconds = targetDurationSeconds,
    targetDistanceMeters = targetDistanceMeters,
    targetRir = targetRir,
    restSeconds = restSeconds,
    notes = notes,
)

fun RoutineExercise.toEntity(): RoutineExerciseEntity = RoutineExerciseEntity(
    id = id,
    routineDayId = routineDayId,
    exerciseId = exerciseId,
    orderIndex = orderIndex,
    supersetGroupId = supersetGroupId,
    targetSets = targetSets,
    targetRepsMin = targetRepsMin,
    targetRepsMax = targetRepsMax,
    targetWeightKg = targetWeightKg,
    targetDurationSeconds = targetDurationSeconds,
    targetDistanceMeters = targetDistanceMeters,
    targetRir = targetRir,
    restSeconds = restSeconds,
    notes = notes,
)

fun RoutineDayWithExercises.toDomain(): RoutineDay = RoutineDay(
    id = day.id,
    routineId = day.routineId,
    name = day.name,
    dayOfWeek = day.dayOfWeek,
    orderIndex = day.orderIndex,
    notes = day.notes,
    exercises = exercises.sortedBy { it.orderIndex }.map { it.toDomain() },
)

fun RoutineDay.toEntity(): RoutineDayEntity = RoutineDayEntity(
    id = id,
    routineId = routineId,
    name = name,
    dayOfWeek = dayOfWeek,
    orderIndex = orderIndex,
    notes = notes,
)

fun RoutineWithDetails.toDomain(): Routine = Routine(
    id = routine.id,
    name = routine.name,
    goal = routine.goal,
    weeklyFrequency = routine.weeklyFrequency,
    estimatedDurationMinutes = routine.estimatedDurationMinutes,
    equipmentIds = equipmentRefs.map { it.equipmentId }.toSet(),
    notes = routine.notes,
    isActive = routine.isActive,
    isArchived = routine.isArchived,
    updatedAt = routine.updatedAt,
    days = days.sortedBy { it.day.orderIndex }.map { it.toDomain() },
)

fun Routine.toEntity(): RoutineEntity = RoutineEntity(
    id = id,
    name = name,
    goal = goal,
    weeklyFrequency = weeklyFrequency,
    estimatedDurationMinutes = estimatedDurationMinutes,
    notes = notes,
    isActive = isActive,
    isArchived = isArchived,
    updatedAt = updatedAt,
)

fun Routine.toEquipmentRefs(): List<RoutineEquipmentCrossRef> =
    equipmentIds.map { equipmentId ->
        RoutineEquipmentCrossRef(
            routineId = id,
            equipmentId = equipmentId,
        )
    }
