package com.cadence.app.domain.usecase

import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.EquipmentCategory
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseEquipmentRequirement
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSetupHelperTest {

    private val cableEq = Equipment("eq-cable", "Poulie", EquipmentCategory.CABLE, true, updatedAt = Instant.EPOCH)
    private val barbellEq = Equipment("eq-bar", "Barre", EquipmentCategory.BARBELL, true, updatedAt = Instant.EPOCH)
    private val dumbbellEq = Equipment("eq-db", "Haltères", EquipmentCategory.DUMBBELL, true, updatedAt = Instant.EPOCH)
    private val machineEq = Equipment("eq-mach", "Machine", EquipmentCategory.MACHINE, true, updatedAt = Instant.EPOCH)
    private val treadmillEq = Equipment("eq-tread", "Tapis", EquipmentCategory.CARDIO, true, updatedAt = Instant.EPOCH)

    private val equipmentById = listOf(cableEq, barbellEq, dumbbellEq, machineEq, treadmillEq)
        .associateBy { it.id }

    private fun buildExercise(
        name: String,
        muscle: MuscleGroup,
        pattern: MovementPattern,
        tracking: ExerciseTrackingType = ExerciseTrackingType.WEIGHT_REPS,
        equipmentIds: List<String> = emptyList(),
    ) = Exercise(
        id = "ex-$name",
        name = name,
        primaryMuscle = muscle,
        movementPattern = pattern,
        trackingType = tracking,
        difficulty = DifficultyLevel.INTERMEDIATE,
        equipmentRequirements = equipmentIds.map { ExerciseEquipmentRequirement(it, true) },
        updatedAt = Instant.EPOCH,
    )

    @Test
    fun `hides grip chip for legs and dumbbell presses`() {
        val abductors = buildExercise(
            name = "Abducteurs machine",
            muscle = MuscleGroup.GLUTES,
            pattern = MovementPattern.ISOLATION,
            equipmentIds = listOf(machineEq.id),
        )
        val squat = buildExercise(
            name = "Back squat",
            muscle = MuscleGroup.QUADS,
            pattern = MovementPattern.SQUAT,
            equipmentIds = listOf(barbellEq.id),
        )
        val dbPress = buildExercise(
            name = "Développé couché haltères",
            muscle = MuscleGroup.CHEST,
            pattern = MovementPattern.HORIZONTAL_PUSH,
            equipmentIds = listOf(dumbbellEq.id),
        )

        assertNull(ExerciseSetupHelper.gripOptionsFor(abductors, equipmentById))
        assertNull(ExerciseSetupHelper.gripOptionsFor(squat, equipmentById))
        assertNull(ExerciseSetupHelper.gripOptionsFor(dbPress, equipmentById))
    }

    @Test
    fun `shows attachment options for cable triceps and back pulls`() {
        val tricepsCable = buildExercise(
            name = "Extension triceps poulie haute",
            muscle = MuscleGroup.TRICEPS,
            pattern = MovementPattern.ISOLATION,
            equipmentIds = listOf(cableEq.id),
        )
        val tricepsConfig = ExerciseSetupHelper.gripOptionsFor(tricepsCable, equipmentById)
        assertNotNull(tricepsConfig)
        assertEquals("Accessoire…", tricepsConfig!!.chipPlaceholder)
        assertTrue("Corde" in tricepsConfig.options)
        assertTrue("Barre V" in tricepsConfig.options)

        val latPulldown = buildExercise(
            name = "Tirage vertical poulie haute",
            muscle = MuscleGroup.LATS,
            pattern = MovementPattern.VERTICAL_PULL,
            equipmentIds = listOf(cableEq.id),
        )
        val backConfig = ExerciseSetupHelper.gripOptionsFor(latPulldown, equipmentById)
        assertNotNull(backConfig)
        assertTrue("Barre large" in backConfig!!.options)
        assertTrue("Triangle (neutre)" in backConfig.options)
    }

    @Test
    fun `shows grip options for pull-ups and barbell curls`() {
        val pullUp = buildExercise(
            name = "Tractions",
            muscle = MuscleGroup.LATS,
            pattern = MovementPattern.VERTICAL_PULL,
            tracking = ExerciseTrackingType.BODYWEIGHT_REPS,
        )
        val ezCurl = buildExercise(
            name = "Curl barre EZ",
            muscle = MuscleGroup.BICEPS,
            pattern = MovementPattern.ISOLATION,
            equipmentIds = listOf(barbellEq.id),
        )

        assertNotNull(ExerciseSetupHelper.gripOptionsFor(pullUp, equipmentById))
        assertNotNull(ExerciseSetupHelper.gripOptionsFor(ezCurl, equipmentById))
    }

    @Test
    fun `identifies cardio block exercises without converting plank`() {
        val inclineWalk = buildExercise(
            name = "Marche inclinée (Tapis)",
            muscle = MuscleGroup.CARDIO,
            pattern = MovementPattern.CONDITIONING,
            tracking = ExerciseTrackingType.DISTANCE_TIME,
            equipmentIds = listOf(treadmillEq.id),
        )
        val plank = buildExercise(
            name = "Planche gainage",
            muscle = MuscleGroup.ABS,
            pattern = MovementPattern.CORE,
            tracking = ExerciseTrackingType.TIME,
        )

        assertTrue(ExerciseSetupHelper.isCardioBlockExercise(inclineWalk))
        assertFalse(ExerciseSetupHelper.isCardioBlockExercise(plank))
    }
}
