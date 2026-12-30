package com.cadence.app.data.garmin

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.cadence.app.core.model.SessionType
import com.cadence.app.domain.model.BodyMetric
import com.cadence.app.domain.model.DailyCheckIn
import com.cadence.app.domain.model.GarminSyncSummary
import com.cadence.app.domain.model.ImportedActivity
import com.cadence.app.domain.repository.BodyMetricRepository
import com.cadence.app.domain.repository.DailyCheckInRepository
import com.cadence.app.domain.repository.WorkoutRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

enum class HealthConnectAvailability {
    AVAILABLE,
    NOT_INSTALLED,
    NOT_SUPPORTED,
}

@Singleton
class HealthConnectManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val workoutRepository: WorkoutRepository,
    private val dailyCheckInRepository: DailyCheckInRepository,
    private val bodyMetricRepository: BodyMetricRepository,
) {

    private val syncMutex = Mutex()
    @Volatile
    private var lastAutoSyncAtMillis: Long = 0L

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
    )

    fun checkAvailability(): HealthConnectAvailability = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.NOT_INSTALLED
        else -> HealthConnectAvailability.NOT_SUPPORTED
    }

    suspend fun hasAllPermissions(): Boolean {
        if (checkAvailability() != HealthConnectAvailability.AVAILABLE) return false
        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(requiredPermissions)
        }.getOrDefault(false)
    }

    suspend fun syncOnAppOpenIfAuthorized(
        days: Long = 7L,
        minIntervalMillis: Long = 30_000L,
    ): Result<GarminSyncSummary>? = withContext(Dispatchers.IO) {
        val nowMillis = System.currentTimeMillis()
        if (nowMillis - lastAutoSyncAtMillis < minIntervalMillis) return@withContext null
        if (!syncMutex.tryLock()) return@withContext null
        try {
            if (checkAvailability() != HealthConnectAvailability.AVAILABLE) return@withContext null
            if (!hasAllPermissions()) return@withContext null
            val result = syncLastDays(days)
            if (result.isSuccess) {
                lastAutoSyncAtMillis = System.currentTimeMillis()
            }
            result
        } finally {
            syncMutex.unlock()
        }
    }

    suspend fun syncLastDays(days: Long = 14L): Result<GarminSyncSummary> = runCatching {
        require(checkAvailability() == HealthConnectAvailability.AVAILABLE) {
            "Health Connect unavailable"
        }
        val client = HealthConnectClient.getOrCreate(context)
        val now = Instant.now()
        val start = now.minus(Duration.ofDays(days))
        val timeRange = TimeRangeFilter.between(start, now)
        val zone = ZoneId.systemDefault()

        var importedActivities = 0
        var skippedDuplicates = 0

        val exercises = client.readRecords(
            ReadRecordsRequest(ExerciseSessionRecord::class, timeRangeFilter = timeRange),
        ).records

        for (record in exercises) {
            val externalId = record.metadata.id
            if (workoutRepository.isActivityAlreadyImported(SOURCE_HEALTH_CONNECT, externalId)) {
                skippedDuplicates++
                continue
            }

            val subRange = TimeRangeFilter.between(record.startTime, record.endTime)
            val distances = runCatching {
                client.readRecords(ReadRecordsRequest(DistanceRecord::class, timeRangeFilter = subRange)).records
            }.getOrDefault(emptyList())
            val totalDistMeters = distances.sumOf { it.distance.inMeters }.takeIf { it > 0.0 }

            val hrRecords = runCatching {
                client.readRecords(ReadRecordsRequest(HeartRateRecord::class, timeRangeFilter = subRange)).records
            }.getOrDefault(emptyList())
            val hrSamples = hrRecords.flatMap { it.samples }.map { it.beatsPerMinute.toInt() }

            val durationSec = Duration.between(record.startTime, record.endTime).seconds.toInt().coerceAtLeast(1)
            val sessionType = mapExerciseType(record.exerciseType)

            val activity = ImportedActivity(
                externalSource = SOURCE_HEALTH_CONNECT,
                externalId = externalId,
                title = record.title?.takeIf { it.isNotBlank() } ?: defaultTitleFor(sessionType),
                sessionType = sessionType,
                date = record.startTime.atZone(zone).toLocalDate(),
                startedAt = record.startTime,
                endedAt = record.endTime,
                durationSeconds = durationSec,
                distanceMeters = totalDistMeters,
                avgHeartRate = if (hrSamples.isNotEmpty()) hrSamples.average().toInt() else null,
                maxHeartRate = hrSamples.maxOrNull(),
            )

            val candidate = workoutRepository.findMatchingSessionCandidate(activity)
            workoutRepository.importGarminActivity(activity, attachToSessionId = candidate?.id)
            importedActivities++
        }

        // Sync sleep & resting HR into DailyCheckIn
        val sleepByDate = mutableMapOf<LocalDate, Double>()
        val sleepRecords = runCatching {
            client.readRecords(ReadRecordsRequest(SleepSessionRecord::class, timeRangeFilter = timeRange)).records
        }.getOrDefault(emptyList())
        for (sleep in sleepRecords) {
            val wakeDate = sleep.endTime.atZone(zone).toLocalDate()
            val hours = Duration.between(sleep.startTime, sleep.endTime).toMinutes() / 60.0
            sleepByDate[wakeDate] = (sleepByDate[wakeDate] ?: 0.0) + hours
        }

        val rhrByDate = mutableMapOf<LocalDate, Int>()
        val rhrRecords = runCatching {
            client.readRecords(ReadRecordsRequest(RestingHeartRateRecord::class, timeRangeFilter = timeRange)).records
        }.getOrDefault(emptyList())
        for (rhr in rhrRecords) {
            val d = rhr.time.atZone(zone).toLocalDate()
            rhrByDate[d] = rhr.beatsPerMinute.toInt()
        }

        var updatedCheckIns = 0
        val allDates = sleepByDate.keys + rhrByDate.keys
        for (date in allDates) {
            val existing = dailyCheckInRepository.getByDate(date)
            val updated = (existing ?: DailyCheckIn(
                id = UUID.randomUUID().toString(),
                date = date,
                updatedAt = now,
            )).copy(
                sleepHours = sleepByDate[date] ?: existing?.sleepHours,
                restingHeartRate = rhrByDate[date] ?: existing?.restingHeartRate,
                updatedAt = now,
            )
            dailyCheckInRepository.upsert(updated)
            updatedCheckIns++
        }

        // Sync weight records
        var importedWeights = 0
        val existingMetricDates = bodyMetricRepository.observeAllDesc().first()
            .filter { it.weightKg != null }
            .map { it.date }
            .toHashSet()
        val weightRecords = runCatching {
            client.readRecords(ReadRecordsRequest(WeightRecord::class, timeRangeFilter = timeRange)).records
        }.getOrDefault(emptyList())

        for (weight in weightRecords) {
            val date = weight.time.atZone(zone).toLocalDate()
            if (date !in existingMetricDates) {
                bodyMetricRepository.upsert(
                    BodyMetric(
                        id = UUID.randomUUID().toString(),
                        date = date,
                        weightKg = weight.weight.inKilograms,
                        notes = "Health Connect",
                        updatedAt = now,
                    ),
                )
                existingMetricDates += date
                importedWeights++
            }
        }

        GarminSyncSummary(
            importedActivities = importedActivities,
            skippedDuplicates = skippedDuplicates,
            updatedCheckIns = updatedCheckIns,
            importedWeights = importedWeights,
        )
    }

    private fun mapExerciseType(exerciseType: Int): SessionType = when (exerciseType) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> SessionType.RUNNING

        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL -> SessionType.SWIMMING

        ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> SessionType.CYCLING

        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> SessionType.STRENGTH

        else -> SessionType.ENDURANCE
    }

    private fun defaultTitleFor(type: SessionType): String = when (type) {
        SessionType.RUNNING -> "Course (Health Connect)"
        SessionType.SWIMMING -> "Natation (Health Connect)"
        SessionType.CYCLING -> "Vélo (Health Connect)"
        SessionType.STRENGTH -> "Musculation (Health Connect)"
        else -> "Activité (Health Connect)"
    }

    companion object {
        const val SOURCE_HEALTH_CONNECT = "HEALTH_CONNECT"
    }
}
