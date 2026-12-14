package com.cadence.app.data.serialization

import java.time.LocalDate

/**
 * Pure merge engine for `MERGE_BY_UUID` backups, comparing `updatedAtEpochMillis`
 * and preserving foreign-key and unique-index invariants.
 */
object BackupMergeEngine {

    data class MergeResult(
        val equipmentToUpsert: List<EquipmentDto>,
        val exercisesToUpsert: List<ExerciseDto>,
        val routinesToUpsert: List<RoutineBackupDto>,
        val workoutsToUpsert: List<WorkoutSessionBackupDto>,
        val dailyCheckInsToUpsert: List<DailyCheckInBackupDto>,
        val dailyCheckInIdsToDelete: List<String>,
        val personalRecordsToUpsert: List<PersonalRecordBackupDto>,
        val bodyMetricsToUpsert: List<BodyMetricBackupDto>,
    )

    fun computeMerge(
        existing: FullBackupPayload,
        incoming: FullBackupPayload,
    ): MergeResult {
        val existingEquipment = existing.equipment.associateBy { it.id }
        val equipmentToUpsert = incoming.equipment.filter { item ->
            val current = existingEquipment[item.id]
            current == null || (item.updatedAtEpochMillis ?: 0L) > (current.updatedAtEpochMillis ?: 0L)
        }

        val existingExercises = existing.exercises.associateBy { it.id }
        val exercisesToUpsert = incoming.exercises.filter { item ->
            val current = existingExercises[item.id]
            current == null || (item.updatedAtEpochMillis ?: 0L) > (current.updatedAtEpochMillis ?: 0L)
        }
        val knownExerciseIds = (existing.exercises.map { it.id } + exercisesToUpsert.map { it.id }).toSet()

        val existingRoutines = existing.routines.associateBy { it.id }
        val routinesToUpsert = incoming.routines.filter { item ->
            val current = existingRoutines[item.id]
            val isNewer = current == null || item.updatedAtEpochMillis > current.updatedAtEpochMillis
            isNewer && item.days.all { day -> day.exercises.all { it.exerciseId in knownExerciseIds } }
        }

        val existingWorkouts = existing.workoutSessions.associateBy { it.id }
        val workoutsToUpsert = incoming.workoutSessions.filter { item ->
            val current = existingWorkouts[item.id]
            val isNewer = current == null || item.updatedAtEpochMillis > current.updatedAtEpochMillis
            isNewer && item.exerciseLogs.all { it.exerciseId in knownExerciseIds }
        }

        // DailyCheckIn has a UNIQUE(date) constraint in addition to primary key id.
        val existingCheckInsById = existing.dailyCheckIns.associateBy { it.id }
        val existingCheckInsByDate = existing.dailyCheckIns.associateBy { it.date }
        val checkInsToUpsert = mutableListOf<DailyCheckInBackupDto>()
        val checkInIdsToDelete = mutableListOf<String>()

        for (item in incoming.dailyCheckIns) {
            val sameId = existingCheckInsById[item.id]
            if (sameId != null) {
                if (item.updatedAtEpochMillis > sameId.updatedAtEpochMillis) {
                    checkInsToUpsert += item
                }
                continue
            }
            val sameDate = existingCheckInsByDate[item.date]
            if (sameDate == null) {
                checkInsToUpsert += item
            } else if (item.updatedAtEpochMillis > sameDate.updatedAtEpochMillis) {
                checkInIdsToDelete += sameDate.id
                checkInsToUpsert += item
            }
        }

        val existingPrs = existing.personalRecords.associateBy { it.id }
        val personalRecordsToUpsert = incoming.personalRecords.filter { item ->
            if (item.exerciseId !in knownExerciseIds) return@filter false
            val current = existingPrs[item.id]
            current == null || LocalDate.parse(item.date).isAfter(LocalDate.parse(current.date))
        }

        val existingMetrics = existing.bodyMetrics.associateBy { it.id }
        val bodyMetricsToUpsert = incoming.bodyMetrics.filter { item ->
            val current = existingMetrics[item.id]
            current == null || item.updatedAtEpochMillis > current.updatedAtEpochMillis
        }

        return MergeResult(
            equipmentToUpsert = equipmentToUpsert,
            exercisesToUpsert = exercisesToUpsert,
            routinesToUpsert = routinesToUpsert,
            workoutsToUpsert = workoutsToUpsert,
            dailyCheckInsToUpsert = checkInsToUpsert,
            dailyCheckInIdsToDelete = checkInIdsToDelete,
            personalRecordsToUpsert = personalRecordsToUpsert,
            bodyMetricsToUpsert = bodyMetricsToUpsert,
        )
    }
}
