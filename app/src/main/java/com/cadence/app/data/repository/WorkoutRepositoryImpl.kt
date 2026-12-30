package com.cadence.app.data.repository

import com.cadence.app.core.model.PulleyRatio
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.data.local.dao.RoutineDao
import com.cadence.app.data.local.dao.WorkoutDao
import com.cadence.app.data.local.entity.ExerciseLogEntity
import com.cadence.app.data.local.entity.RoutineExerciseEntity
import com.cadence.app.data.local.entity.SetLogEntity
import com.cadence.app.data.local.entity.WorkoutSessionEntity
import com.cadence.app.data.mapper.toDomain
import com.cadence.app.data.mapper.toEntity
import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.ImportedActivity
import com.cadence.app.domain.model.PreviousExercisePerformance
import com.cadence.app.domain.model.Routine
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.model.SetLog
import com.cadence.app.domain.model.WorkoutSession
import com.cadence.app.domain.repository.PersonalRecordRepository
import com.cadence.app.domain.repository.WorkoutRepository
import com.cadence.app.domain.usecase.ImportGarminActivityUseCase
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class WorkoutRepositoryImpl @Inject constructor(
    private val workoutDao: WorkoutDao,
    private val routineDao: RoutineDao,
    private val personalRecordRepository: PersonalRecordRepository,
    private val importGarminActivityUseCase: ImportGarminActivityUseCase,
) : WorkoutRepository {

    override fun observeActiveSession(): Flow<WorkoutSession?> =
        workoutDao.observeActiveSession().map { it?.toDomain() }

    override fun observeCompletedSessions(): Flow<List<WorkoutSession>> =
        workoutDao.observeCompletedSessions().map { list -> list.map { it.toDomain() } }

    override fun observeSessionById(sessionId: String): Flow<WorkoutSession?> =
        workoutDao.observeSessionById(sessionId).map { it?.toDomain() }

    override suspend fun getSessionById(sessionId: String): WorkoutSession? =
        workoutDao.getSessionById(sessionId)?.toDomain()

    override suspend fun startOrResumeFreeSession(
        name: String,
        sessionType: SessionType,
    ): WorkoutSession {
        val existing = workoutDao.getActiveSession()
        if (existing != null) return existing.toDomain()

        val now = Instant.now()
        val session = WorkoutSessionEntity(
            id = UUID.randomUUID().toString(),
            name = name,
            date = LocalDate.now(),
            startedAt = now,
            sessionType = sessionType,
            status = SessionStatus.IN_PROGRESS,
            updatedAt = now,
        )
        workoutDao.upsertSession(session)
        return workoutDao.getSessionById(session.id)!!.toDomain()
    }

    override suspend fun startSessionFromRoutineDay(
        routine: Routine,
        day: RoutineDay,
    ): WorkoutSession {
        val existing = workoutDao.getActiveSession()
        if (existing != null) return existing.toDomain()

        val now = Instant.now()
        val sessionId = UUID.randomUUID().toString()
        val sessionType = when (routine.goal) {
            RoutineGoal.STRENGTH -> SessionType.STRENGTH
            RoutineGoal.HYPERTROPHY -> SessionType.HYPERTROPHY
            RoutineGoal.ENDURANCE -> SessionType.ENDURANCE
            RoutineGoal.MAINTENANCE -> SessionType.HYBRID
            RoutineGoal.LIGHT_REHAB -> SessionType.RECOVERY
        }

        val sessionEntity = WorkoutSessionEntity(
            id = sessionId,
            routineId = routine.id,
            routineDayId = day.id,
            name = "${routine.name} — ${day.name}",
            date = LocalDate.now(),
            startedAt = now,
            sessionType = sessionType,
            status = SessionStatus.IN_PROGRESS,
            updatedAt = now,
        )
        workoutDao.upsertSession(sessionEntity)

        day.exercises.sortedBy { it.orderIndex }.forEachIndexed { index, routineEx ->
            val logId = UUID.randomUUID().toString()
            val lastPerf = getLastPerformance(routineEx.exerciseId)
            workoutDao.upsertExerciseLog(
                ExerciseLogEntity(
                    id = logId,
                    workoutSessionId = sessionId,
                    exerciseId = routineEx.exerciseId,
                    orderIndex = index,
                    supersetGroupId = routineEx.supersetGroupId,
                    weightEntryModeOverride = lastPerf?.weightEntryModeOverride,
                    pulleyRatio = lastPerf?.pulleyRatio,
                    gripVariant = lastPerf?.gripVariant.orEmpty(),
                    notes = routineEx.notes,
                ),
            )
            val targetCount = routineEx.targetSets.coerceAtLeast(1)
            val sets = (0 until targetCount).map { setIdx ->
                val prev = lastPerf?.sets?.getOrNull(setIdx) ?: lastPerf?.sets?.lastOrNull()
                SetLogEntity(
                    id = UUID.randomUUID().toString(),
                    exerciseLogId = logId,
                    setNumber = setIdx + 1,
                    setType = SetType.NORMAL,
                    reps = prev?.reps ?: routineEx.targetRepsMin?.toDouble(),
                    repsRight = prev?.repsRight,
                    weightKg = prev?.weightKg ?: routineEx.targetWeightKg,
                    durationSeconds = prev?.durationSeconds ?: routineEx.targetDurationSeconds,
                    distanceMeters = prev?.distanceMeters ?: routineEx.targetDistanceMeters,
                    rir = prev?.rir ?: routineEx.targetRir,
                    rirRight = prev?.rirRight,
                    restSeconds = routineEx.restSeconds,
                    isCompleted = false,
                )
            }
            workoutDao.upsertSetLogs(sets)
        }

        return workoutDao.getSessionById(sessionId)!!.toDomain()
    }

    override suspend fun updateRoutineDayFromSession(
        routineDayId: String,
        session: WorkoutSession,
    ) {
        val routineId = session.routineId ?: return
        val routine = routineDao.getWithDetailsById(routineId)?.toDomain() ?: return
        val existingDay = routine.days.firstOrNull { it.id == routineDayId } ?: return
        val existingByExerciseId = existingDay.exercises.associateBy { it.exerciseId }

        val updatedExercises = session.exerciseLogs
            .filter { !it.isSkipped }
            .sortedBy { it.orderIndex }
            .mapIndexed { index, log ->
                val prevTarget = existingByExerciseId[log.exerciseId]
                val completedSets = log.sets.filter { it.isCompleted }.ifEmpty { log.sets }
                RoutineExerciseEntity(
                    id = prevTarget?.id ?: UUID.randomUUID().toString(),
                    routineDayId = routineDayId,
                    exerciseId = log.exerciseId,
                    orderIndex = index,
                    supersetGroupId = log.supersetGroupId,
                    targetSets = completedSets.size.coerceAtLeast(1),
                    targetRepsMin = prevTarget?.targetRepsMin ?: completedSets.firstOrNull()?.reps?.toInt(),
                    targetRepsMax = prevTarget?.targetRepsMax ?: completedSets.firstOrNull()?.reps?.toInt(),
                    targetWeightKg = prevTarget?.targetWeightKg ?: completedSets.firstOrNull()?.weightKg,
                    targetDurationSeconds = prevTarget?.targetDurationSeconds ?: completedSets.firstOrNull()?.durationSeconds,
                    targetDistanceMeters = prevTarget?.targetDistanceMeters ?: completedSets.firstOrNull()?.distanceMeters,
                    targetRir = prevTarget?.targetRir ?: completedSets.firstOrNull()?.rir,
                    restSeconds = prevTarget?.restSeconds ?: 90,
                    notes = prevTarget?.notes ?: log.notes,
                )
            }

        routineDao.replaceExercisesForDay(routineDayId, updatedExercises)
    }

    override suspend fun getLastPerformance(exerciseId: String): PreviousExercisePerformance? {
        val lastLog = workoutDao.getLastCompletedExerciseLog(exerciseId) ?: return null
        val parentSession = workoutDao.getSessionById(lastLog.exerciseLog.workoutSessionId)
        val completedSets = lastLog.sets
            .sortedBy { it.setNumber }
            .filter { it.isCompleted }
            .map { it.toDomain() }
        if (completedSets.isEmpty()) return null

        return PreviousExercisePerformance(
            exerciseId = exerciseId,
            date = parentSession?.session?.date ?: LocalDate.now(),
            sets = completedSets,
            weightEntryModeOverride = lastLog.exerciseLog.weightEntryModeOverride,
            pulleyRatio = lastLog.exerciseLog.pulleyRatio,
            gripVariant = lastLog.exerciseLog.gripVariant,
        )
    }

    override suspend fun addExerciseToSession(
        sessionId: String,
        exerciseId: String,
        defaultSetCount: Int,
    ): ExerciseLog {
        val session = workoutDao.getSessionById(sessionId)
        val nextOrder = (session?.exerciseLogs?.maxOfOrNull { it.exerciseLog.orderIndex } ?: -1) + 1
        val logId = UUID.randomUUID().toString()
        val lastPerf = getLastPerformance(exerciseId)
        val logEntity = ExerciseLogEntity(
            id = logId,
            workoutSessionId = sessionId,
            exerciseId = exerciseId,
            orderIndex = nextOrder,
            weightEntryModeOverride = lastPerf?.weightEntryModeOverride,
            pulleyRatio = lastPerf?.pulleyRatio,
            gripVariant = lastPerf?.gripVariant.orEmpty(),
        )
        workoutDao.upsertExerciseLog(logEntity)

        val initialSets = if (defaultSetCount <= 0) {
            emptyList()
        } else if (lastPerf != null && lastPerf.sets.isNotEmpty()) {
            lastPerf.sets.mapIndexed { index, prev ->
                SetLogEntity(
                    id = UUID.randomUUID().toString(),
                    exerciseLogId = logId,
                    setNumber = index + 1,
                    setType = SetType.NORMAL,
                    reps = prev.reps,
                    repsRight = prev.repsRight,
                    weightKg = prev.weightKg,
                    durationSeconds = prev.durationSeconds,
                    distanceMeters = prev.distanceMeters,
                    inclinePercent = prev.inclinePercent,
                    avgSpeedKmh = prev.avgSpeedKmh,
                    machineCalories = prev.machineCalories,
                    avgHeartRate = prev.avgHeartRate,
                    rir = prev.rir,
                    rirRight = prev.rirRight,
                    isCompleted = false,
                )
            }
        } else {
            (1..defaultSetCount).map { number ->
                SetLogEntity(
                    id = UUID.randomUUID().toString(),
                    exerciseLogId = logId,
                    setNumber = number,
                    setType = SetType.NORMAL,
                    isCompleted = false,
                )
            }
        }
        if (initialSets.isNotEmpty()) {
            workoutDao.upsertSetLogs(initialSets)
        }

        return ExerciseLog(
            id = logId,
            workoutSessionId = sessionId,
            exerciseId = exerciseId,
            orderIndex = nextOrder,
            weightEntryModeOverride = logEntity.weightEntryModeOverride,
            pulleyRatio = logEntity.pulleyRatio,
            gripVariant = logEntity.gripVariant,
            sets = initialSets.map { it.toDomain() },
        )
    }

    override suspend fun replaceExerciseInLog(
        exerciseLogId: String,
        newExerciseId: String,
        defaultSetCount: Int,
    ) {
        val active = workoutDao.getActiveSession() ?: return
        val existingLog = active.exerciseLogs.firstOrNull { it.exerciseLog.id == exerciseLogId } ?: return
        val lastPerf = getLastPerformance(newExerciseId)

        workoutDao.upsertExerciseLog(
            existingLog.exerciseLog.copy(
                exerciseId = newExerciseId,
                isSkipped = false,
                weightEntryModeOverride = lastPerf?.weightEntryModeOverride,
                pulleyRatio = lastPerf?.pulleyRatio,
                gripVariant = lastPerf?.gripVariant.orEmpty(),
            ),
        )
        // Clear old uncompleted sets and prefill for new exercise if none completed yet
        val hasCompleted = existingLog.sets.any { it.isCompleted }
        if (!hasCompleted) {
            existingLog.sets.forEach { workoutDao.deleteSetLogById(it.id) }
            val newSets = if (defaultSetCount <= 0) {
                emptyList()
            } else if (lastPerf != null && lastPerf.sets.isNotEmpty()) {
                lastPerf.sets.mapIndexed { index, prev ->
                    SetLogEntity(
                        id = UUID.randomUUID().toString(),
                        exerciseLogId = exerciseLogId,
                        setNumber = index + 1,
                        setType = SetType.NORMAL,
                        reps = prev.reps,
                        repsRight = prev.repsRight,
                        weightKg = prev.weightKg,
                        durationSeconds = prev.durationSeconds,
                        distanceMeters = prev.distanceMeters,
                        inclinePercent = prev.inclinePercent,
                        avgSpeedKmh = prev.avgSpeedKmh,
                        machineCalories = prev.machineCalories,
                        avgHeartRate = prev.avgHeartRate,
                        rir = prev.rir,
                        rirRight = prev.rirRight,
                        isCompleted = false,
                    )
                }
            } else {
                (1..defaultSetCount).map { number ->
                    SetLogEntity(
                        id = UUID.randomUUID().toString(),
                        exerciseLogId = exerciseLogId,
                        setNumber = number,
                        setType = SetType.NORMAL,
                    )
                }
            }
            if (newSets.isNotEmpty()) {
                workoutDao.upsertSetLogs(newSets)
            }
        }
    }

    override suspend fun updateExerciseLogSetup(
        exerciseLogId: String,
        weightEntryModeOverride: WeightEntryMode?,
        pulleyRatio: PulleyRatio?,
        gripVariant: String,
    ) {
        workoutDao.updateExerciseLogSetup(
            exerciseLogId = exerciseLogId,
            weightEntryModeOverride = weightEntryModeOverride,
            pulleyRatio = pulleyRatio,
            gripVariant = gripVariant.trim(),
        )
    }

    override suspend fun setExerciseSkipped(exerciseLogId: String, isSkipped: Boolean) {
        workoutDao.updateExerciseSkipped(exerciseLogId, isSkipped)
    }

    override suspend fun setSupersetGroup(exerciseLogId: String, supersetGroupId: String?) {
        workoutDao.updateSupersetGroup(exerciseLogId, supersetGroupId)
    }

    override suspend fun moveExerciseLog(sessionId: String, exerciseLogId: String, delta: Int) {
        val session = getSessionById(sessionId) ?: return
        val ordered = session.exerciseLogs.sortedBy { it.orderIndex }
        val index = ordered.indexOfFirst { it.id == exerciseLogId }
        if (index < 0) return
        val targetIndex = (index + delta).coerceIn(0, ordered.lastIndex)
        if (index == targetIndex) return

        val first = ordered[index]
        val second = ordered[targetIndex]
        workoutDao.upsertExerciseLog(first.copy(orderIndex = second.orderIndex).toEntity())
        workoutDao.upsertExerciseLog(second.copy(orderIndex = first.orderIndex).toEntity())
    }

    override suspend fun removeExerciseLog(exerciseLogId: String) {
        workoutDao.deleteExerciseLogById(exerciseLogId)
    }

    override suspend fun upsertSetLog(setLog: SetLog) {
        workoutDao.upsertSetLog(setLog.toEntity())
    }

    override suspend fun deleteSetLog(setLogId: String) {
        workoutDao.deleteSetLogById(setLogId)
    }

    override suspend fun completeSession(
        sessionId: String,
        sessionRpe: Double?,
        preFatigueLevel: Int?,
        notes: String,
        sessionType: SessionType?,
    ) {
        val current = workoutDao.getSessionById(sessionId)?.session ?: return
        val now = Instant.now()
        workoutDao.upsertSession(
            current.copy(
                sessionType = sessionType ?: current.sessionType,
                status = SessionStatus.COMPLETED,
                endedAt = now,
                sessionRpe = sessionRpe,
                preFatigueLevel = preFatigueLevel,
                notes = notes.trim(),
                updatedAt = now,
            ),
        )
        personalRecordRepository.recalculateAllRecords()
    }

    override suspend fun cancelSession(sessionId: String) {
        val current = workoutDao.getSessionById(sessionId)?.session ?: return
        val now = Instant.now()
        workoutDao.upsertSession(
            current.copy(
                status = SessionStatus.CANCELLED,
                endedAt = now,
                updatedAt = now,
            ),
        )
    }

    override suspend fun updateSessionNotes(sessionId: String, notes: String) {
        val current = workoutDao.getSessionById(sessionId)?.session ?: return
        workoutDao.upsertSession(
            current.copy(
                notes = notes.trim(),
                updatedAt = Instant.now(),
            ),
        )
    }

    override suspend fun deleteSession(sessionId: String) {
        workoutDao.deleteSessionById(sessionId)
        personalRecordRepository.recalculateAllRecords()
    }

    override suspend fun isActivityAlreadyImported(
        externalSource: String,
        externalId: String,
    ): Boolean = workoutDao.existsByExternalId(externalSource, externalId)

    override suspend fun findMatchingSessionCandidate(activity: ImportedActivity): WorkoutSession? {
        val sameDay = workoutDao.getSessionsByDate(activity.date).map { it.toDomain() }
        return importGarminActivityUseCase.findMatchingCandidate(activity, sameDay)
    }

    override suspend fun importGarminActivity(
        activity: ImportedActivity,
        attachToSessionId: String?,
    ): WorkoutSession {
        val now = Instant.now()
        val exerciseId = importGarminActivityUseCase.defaultBuiltInExerciseIdFor(activity.sessionType)

        if (attachToSessionId != null) {
            val existing = workoutDao.getSessionById(attachToSessionId)
            if (existing != null) {
                workoutDao.upsertSession(
                    existing.session.copy(
                        status = SessionStatus.COMPLETED,
                        endedAt = activity.endedAt,
                        externalSource = activity.externalSource,
                        externalId = activity.externalId,
                        avgHeartRate = activity.avgHeartRate,
                        maxHeartRate = activity.maxHeartRate,
                        elevationGainMeters = activity.elevationGainMeters,
                        updatedAt = now,
                    ),
                )
                val logId = UUID.randomUUID().toString()
                val nextOrder = (existing.exerciseLogs.maxOfOrNull { it.exerciseLog.orderIndex } ?: -1) + 1
                workoutDao.upsertExerciseLog(
                    ExerciseLogEntity(
                        id = logId,
                        workoutSessionId = attachToSessionId,
                        exerciseId = exerciseId,
                        orderIndex = nextOrder,
                    ),
                )
                workoutDao.upsertSetLog(
                    SetLogEntity(
                        id = UUID.randomUUID().toString(),
                        exerciseLogId = logId,
                        setNumber = 1,
                        setType = SetType.NORMAL,
                        durationSeconds = activity.durationSeconds,
                        distanceMeters = activity.distanceMeters,
                        isCompleted = true,
                        completedAt = activity.endedAt,
                    ),
                )
                personalRecordRepository.recalculateAllRecords()
                return workoutDao.getSessionById(attachToSessionId)!!.toDomain()
            }
        }

        val sessionId = UUID.randomUUID().toString()
        workoutDao.upsertSession(
            WorkoutSessionEntity(
                id = sessionId,
                name = activity.title,
                date = activity.date,
                startedAt = activity.startedAt,
                endedAt = activity.endedAt,
                sessionType = activity.sessionType,
                status = SessionStatus.COMPLETED,
                externalSource = activity.externalSource,
                externalId = activity.externalId,
                avgHeartRate = activity.avgHeartRate,
                maxHeartRate = activity.maxHeartRate,
                elevationGainMeters = activity.elevationGainMeters,
                updatedAt = now,
            ),
        )
        val logId = UUID.randomUUID().toString()
        workoutDao.upsertExerciseLog(
            ExerciseLogEntity(
                id = logId,
                workoutSessionId = sessionId,
                exerciseId = exerciseId,
                orderIndex = 0,
            ),
        )
        workoutDao.upsertSetLog(
            SetLogEntity(
                id = UUID.randomUUID().toString(),
                exerciseLogId = logId,
                setNumber = 1,
                setType = SetType.NORMAL,
                durationSeconds = activity.durationSeconds,
                distanceMeters = activity.distanceMeters,
                isCompleted = true,
                completedAt = activity.endedAt,
            ),
        )
        personalRecordRepository.recalculateAllRecords()
        return workoutDao.getSessionById(sessionId)!!.toDomain()
    }
}
