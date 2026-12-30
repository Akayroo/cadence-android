package com.cadence.app.domain.usecase

import androidx.room.withTransaction
import com.cadence.app.BuildConfig
import com.cadence.app.data.local.CadenceDatabase
import com.cadence.app.data.local.dao.BackupDao
import com.cadence.app.data.local.entity.BodyMetricEntity
import com.cadence.app.data.local.entity.DailyCheckInEntity
import com.cadence.app.data.local.entity.EquipmentEntity
import com.cadence.app.data.local.entity.ExerciseEntity
import com.cadence.app.data.local.entity.ExerciseEquipmentCrossRef
import com.cadence.app.data.local.entity.ExerciseLogEntity
import com.cadence.app.data.local.entity.ExerciseSecondaryMuscleCrossRef
import com.cadence.app.data.local.entity.PersonalRecordEntity
import com.cadence.app.data.local.entity.RoutineDayEntity
import com.cadence.app.data.local.entity.RoutineEntity
import com.cadence.app.data.local.entity.RoutineEquipmentCrossRef
import com.cadence.app.data.local.entity.RoutineExerciseEntity
import com.cadence.app.data.local.entity.SetLogEntity
import com.cadence.app.data.local.entity.WorkoutSessionEntity
import com.cadence.app.data.serialization.BackupImportMode
import com.cadence.app.data.serialization.BackupImportReport
import com.cadence.app.data.serialization.BackupMergeEngine
import com.cadence.app.data.serialization.BackupPreviewSummary
import com.cadence.app.data.serialization.BodyMetricBackupDto
import com.cadence.app.data.serialization.CsvExporter
import com.cadence.app.data.serialization.DailyCheckInBackupDto
import com.cadence.app.data.serialization.EquipmentDto
import com.cadence.app.data.serialization.ExerciseDto
import com.cadence.app.data.serialization.ExerciseEquipmentDto
import com.cadence.app.data.serialization.ExerciseLogBackupDto
import com.cadence.app.data.serialization.FullBackupPayload
import com.cadence.app.data.serialization.FullBackupSerializer
import com.cadence.app.data.serialization.PersonalRecordBackupDto
import com.cadence.app.data.serialization.RoutineBackupDto
import com.cadence.app.data.serialization.RoutineDayBackupDto
import com.cadence.app.data.serialization.RoutineExerciseBackupDto
import com.cadence.app.data.serialization.SecondaryMuscleDto
import com.cadence.app.data.serialization.SetLogBackupDto
import com.cadence.app.data.serialization.WorkoutSessionBackupDto
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class BackupStats(
    val equipmentCount: Int = 0,
    val exerciseCount: Int = 0,
    val routineCount: Int = 0,
    val workoutSessionCount: Int = 0,
    val bodyMetricCount: Int = 0,
)

