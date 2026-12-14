package com.cadence.app.data.serialization

import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.EquipmentCategory
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupMergeEngineTest {

    @Test
    fun `merge keeps newer updatedAt and adds new uuids while resolving check-in date conflicts`() {
        val existing = FullBackupPayload(
            exportedAt = "2026-12-14T09:00:00Z",
            equipment = listOf(
                EquipmentDto(
                    id = "eq-1",
                    name = "Barre v1",
                    category = EquipmentCategory.BARBELL,
                    updatedAtEpochMillis = 1000L,
                ),
                EquipmentDto(
                    id = "eq-2",
                    name = "Haltères v2",
                    category = EquipmentCategory.DUMBBELL,
                    updatedAtEpochMillis = 5000L,
                ),
            ),
            exercises = listOf(
                ExerciseDto(
                    id = "ex-1",
                    name = "Squat",
                    primaryMuscle = MuscleGroup.QUADS,
                    movementPattern = MovementPattern.SQUAT,
                    trackingType = ExerciseTrackingType.WEIGHT_REPS,
                    difficulty = DifficultyLevel.INTERMEDIATE,
                    updatedAtEpochMillis = 1000L,
                ),
            ),
            dailyCheckIns = listOf(
                DailyCheckInBackupDto(
                    id = "ci-old",
                    date = "2026-12-14",
                    waterMl = 1500,
                    updatedAtEpochMillis = 1000L,
                ),
            ),
            bodyMetrics = listOf(
                BodyMetricBackupDto(
                    id = "bm-1",
                    date = "2026-12-14",
                    weightKg = 75.0,
                    updatedAtEpochMillis = 2000L,
                ),
            ),
        )

        val incoming = FullBackupPayload(
            exportedAt = "2026-12-14T10:00:00Z",
            equipment = listOf(
                // Newer -> should be upserted
                EquipmentDto(
                    id = "eq-1",
                    name = "Barre v2",
                    category = EquipmentCategory.BARBELL,
                    updatedAtEpochMillis = 3000L,
                ),
                // Older -> should be ignored
                EquipmentDto(
                    id = "eq-2",
                    name = "Haltères v1",
                    category = EquipmentCategory.DUMBBELL,
                    updatedAtEpochMillis = 2000L,
                ),
                // Brand new -> should be upserted
                EquipmentDto(
                    id = "eq-3",
                    name = "Kettlebell",
                    category = EquipmentCategory.KETTLEBELL,
                    updatedAtEpochMillis = 1000L,
                ),
            ),
            dailyCheckIns = listOf(
                // Different UUID on same date, newer timestamp -> replace old id
                DailyCheckInBackupDto(
                    id = "ci-new",
                    date = "2026-12-14",
                    waterMl = 2500,
                    updatedAtEpochMillis = 4000L,
                ),
            ),
            bodyMetrics = listOf(
                // Same timestamp -> no overwrite needed
                BodyMetricBackupDto(
                    id = "bm-1",
                    date = "2026-12-14",
                    weightKg = 75.0,
                    updatedAtEpochMillis = 2000L,
                ),
                // Brand new
                BodyMetricBackupDto(
                    id = "bm-2",
                    date = "2026-12-13",
                    weightKg = 75.4,
                    updatedAtEpochMillis = 1500L,
                ),
            ),
        )

        val merge = BackupMergeEngine.computeMerge(existing, incoming)

        assertEquals(listOf("eq-1", "eq-3"), merge.equipmentToUpsert.map { it.id })
        assertEquals(listOf("ci-old"), merge.dailyCheckInIdsToDelete)
        assertEquals(listOf("ci-new"), merge.dailyCheckInsToUpsert.map { it.id })
        assertEquals(listOf("bm-2"), merge.bodyMetricsToUpsert.map { it.id })
    }
}
