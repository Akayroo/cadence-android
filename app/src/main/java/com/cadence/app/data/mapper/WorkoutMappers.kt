package com.cadence.app.data.mapper

import com.cadence.app.data.local.entity.DailyCheckInEntity
import com.cadence.app.data.local.entity.ExerciseLogEntity
import com.cadence.app.data.local.entity.ExerciseLogWithSets
import com.cadence.app.data.local.entity.SetLogEntity
import com.cadence.app.data.local.entity.WorkoutSessionEntity
import com.cadence.app.data.local.entity.WorkoutSessionWithLogs
import com.cadence.app.domain.model.DailyCheckIn
import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.SetLog
import com.cadence.app.domain.model.WorkoutSession

fun SetLogEntity.toDomain(): SetLog = SetLog(
    id = id,
    exerciseLogId = exerciseLogId,
    setNumber = setNumber,
    setType = setType,
    reps = reps,
    repsRight = repsRight,
    weightKg = weightKg,
    bodyWeightSnapshotKg = bodyWeightSnapshotKg,
    durationSeconds = durationSeconds,
    distanceMeters = distanceMeters,
    inclinePercent = inclinePercent,
    avgSpeedKmh = avgSpeedKmh,
    machineCalories = machineCalories,
    avgHeartRate = avgHeartRate,
    rir = rir,
    rirRight = rirRight,
    restSeconds = restSeconds,
    isCompleted = isCompleted,
    isFailed = isFailed,
    notes = notes,
    completedAt = completedAt,
)

fun SetLog.toEntity(): SetLogEntity = SetLogEntity(
    id = id,
    exerciseLogId = exerciseLogId,
    setNumber = setNumber,
    setType = setType,
    reps = reps,
    repsRight = repsRight,
    weightKg = weightKg,
    bodyWeightSnapshotKg = bodyWeightSnapshotKg,
    durationSeconds = durationSeconds,
    distanceMeters = distanceMeters,
    inclinePercent = inclinePercent,
    avgSpeedKmh = avgSpeedKmh,
    machineCalories = machineCalories,
    avgHeartRate = avgHeartRate,
    rir = rir,
    rirRight = rirRight,
    restSeconds = restSeconds,
    isCompleted = isCompleted,
    isFailed = isFailed,
    notes = notes,
    completedAt = completedAt,
)

fun ExerciseLogWithSets.toDomain(): ExerciseLog = ExerciseLog(
    id = exerciseLog.id,
    workoutSessionId = exerciseLog.workoutSessionId,
    exerciseId = exerciseLog.exerciseId,
    orderIndex = exerciseLog.orderIndex,
    supersetGroupId = exerciseLog.supersetGroupId,
    isSkipped = exerciseLog.isSkipped,
    weightEntryModeOverride = exerciseLog.weightEntryModeOverride,
    pulleyRatio = exerciseLog.pulleyRatio,
    gripVariant = exerciseLog.gripVariant,
    notes = exerciseLog.notes,
    sets = sets.sortedBy { it.setNumber }.map { it.toDomain() },
)

fun ExerciseLog.toEntity(): ExerciseLogEntity = ExerciseLogEntity(
    id = id,
    workoutSessionId = workoutSessionId,
    exerciseId = exerciseId,
    orderIndex = orderIndex,
    supersetGroupId = supersetGroupId,
    isSkipped = isSkipped,
    weightEntryModeOverride = weightEntryModeOverride,
    pulleyRatio = pulleyRatio,
    gripVariant = gripVariant,
    notes = notes,
)

fun WorkoutSessionWithLogs.toDomain(): WorkoutSession = WorkoutSession(
    id = session.id,
    routineId = session.routineId,
    routineDayId = session.routineDayId,
    name = session.name,
    date = session.date,
    startedAt = session.startedAt,
    endedAt = session.endedAt,
    sessionType = session.sessionType,
    status = session.status,
    sessionRpe = session.sessionRpe,
    preFatigueLevel = session.preFatigueLevel,
    isDeload = session.isDeload,
    notes = session.notes,
    externalSource = session.externalSource,
    externalId = session.externalId,
    avgHeartRate = session.avgHeartRate,
    maxHeartRate = session.maxHeartRate,
    elevationGainMeters = session.elevationGainMeters,
    updatedAt = session.updatedAt,
    exerciseLogs = exerciseLogs.sortedBy { it.exerciseLog.orderIndex }.map { it.toDomain() },
)

fun WorkoutSession.toEntity(): WorkoutSessionEntity = WorkoutSessionEntity(
    id = id,
    routineId = routineId,
    routineDayId = routineDayId,
    name = name,
    date = date,
    startedAt = startedAt,
    endedAt = endedAt,
    sessionType = sessionType,
    status = status,
    sessionRpe = sessionRpe,
    preFatigueLevel = preFatigueLevel,
    isDeload = isDeload,
    notes = notes,
    externalSource = externalSource,
    externalId = externalId,
    avgHeartRate = avgHeartRate,
    maxHeartRate = maxHeartRate,
    elevationGainMeters = elevationGainMeters,
    updatedAt = updatedAt,
)

fun DailyCheckInEntity.toDomain(): DailyCheckIn = DailyCheckIn(
    id = id,
    date = date,
    sleepHours = sleepHours,
    sleepQuality = sleepQuality,
    energyLevel = energyLevel,
    stressLevel = stressLevel,
    sorenessLevel = sorenessLevel,
    painNotes = painNotes,
    waterMl = waterMl,
    restingHeartRate = restingHeartRate,
    notes = notes,
    updatedAt = updatedAt,
)

fun DailyCheckIn.toEntity(): DailyCheckInEntity = DailyCheckInEntity(
    id = id,
    date = date,
    sleepHours = sleepHours,
    sleepQuality = sleepQuality,
    energyLevel = energyLevel,
    stressLevel = stressLevel,
    sorenessLevel = sorenessLevel,
    painNotes = painNotes,
    waterMl = waterMl,
    restingHeartRate = restingHeartRate,
    notes = notes,
    updatedAt = updatedAt,
)
