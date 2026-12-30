package com.cadence.app.data.serialization

import com.cadence.app.core.model.PulleyRatio
import com.cadence.app.core.model.RecordType
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightEntryMode
import kotlinx.serialization.Serializable

@Serializable
data class FullBackupPayload(
    val exportSchemaVersion: Int = CURRENT_EXPORT_SCHEMA_VERSION,
    val exportedAt: String,
    val appVersion: String = "",
    val databaseVersion: Int = 5,
    val equipment: List<EquipmentDto> = emptyList(),
    val exercises: List<ExerciseDto> = emptyList(),
    val routines: List<RoutineBackupDto> = emptyList(),
    val workoutSessions: List<WorkoutSessionBackupDto> = emptyList(),
    val dailyCheckIns: List<DailyCheckInBackupDto> = emptyList(),
    val personalRecords: List<PersonalRecordBackupDto> = emptyList(),
    val bodyMetrics: List<BodyMetricBackupDto> = emptyList(),
) {
    companion object {
        const val CURRENT_EXPORT_SCHEMA_VERSION: Int = 1
    }
}

@Serializable
data class RoutineBackupDto(
    val id: String,
    val name: String,
    val goal: RoutineGoal,
    val weeklyFrequency: Int,
    val estimatedDurationMinutes: Int,
    val notes: String = "",
    val isActive: Boolean = false,
    val isArchived: Boolean = false,
    val updatedAtEpochMillis: Long,
    val equipmentIds: List<String> = emptyList(),
    val days: List<RoutineDayBackupDto> = emptyList(),
)

@Serializable
data class RoutineDayBackupDto(
    val id: String,
    val name: String,
    val dayOfWeek: Int? = null,
    val orderIndex: Int,
    val notes: String = "",
    val exercises: List<RoutineExerciseBackupDto> = emptyList(),
)

@Serializable
data class RoutineExerciseBackupDto(
    val id: String,
    val exerciseId: String,
    val orderIndex: Int,
    val supersetGroupId: String? = null,
    val targetSets: Int,
    val targetRepsMin: Int? = null,
    val targetRepsMax: Int? = null,
    val targetWeightKg: Double? = null,
    val targetDurationSeconds: Int? = null,
    val targetDistanceMeters: Double? = null,
    val targetRir: Int? = null,
    val restSeconds: Int,
    val notes: String = "",
)

@Serializable
data class WorkoutSessionBackupDto(
    val id: String,
    val routineId: String? = null,
    val routineDayId: String? = null,
    val name: String,
    val date: String,
    val startedAtEpochMillis: Long,
    val endedAtEpochMillis: Long? = null,
    val sessionType: SessionType,
    val status: SessionStatus,
    val sessionRpe: Double? = null,
    val preFatigueLevel: Int? = null,
    val isDeload: Boolean = false,
    val notes: String = "",
    val externalSource: String? = null,
    val externalId: String? = null,
    val avgHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
    val elevationGainMeters: Double? = null,
    val updatedAtEpochMillis: Long,
    val exerciseLogs: List<ExerciseLogBackupDto> = emptyList(),
)

@Serializable
data class ExerciseLogBackupDto(
    val id: String,
    val exerciseId: String,
    val orderIndex: Int,
    val supersetGroupId: String? = null,
    val isSkipped: Boolean = false,
    val weightEntryModeOverride: WeightEntryMode? = null,
    val pulleyRatio: PulleyRatio? = null,
    val gripVariant: String = "",
    val notes: String = "",
    val setLogs: List<SetLogBackupDto> = emptyList(),
)

@Serializable
data class SetLogBackupDto(
    val id: String,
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
    val completedAtEpochMillis: Long? = null,
)

@Serializable
data class DailyCheckInBackupDto(
    val id: String,
    val date: String,
    val sleepHours: Double? = null,
    val sleepQuality: Int? = null,
    val energyLevel: Int? = null,
    val stressLevel: Int? = null,
    val sorenessLevel: Int? = null,
    val painNotes: String? = null,
    val waterMl: Int = 0,
    val restingHeartRate: Int? = null,
    val notes: String = "",
    val updatedAtEpochMillis: Long,
)

@Serializable
data class PersonalRecordBackupDto(
    val id: String,
    val exerciseId: String,
    val recordType: RecordType,
    val value: Double,
    val date: String,
    val setLogId: String? = null,
    val workoutSessionId: String? = null,
)

@Serializable
data class BodyMetricBackupDto(
    val id: String,
    val date: String,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val armCm: Double? = null,
    val chestCm: Double? = null,
    val thighCm: Double? = null,
    val calfCm: Double? = null,
    val notes: String = "",
    val updatedAtEpochMillis: Long,
)

data class BackupPreviewSummary(
    val exportSchemaVersion: Int,
    val exportedAt: String,
    val appVersion: String,
    val equipmentCount: Int,
    val exerciseCount: Int,
    val routineCount: Int,
    val workoutSessionCount: Int,
    val setCount: Int,
    val dailyCheckInCount: Int,
    val personalRecordCount: Int,
    val bodyMetricCount: Int,
)

enum class BackupImportMode {
    MERGE_BY_UUID,
    REPLACE_ALL,
}

data class BackupImportReport(
    val mode: BackupImportMode,
    val equipmentImported: Int,
    val exercisesImported: Int,
    val routinesImported: Int,
    val workoutSessionsImported: Int,
    val dailyCheckInsImported: Int,
    val personalRecordsImported: Int,
    val bodyMetricsImported: Int,
)