@Singleton
class BackupImportExportUseCase @Inject constructor(
    private val database: CadenceDatabase,
    private val backupDao: BackupDao,
    private val serializer: FullBackupSerializer,
    private val csvExporter: CsvExporter,
) {

    suspend fun getStats(): BackupStats {
        return BackupStats(
            equipmentCount = backupDao.getAllEquipment().size,
            exerciseCount = backupDao.getAllExercises().size,
            routineCount = backupDao.getAllRoutinesWithDetails().size,
            workoutSessionCount = backupDao.getAllWorkoutsWithLogs().size,
            bodyMetricCount = backupDao.getAllBodyMetrics().size,
        )
    }

    suspend fun exportFullBackupJson(): Result<String> = runCatching {
        val payload = buildCurrentPayload()
        serializer.encode(payload)
    }

    suspend fun exportWorkoutSetsCsv(): Result<String> = runCatching {
        val workouts = backupDao.getAllWorkoutsWithLogs()
        val exercisesById = backupDao.getAllExercises().associateBy { it.id }
        csvExporter.exportWorkoutSetsCsv(workouts, exercisesById)
    }

    suspend fun exportBodyMetricsCsv(): Result<String> = runCatching {
        val metrics = backupDao.getAllBodyMetrics()
        csvExporter.exportBodyMetricsCsv(metrics)
    }

    suspend fun exportFoodsCsv(): Result<String> = runCatching {
        val foods = backupDao.getAllFoods()
        csvExporter.exportFoodsCsv(foods)
    }

    suspend fun exportNutritionDailyCsv(): Result<String> = runCatching {
        val meals = backupDao.getAllMealsWithItems()
        csvExporter.exportNutritionDailyCsv(meals)
    }

    fun previewBackup(rawJson: String): Result<BackupPreviewSummary> {
        return serializer.preview(rawJson)
    }

    suspend fun importBackup(
        rawJson: String,
        mode: BackupImportMode,
        safetyBackupWriter: suspend (String) -> Unit,
    ): Result<BackupImportReport> = runCatching {
        val incoming = serializer.decode(rawJson).getOrThrow()
        when (mode) {
            BackupImportMode.REPLACE_ALL -> {
                val safetySnapshot = serializer.encode(buildCurrentPayload())
                safetyBackupWriter(safetySnapshot)
                replaceAll(incoming)
            }

            BackupImportMode.MERGE_BY_UUID -> {
                val existing = buildCurrentPayload()
                mergeByUuid(existing, incoming)
            }
        }
    }

    private suspend fun replaceAll(payload: FullBackupPayload): BackupImportReport {
        database.withTransaction {
            backupDao.clearAllUserData()
            upsertEquipment(payload.equipment)
            upsertExercises(payload.exercises, deleteChildrenFirst = false)
            upsertRoutines(payload.routines, deleteChildrenFirst = false)
            upsertWorkouts(payload.workoutSessions, deleteChildrenFirst = false)
            backupDao.upsertDailyCheckIns(payload.dailyCheckIns.map { it.toEntity() })
            upsertPersonalRecords(
                records = payload.personalRecords,
                knownExerciseIds = payload.exercises.map { it.id }.toSet(),
                knownWorkoutIds = payload.workoutSessions.map { it.id }.toSet(),
                knownSetIds = payload.workoutSessions.flatMap { ws ->
                    ws.exerciseLogs.flatMap { log -> log.setLogs.map { it.id } }
                }.toSet(),
            )
            backupDao.upsertBodyMetrics(payload.bodyMetrics.map { it.toEntity() })
        }
        return BackupImportReport(
            mode = BackupImportMode.REPLACE_ALL,
            equipmentImported = payload.equipment.size,
            exercisesImported = payload.exercises.size,
            routinesImported = payload.routines.size,
            workoutSessionsImported = payload.workoutSessions.size,
            dailyCheckInsImported = payload.dailyCheckIns.size,
            personalRecordsImported = payload.personalRecords.size,
            bodyMetricsImported = payload.bodyMetrics.size,
        )
    }

    private suspend fun mergeByUuid(
        existing: FullBackupPayload,
        incoming: FullBackupPayload,
    ): BackupImportReport {
        val merge = BackupMergeEngine.computeMerge(existing, incoming)
        val knownExerciseIds = (existing.exercises.map { it.id } + merge.exercisesToUpsert.map { it.id }).toSet()
        val knownWorkoutIds = (existing.workoutSessions.map { it.id } + merge.workoutsToUpsert.map { it.id }).toSet()
        val knownSetIds = (
            existing.workoutSessions.flatMap { ws -> ws.exerciseLogs.flatMap { l -> l.setLogs.map { it.id } } } +
                merge.workoutsToUpsert.flatMap { ws -> ws.exerciseLogs.flatMap { l -> l.setLogs.map { it.id } } }
            ).toSet()

        database.withTransaction {
            upsertEquipment(merge.equipmentToUpsert)
            upsertExercises(merge.exercisesToUpsert, deleteChildrenFirst = true)
            upsertRoutines(merge.routinesToUpsert, deleteChildrenFirst = true)
            upsertWorkouts(merge.workoutsToUpsert, deleteChildrenFirst = true)
            if (merge.dailyCheckInIdsToDelete.isNotEmpty()) {
                val remaining = backupDao.getAllDailyCheckIns()
                    .filter { it.id !in merge.dailyCheckInIdsToDelete.toSet() }
                backupDao.deleteAllDailyCheckIns()
                backupDao.upsertDailyCheckIns(remaining)
            }
            if (merge.dailyCheckInsToUpsert.isNotEmpty()) {
                backupDao.upsertDailyCheckIns(merge.dailyCheckInsToUpsert.map { it.toEntity() })
            }
            upsertPersonalRecords(
                records = merge.personalRecordsToUpsert,
                knownExerciseIds = knownExerciseIds,
                knownWorkoutIds = knownWorkoutIds,
                knownSetIds = knownSetIds,
            )
            if (merge.bodyMetricsToUpsert.isNotEmpty()) {
                backupDao.upsertBodyMetrics(merge.bodyMetricsToUpsert.map { it.toEntity() })
            }
        }

        return BackupImportReport(
            mode = BackupImportMode.MERGE_BY_UUID,
            equipmentImported = merge.equipmentToUpsert.size,
            exercisesImported = merge.exercisesToUpsert.size,
            routinesImported = merge.routinesToUpsert.size,
            workoutSessionsImported = merge.workoutsToUpsert.size,
            dailyCheckInsImported = merge.dailyCheckInsToUpsert.size,
            personalRecordsImported = merge.personalRecordsToUpsert.size,
            bodyMetricsImported = merge.bodyMetricsToUpsert.size,
        )
    }

    private suspend fun upsertEquipment(items: List<EquipmentDto>) {
        if (items.isEmpty()) return
        val now = Instant.now()
        backupDao.upsertEquipment(
            items.map { dto ->
                EquipmentEntity(
                    id = dto.id,
                    name = dto.name,
                    category = dto.category,
                    isAvailable = dto.isAvailable,
                    notes = dto.notes,
                    updatedAt = dto.updatedAtEpochMillis?.let(Instant::ofEpochMilli) ?: now,
                )
            },
        )
    }

    private suspend fun upsertExercises(items: List<ExerciseDto>, deleteChildrenFirst: Boolean) {
        if (items.isEmpty()) return
        val now = Instant.now()
        val entities = items.map { dto ->
            ExerciseEntity(
                id = dto.id,
                name = dto.name,
                alternativeNames = dto.alternativeNames,
                primaryMuscle = dto.primaryMuscle,
                movementPattern = dto.movementPattern,
                trackingType = dto.trackingType,
                weightEntryMode = dto.weightEntryMode,
                paceUnit = dto.paceUnit,
                difficulty = dto.difficulty,
                instructions = dto.instructions,
                commonMistakes = dto.commonMistakes,
                variantsNotes = dto.variantsNotes,
                progressionNotes = dto.progressionNotes,
                tags = dto.tags,
                mediaPath = dto.mediaPath,
                mediaType = dto.mediaType,
                mediaLicense = dto.mediaLicense,
                isBuiltIn = dto.isBuiltIn,
                isFavorite = dto.isFavorite,
                pinnedNote = dto.pinnedNote.trim(),
                isArchived = dto.isArchived,
                updatedAt = dto.updatedAtEpochMillis?.let(Instant::ofEpochMilli) ?: now,
            )
        }
        backupDao.upsertExercises(entities)

        val secondaryRefs = mutableListOf<ExerciseSecondaryMuscleCrossRef>()
        val equipmentRefs = mutableListOf<ExerciseEquipmentCrossRef>()
        for (dto in items) {
            if (deleteChildrenFirst) {
                backupDao.deleteSecondaryMusclesForExercise(dto.id)
                backupDao.deleteEquipmentForExercise(dto.id)
            }
            dto.secondaryMuscles.forEach { sm ->
                secondaryRefs += ExerciseSecondaryMuscleCrossRef(
                    exerciseId = dto.id,
                    muscleGroup = sm.muscleGroup,
                    weightFactor = sm.weightFactor,
                )
            }
            dto.equipmentRequirements.forEach { eq ->
                equipmentRefs += ExerciseEquipmentCrossRef(
                    exerciseId = dto.id,
                    equipmentId = eq.equipmentId,
                    isRequired = eq.isRequired,
                    alternativeGroup = eq.alternativeGroup,
                )
            }
        }
        if (secondaryRefs.isNotEmpty()) backupDao.upsertExerciseSecondaryMuscles(secondaryRefs)
        if (equipmentRefs.isNotEmpty()) backupDao.upsertExerciseEquipment(equipmentRefs)
    }

    private suspend fun upsertRoutines(items: List<RoutineBackupDto>, deleteChildrenFirst: Boolean) {
        if (items.isEmpty()) return
        backupDao.upsertRoutines(
            items.map { dto ->
                RoutineEntity(
                    id = dto.id,
                    name = dto.name,
                    goal = dto.goal,
                    weeklyFrequency = dto.weeklyFrequency,
                    estimatedDurationMinutes = dto.estimatedDurationMinutes,
                    notes = dto.notes,
                    isActive = dto.isActive,
                    isArchived = dto.isArchived,
                    updatedAt = Instant.ofEpochMilli(dto.updatedAtEpochMillis),
                )
            },
        )
        val eqRefs = mutableListOf<RoutineEquipmentCrossRef>()
        val dayEntities = mutableListOf<RoutineDayEntity>()
        val exerciseEntities = mutableListOf<RoutineExerciseEntity>()

        for (dto in items) {
            if (deleteChildrenFirst) {
                backupDao.deleteEquipmentForRoutine(dto.id)
                backupDao.deleteDaysForRoutine(dto.id)
            }
            dto.equipmentIds.forEach { eqId ->
                eqRefs += RoutineEquipmentCrossRef(routineId = dto.id, equipmentId = eqId)
            }
            dto.days.forEach { day ->
                dayEntities += RoutineDayEntity(
                    id = day.id,
                    routineId = dto.id,
                    name = day.name,
                    dayOfWeek = day.dayOfWeek,
                    orderIndex = day.orderIndex,
                    notes = day.notes,
                )
                day.exercises.forEach { re ->
                    exerciseEntities += RoutineExerciseEntity(
                        id = re.id,
                        routineDayId = day.id,
                        exerciseId = re.exerciseId,
                        orderIndex = re.orderIndex,
                        supersetGroupId = re.supersetGroupId,
                        targetSets = re.targetSets,
                        targetRepsMin = re.targetRepsMin,
                        targetRepsMax = re.targetRepsMax,
                        targetWeightKg = re.targetWeightKg,
                        targetDurationSeconds = re.targetDurationSeconds,
                        targetDistanceMeters = re.targetDistanceMeters,
                        targetRir = re.targetRir,
                        restSeconds = re.restSeconds,
                        notes = re.notes,
                    )
                }
            }
        }
        if (eqRefs.isNotEmpty()) backupDao.upsertRoutineEquipment(eqRefs)
        if (dayEntities.isNotEmpty()) backupDao.upsertRoutineDays(dayEntities)
        if (exerciseEntities.isNotEmpty()) backupDao.upsertRoutineExercises(exerciseEntities)
    }

    private suspend fun upsertWorkouts(
        items: List<WorkoutSessionBackupDto>,
        deleteChildrenFirst: Boolean,
    ) {
        if (items.isEmpty()) return
        backupDao.upsertWorkoutSessions(
            items.map { dto ->
                WorkoutSessionEntity(
                    id = dto.id,
                    routineId = dto.routineId,
                    routineDayId = dto.routineDayId,
                    name = dto.name,
                    date = LocalDate.parse(dto.date),
                    startedAt = Instant.ofEpochMilli(dto.startedAtEpochMillis),
                    endedAt = dto.endedAtEpochMillis?.let(Instant::ofEpochMilli),
                    sessionType = dto.sessionType,
                    status = dto.status,
                    sessionRpe = dto.sessionRpe,
                    preFatigueLevel = dto.preFatigueLevel,
                    isDeload = dto.isDeload,
                    notes = dto.notes,
                    externalSource = dto.externalSource,
                    externalId = dto.externalId,
                    avgHeartRate = dto.avgHeartRate,
                    maxHeartRate = dto.maxHeartRate,
                    elevationGainMeters = dto.elevationGainMeters,
                    updatedAt = Instant.ofEpochMilli(dto.updatedAtEpochMillis),
                )
            },
        )
        val logEntities = mutableListOf<ExerciseLogEntity>()
        val setEntities = mutableListOf<SetLogEntity>()

        for (dto in items) {
            if (deleteChildrenFirst) {
                backupDao.deleteLogsForSession(dto.id)
            }
            dto.exerciseLogs.forEach { log ->
                logEntities += ExerciseLogEntity(
                    id = log.id,
                    workoutSessionId = dto.id,
                    exerciseId = log.exerciseId,
                    orderIndex = log.orderIndex,
                    supersetGroupId = log.supersetGroupId,
                    isSkipped = log.isSkipped,
                    weightEntryModeOverride = log.weightEntryModeOverride,
                    pulleyRatio = log.pulleyRatio,
                    gripVariant = log.gripVariant,
                    notes = log.notes,
                )
                log.setLogs.forEach { set ->
                    setEntities += SetLogEntity(
                        id = set.id,
                        exerciseLogId = log.id,
                        setNumber = set.setNumber,
                        setType = set.setType,
                        reps = set.reps,
                        repsRight = set.repsRight,
                        weightKg = set.weightKg,
                        bodyWeightSnapshotKg = set.bodyWeightSnapshotKg,
                        durationSeconds = set.durationSeconds,
                        distanceMeters = set.distanceMeters,
                        inclinePercent = set.inclinePercent,
                        avgSpeedKmh = set.avgSpeedKmh,
                        machineCalories = set.machineCalories,
                        avgHeartRate = set.avgHeartRate,
                        rir = set.rir,
                        rirRight = set.rirRight,
                        restSeconds = set.restSeconds,
                        isCompleted = set.isCompleted,
                        isFailed = set.isFailed,
                        notes = set.notes,
                        completedAt = set.completedAtEpochMillis?.let(Instant::ofEpochMilli),
                    )
                }
            }
        }
        if (logEntities.isNotEmpty()) backupDao.upsertExerciseLogs(logEntities)
        if (setEntities.isNotEmpty()) backupDao.upsertSetLogs(setEntities)
    }

    private suspend fun upsertPersonalRecords(
        records: List<PersonalRecordBackupDto>,
        knownExerciseIds: Set<String>,
        knownWorkoutIds: Set<String>,
        knownSetIds: Set<String>,
    ) {
        if (records.isEmpty()) return
        val entities = records.mapNotNull { dto ->
            if (dto.exerciseId !in knownExerciseIds) return@mapNotNull null
            PersonalRecordEntity(
                id = dto.id,
                exerciseId = dto.exerciseId,
                recordType = dto.recordType,
                value = dto.value,
                date = LocalDate.parse(dto.date),
                setLogId = dto.setLogId?.takeIf { it in knownSetIds },
                workoutSessionId = dto.workoutSessionId?.takeIf { it in knownWorkoutIds },
            )
        }
        if (entities.isNotEmpty()) {
            backupDao.upsertPersonalRecords(entities)
        }
    }

    private suspend fun buildCurrentPayload(): FullBackupPayload {
        val equipment = backupDao.getAllEquipment().map { entity ->
            EquipmentDto(
                id = entity.id,
                name = entity.name,
                category = entity.category,
                isAvailable = entity.isAvailable,
                notes = entity.notes,
                updatedAtEpochMillis = entity.updatedAt.toEpochMilli(),
            )
        }
        val exercises = backupDao.getAllExercisesWithDetails().map { details ->
            val entity = details.exercise
            ExerciseDto(
                id = entity.id,
                name = entity.name,
                alternativeNames = entity.alternativeNames,
                primaryMuscle = entity.primaryMuscle,
                secondaryMuscles = details.secondaryMuscles.map {
                    SecondaryMuscleDto(muscleGroup = it.muscleGroup, weightFactor = it.weightFactor)
                },
                movementPattern = entity.movementPattern,
                trackingType = entity.trackingType,
                weightEntryMode = entity.weightEntryMode,
                paceUnit = entity.paceUnit,
                difficulty = entity.difficulty,
                equipmentRequirements = details.equipmentRequirements.map {
                    ExerciseEquipmentDto(
                        equipmentId = it.equipmentId,
                        isRequired = it.isRequired,
                        alternativeGroup = it.alternativeGroup,
                    )
                },
                instructions = entity.instructions,
                commonMistakes = entity.commonMistakes,
                variantsNotes = entity.variantsNotes,
                progressionNotes = entity.progressionNotes,
                tags = entity.tags,
                mediaPath = entity.mediaPath,
                mediaType = entity.mediaType,
                mediaLicense = entity.mediaLicense,
                isBuiltIn = entity.isBuiltIn,
                isFavorite = entity.isFavorite,
                pinnedNote = entity.pinnedNote,
                isArchived = entity.isArchived,
                updatedAtEpochMillis = entity.updatedAt.toEpochMilli(),
            )
        }
        val routines = backupDao.getAllRoutinesWithDetails().map { details ->
            val entity = details.routine
            RoutineBackupDto(
                id = entity.id,
                name = entity.name,
                goal = entity.goal,
                weeklyFrequency = entity.weeklyFrequency,
                estimatedDurationMinutes = entity.estimatedDurationMinutes,
                notes = entity.notes,
                isActive = entity.isActive,
                isArchived = entity.isArchived,
                updatedAtEpochMillis = entity.updatedAt.toEpochMilli(),
                equipmentIds = details.equipmentRefs.map { it.equipmentId },
                days = details.days.sortedBy { it.day.orderIndex }.map { dayWithEx ->
                    RoutineDayBackupDto(
                        id = dayWithEx.day.id,
                        name = dayWithEx.day.name,
                        dayOfWeek = dayWithEx.day.dayOfWeek,
                        orderIndex = dayWithEx.day.orderIndex,
                        notes = dayWithEx.day.notes,
                        exercises = dayWithEx.exercises.sortedBy { it.orderIndex }.map { re ->
                            RoutineExerciseBackupDto(
                                id = re.id,
                                exerciseId = re.exerciseId,
                                orderIndex = re.orderIndex,
                                supersetGroupId = re.supersetGroupId,
                                targetSets = re.targetSets,
                                targetRepsMin = re.targetRepsMin,
                                targetRepsMax = re.targetRepsMax,
                                targetWeightKg = re.targetWeightKg,
                                targetDurationSeconds = re.targetDurationSeconds,
                                targetDistanceMeters = re.targetDistanceMeters,
                                targetRir = re.targetRir,
                                restSeconds = re.restSeconds,
                                notes = re.notes,
                            )
                        },
                    )
                },
            )
        }
        val workouts = backupDao.getAllWorkoutsWithLogs().map { details ->
            val s = details.session
            WorkoutSessionBackupDto(
                id = s.id,
                routineId = s.routineId,
                routineDayId = s.routineDayId,
                name = s.name,
                date = s.date.toString(),
                startedAtEpochMillis = s.startedAt.toEpochMilli(),
                endedAtEpochMillis = s.endedAt?.toEpochMilli(),
                sessionType = s.sessionType,
                status = s.status,
                sessionRpe = s.sessionRpe,
                preFatigueLevel = s.preFatigueLevel,
                isDeload = s.isDeload,
                notes = s.notes,
                externalSource = s.externalSource,
                externalId = s.externalId,
                avgHeartRate = s.avgHeartRate,
                maxHeartRate = s.maxHeartRate,
                elevationGainMeters = s.elevationGainMeters,
                updatedAtEpochMillis = s.updatedAt.toEpochMilli(),
                exerciseLogs = details.exerciseLogs.sortedBy { it.exerciseLog.orderIndex }.map { logWithSets ->
                    val log = logWithSets.exerciseLog
                    ExerciseLogBackupDto(
                        id = log.id,
                        exerciseId = log.exerciseId,
                        orderIndex = log.orderIndex,
                        supersetGroupId = log.supersetGroupId,
                        isSkipped = log.isSkipped,
                        weightEntryModeOverride = log.weightEntryModeOverride,
                        pulleyRatio = log.pulleyRatio,
                        gripVariant = log.gripVariant,
                        notes = log.notes,
                        setLogs = logWithSets.sets.sortedBy { it.setNumber }.map { set ->
                            SetLogBackupDto(
                                id = set.id,
                                setNumber = set.setNumber,
                                setType = set.setType,
                                reps = set.reps,
                                repsRight = set.repsRight,
                                weightKg = set.weightKg,
                                bodyWeightSnapshotKg = set.bodyWeightSnapshotKg,
                                durationSeconds = set.durationSeconds,
                                distanceMeters = set.distanceMeters,
                                inclinePercent = set.inclinePercent,
                                avgSpeedKmh = set.avgSpeedKmh,
                                machineCalories = set.machineCalories,
                                avgHeartRate = set.avgHeartRate,
                                rir = set.rir,
                                rirRight = set.rirRight,
                                restSeconds = set.restSeconds,
                                isCompleted = set.isCompleted,
                                isFailed = set.isFailed,
                                notes = set.notes,
                                completedAtEpochMillis = set.completedAt?.toEpochMilli(),
                            )
                        },
                    )
                },
            )
        }
        val checkIns = backupDao.getAllDailyCheckIns().map { ci ->
            DailyCheckInBackupDto(
                id = ci.id,
                date = ci.date.toString(),
                sleepHours = ci.sleepHours,
                sleepQuality = ci.sleepQuality,
                energyLevel = ci.energyLevel,
                stressLevel = ci.stressLevel,
                sorenessLevel = ci.sorenessLevel,
                painNotes = ci.painNotes,
                waterMl = ci.waterMl,
                restingHeartRate = ci.restingHeartRate,
                notes = ci.notes,
                updatedAtEpochMillis = ci.updatedAt.toEpochMilli(),
            )
        }
        val prs = backupDao.getAllPersonalRecords().map { pr ->
            PersonalRecordBackupDto(
                id = pr.id,
                exerciseId = pr.exerciseId,
                recordType = pr.recordType,
                value = pr.value,
                date = pr.date.toString(),
                setLogId = pr.setLogId,
                workoutSessionId = pr.workoutSessionId,
            )
        }
        val metrics = backupDao.getAllBodyMetrics().map { bm ->
            BodyMetricBackupDto(
                id = bm.id,
                date = bm.date.toString(),
                weightKg = bm.weightKg,
                waistCm = bm.waistCm,
                armCm = bm.armCm,
                chestCm = bm.chestCm,
                thighCm = bm.thighCm,
                calfCm = bm.calfCm,
                notes = bm.notes,
                updatedAtEpochMillis = bm.updatedAt.toEpochMilli(),
            )
        }
        return FullBackupPayload(
            exportSchemaVersion = FullBackupPayload.CURRENT_EXPORT_SCHEMA_VERSION,
            exportedAt = Instant.now().toString(),
            appVersion = BuildConfig.VERSION_NAME,
            databaseVersion = 5,
            equipment = equipment,
            exercises = exercises,
            routines = routines,
            workoutSessions = workouts,
            dailyCheckIns = checkIns,
            personalRecords = prs,
            bodyMetrics = metrics,
        )
    }

    private fun DailyCheckInBackupDto.toEntity() = DailyCheckInEntity(
        id = id,
        date = LocalDate.parse(date),
        sleepHours = sleepHours,
        sleepQuality = sleepQuality,
        energyLevel = energyLevel,
        stressLevel = stressLevel,
        sorenessLevel = sorenessLevel,
        painNotes = painNotes,
        waterMl = waterMl,
        restingHeartRate = restingHeartRate,
        notes = notes,
        updatedAt = Instant.ofEpochMilli(updatedAtEpochMillis),
    )

    private fun BodyMetricBackupDto.toEntity() = BodyMetricEntity(
        id = id,
        date = LocalDate.parse(date),
        weightKg = weightKg,
        waistCm = waistCm,
        armCm = armCm,
        chestCm = chestCm,
        thighCm = thighCm,
        calfCm = calfCm,
        notes = notes,
        updatedAt = Instant.ofEpochMilli(updatedAtEpochMillis),
    )
}
