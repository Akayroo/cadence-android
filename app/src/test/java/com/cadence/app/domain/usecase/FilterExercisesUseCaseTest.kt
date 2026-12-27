package com.cadence.app.domain.usecase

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
import com.cadence.app.domain.model.ExerciseFilter
import com.cadence.app.domain.model.SecondaryMuscle
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterExercisesUseCaseTest {

    private val useCase = FilterExercisesUseCase()
    private val now = Instant.parse("2026-12-11T10:00:00Z")

    private val barbell = Equipment("eq-barbell", "Barre", EquipmentCategory.BARBELL, true, updatedAt = now)
    private val dumbbell = Equipment("eq-db", "Haltères", EquipmentCategory.DUMBBELL, false, updatedAt = now)
    private val bench = Equipment("eq-bench", "Banc", EquipmentCategory.OTHER, true, updatedAt = now)
    private val pool = Equipment("eq-pool", "Piscine", EquipmentCategory.SWIM, true, updatedAt = now)

    private val benchPress = Exercise(
        id = "ex-1",
        name = "Développé couché barre",
        alternativeNames = listOf("Bench press"),
        primaryMuscle = MuscleGroup.CHEST,
        secondaryMuscles = listOf(SecondaryMuscle(MuscleGroup.TRICEPS, 0.5)),
        movementPattern = MovementPattern.HORIZONTAL_PUSH,
        trackingType = ExerciseTrackingType.WEIGHT_REPS,
        difficulty = DifficultyLevel.INTERMEDIATE,
        equipmentRequirements = listOf(
            ExerciseEquipmentRequirement("eq-barbell", isRequired = true),
            ExerciseEquipmentRequirement("eq-bench", isRequired = true),
        ),
        tags = listOf("force", "polyarticulaire"),
        updatedAt = now,
    )

    private val fly = Exercise(
        id = "ex-2",
        name = "Écartés",
        primaryMuscle = MuscleGroup.CHEST,
        movementPattern = MovementPattern.ISOLATION,
        trackingType = ExerciseTrackingType.WEIGHT_REPS,
        weightEntryMode = WeightEntryMode.PER_DUMBBELL_BILATERAL,
        difficulty = DifficultyLevel.BEGINNER,
        equipmentRequirements = listOf(
            ExerciseEquipmentRequirement("eq-barbell", isRequired = true, alternativeGroup = 1),
            ExerciseEquipmentRequirement("eq-db", isRequired = true, alternativeGroup = 1),
        ),
        updatedAt = now,
    )

    private val crawl = Exercise(
        id = "ex-3",
        name = "Natation — Crawl continu",
        primaryMuscle = MuscleGroup.CARDIO,
        secondaryMuscles = listOf(SecondaryMuscle(MuscleGroup.LATS, 0.5)),
        movementPattern = MovementPattern.CONDITIONING,
        trackingType = ExerciseTrackingType.DISTANCE_TIME,
        paceUnit = PaceUnit.MIN_PER_100M,
        difficulty = DifficultyLevel.BEGINNER,
        equipmentRequirements = listOf(
            ExerciseEquipmentRequirement("eq-pool", isRequired = true),
        ),
        tags = listOf("endurance"),
        updatedAt = now,
    )

    private val archivedExercise = Exercise(
        id = "ex-4",
        name = "Ancien exercice",
        primaryMuscle = MuscleGroup.QUADS,
        movementPattern = MovementPattern.SQUAT,
        trackingType = ExerciseTrackingType.WEIGHT_REPS,
        isArchived = true,
        updatedAt = now,
    )

    private val allExercises = listOf(benchPress, fly, crawl, archivedExercise)
    private val allEquipment = listOf(barbell, dumbbell, bench, pool)

    @Test
    fun `excludes archived exercises by default and includes when requested`() {
        val active = useCase(allExercises, allEquipment, ExerciseFilter())
        assertEquals(listOf("ex-1", "ex-2", "ex-3"), active.map { it.id })

        val withArchived = useCase(allExercises, allEquipment, ExerciseFilter(includeArchived = true))
        assertEquals(listOf("ex-1", "ex-2", "ex-3", "ex-4"), withArchived.map { it.id })
    }

    @Test
    fun `search is accent-insensitive across name, alternativeNames and tags`() {
        val byNameNoAccent = useCase(allExercises, allEquipment, ExerciseFilter(query = "developpe"))
        assertEquals(listOf("ex-1"), byNameNoAccent.map { it.id })

        val byAltName = useCase(allExercises, allEquipment, ExerciseFilter(query = "bench"))
        assertEquals(listOf("ex-1"), byAltName.map { it.id })

        val byTag = useCase(allExercises, allEquipment, ExerciseFilter(query = "endurance"))
        assertEquals(listOf("ex-3"), byTag.map { it.id })
    }

    @Test
    fun `muscle filter matches primary and secondary muscles`() {
        val tricepsExercises = useCase(allExercises, allEquipment, ExerciseFilter(muscleGroup = MuscleGroup.TRICEPS))
        assertEquals(listOf("ex-1"), tricepsExercises.map { it.id })

        val latsExercises = useCase(allExercises, allEquipment, ExerciseFilter(muscleGroup = MuscleGroup.LATS))
        assertEquals(listOf("ex-3"), latsExercises.map { it.id })
    }

    @Test
    fun `equipment filter handles alternativeGroup and missing standalone equipment`() {
        // Dumbbell is unavailable, but fly allows barbell (altGroup=1) -> fly remains compatible
        val compatible = useCase(allExercises, allEquipment, ExerciseFilter(onlyAvailableEquipment = true))
        assertEquals(listOf("ex-1", "ex-2", "ex-3"), compatible.map { it.id })

        // Now mark barbell unavailable too -> both benchPress and fly fail
        val noBarbellEquipment = allEquipment.map {
            if (it.id == "eq-barbell") it.copy(isAvailable = false) else it
        }
        val onlyPool = useCase(allExercises, noBarbellEquipment, ExerciseFilter(onlyAvailableEquipment = true))
        assertEquals(listOf("ex-3"), onlyPool.map { it.id })
    }

    @Test
    fun `filters by movement pattern, tracking type and difficulty`() {
        val result = useCase(
            allExercises,
            allEquipment,
            ExerciseFilter(
                movementPattern = MovementPattern.CONDITIONING,
                trackingType = ExerciseTrackingType.DISTANCE_TIME,
                difficulty = DifficultyLevel.BEGINNER,
            ),
        )
        assertEquals(listOf("ex-3"), result.map { it.id })
    }

    @Test
    fun `muscle filter sorts primary matches before secondary matches and favorites first`() {
        val secondaryMatch = Exercise(
            id = "sec",
            name = "Triceps poulie avec chest",
            primaryMuscle = MuscleGroup.TRICEPS,
            secondaryMuscles = listOf(SecondaryMuscle(MuscleGroup.CHEST, 0.5)),
            movementPattern = MovementPattern.ISOLATION,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            difficulty = DifficultyLevel.BEGINNER,
            isFavorite = true,
            updatedAt = now,
        )
        val primaryIntermediate = Exercise(
            id = "prim-int",
            name = "Développé barre",
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.HORIZONTAL_PUSH,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            difficulty = DifficultyLevel.INTERMEDIATE,
            updatedAt = now,
        )
        val primaryFavorite = Exercise(
            id = "prim-fav",
            name = "Développé haltères",
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.HORIZONTAL_PUSH,
            trackingType = ExerciseTrackingType.WEIGHT_REPS,
            difficulty = DifficultyLevel.ADVANCED,
            isFavorite = true,
            updatedAt = now,
        )
        val primaryBeginner = Exercise(
            id = "prim-beg",
            name = "Pompes",
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.HORIZONTAL_PUSH,
            trackingType = ExerciseTrackingType.BODYWEIGHT_REPS,
            difficulty = DifficultyLevel.BEGINNER,
            updatedAt = now,
        )

        val sorted = useCase(
            listOf(secondaryMatch, primaryIntermediate, primaryFavorite, primaryBeginner),
            allEquipment,
            ExerciseFilter(muscleGroup = MuscleGroup.CHEST),
        )
        assertEquals(listOf("prim-fav", "prim-beg", "prim-int", "sec"), sorted.map { it.id })
    }
}
