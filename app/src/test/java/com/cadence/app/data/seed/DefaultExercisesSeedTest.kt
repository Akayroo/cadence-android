package com.cadence.app.data.seed

import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.data.serialization.ExerciseJsonSerializer
import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultExercisesSeedTest {

    @Test
    fun `default_exercises json is valid, rich and internally consistent`() {
        val assetFile = listOf(
            File("src/main/assets/default_exercises.json"),
            File("app/src/main/assets/default_exercises.json"),
        ).firstOrNull { it.exists() }

        assertNotNull("default_exercises.json should exist in assets", assetFile)

        val decoded = ExerciseJsonSerializer()
            .decode(assetFile!!.readText())
            .getOrThrow()

        assertTrue("Expected at least 15 default equipment items", decoded.equipment.size >= 15)
        assertTrue("Expected at least 60 built-in exercises", decoded.exercises.size >= 60)

        val equipmentIds = decoded.equipment.map { it.id }.toSet()
        decoded.exercises.forEach { exercise ->
            assertTrue("Built-in flag must be true for ${exercise.name}", exercise.isBuiltIn)
            assertTrue("Instructions must not be blank for ${exercise.name}", exercise.instructions.isNotBlank())
            if (exercise.trackingType == ExerciseTrackingType.DISTANCE_TIME) {
                assertNotNull("PaceUnit must be set for DISTANCE_TIME exercise ${exercise.name}", exercise.paceUnit)
            }
            exercise.equipmentRequirements.forEach { req ->
                assertTrue(
                    "Unknown equipmentId ${req.equipmentId} on ${exercise.name}",
                    req.equipmentId in equipmentIds,
                )
            }
        }
    }
}
