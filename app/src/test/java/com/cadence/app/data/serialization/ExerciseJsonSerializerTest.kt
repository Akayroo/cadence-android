package com.cadence.app.data.serialization

import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.EquipmentCategory
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.PaceUnit
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseEquipmentRequirement
import com.cadence.app.domain.model.SecondaryMuscle
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseJsonSerializerTest {

    private val serializer = ExerciseJsonSerializer()

    @Test
    fun `encode and decode round-trip preserves exercise and equipment details`() {
        val now = Instant.ofEpochMilli(1_765_000_000_000L)
        val equipment = listOf(
            Equipment(
                id = "eq-1",
                name = "Haltères",
                category = EquipmentCategory.DUMBBELL,
                isAvailable = true,
                updatedAt = now,
            ),
        )
        val exercises = listOf(
            Exercise(
                id = "ex-1",
                name = "Développé couché haltères",
                alternativeNames = listOf("DB bench"),
                primaryMuscle = MuscleGroup.CHEST,
                secondaryMuscles = listOf(SecondaryMuscle(MuscleGroup.TRICEPS, 0.5)),
                movementPattern = MovementPattern.HORIZONTAL_PUSH,
                trackingType = ExerciseTrackingType.WEIGHT_REPS,
                weightEntryMode = WeightEntryMode.PER_DUMBBELL_BILATERAL,
                difficulty = DifficultyLevel.BEGINNER,
                equipmentRequirements = listOf(
                    ExerciseEquipmentRequirement("eq-1", isRequired = true, alternativeGroup = 1),
                ),
                tags = listOf("pectoraux"),
                updatedAt = now,
            ),
            Exercise(
                id = "ex-2",
                name = "Crawl continu",
                primaryMuscle = MuscleGroup.CARDIO,
                movementPattern = MovementPattern.CONDITIONING,
                trackingType = ExerciseTrackingType.DISTANCE_TIME,
                paceUnit = PaceUnit.MIN_PER_100M,
                updatedAt = now,
            ),
        )

        val encoded = serializer.encode(exercises, equipment)
        val decoded = serializer.decode(encoded).getOrThrow()

        assertEquals(equipment, decoded.equipment)
        assertEquals(exercises, decoded.exercises)
    }

    @Test
    fun `decode rejects malformed json without throwing`() {
        val result = serializer.decode("{not-valid-json")
        assertTrue(result.isFailure)
    }

    @Test
    fun `decode rejects duplicate exercise ids`() {
        val json = """
            {
              "schemaVersion": 1,
              "exercises": [
                {
                  "id": "dup-1",
                  "name": "Ex A",
                  "primaryMuscle": "CHEST",
                  "movementPattern": "HORIZONTAL_PUSH",
                  "trackingType": "WEIGHT_REPS"
                },
                {
                  "id": "dup-1",
                  "name": "Ex B",
                  "primaryMuscle": "CHEST",
                  "movementPattern": "HORIZONTAL_PUSH",
                  "trackingType": "WEIGHT_REPS"
                }
              ]
            }
        """.trimIndent()

        val result = serializer.decode(json)
        assertTrue(result.isFailure)
    }

    @Test
    fun `decode rejects unsupported schema version`() {
        val json = """{"schemaVersion": 99, "exercises": []}"""
        val result = serializer.decode(json)
        assertTrue(result.isFailure)
    }
}
