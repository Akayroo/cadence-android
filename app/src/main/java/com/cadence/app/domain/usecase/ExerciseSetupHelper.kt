package com.cadence.app.domain.usecase

import com.cadence.app.core.model.EquipmentCategory
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise

data class GripPresetConfig(
    val chipPlaceholder: String,
    val options: List<String>,
)

object ExerciseSetupHelper {

    fun isCardioBlockExercise(exercise: Exercise?): Boolean {
        if (exercise == null) return false
        return exercise.primaryMuscle == MuscleGroup.CARDIO ||
            exercise.trackingType == ExerciseTrackingType.DISTANCE_TIME
    }

    fun isCableExercise(
        exercise: Exercise?,
        equipmentById: Map<String, Equipment>,
    ): Boolean {
        if (exercise == null) return false
        val hasCableEq = exercise.equipmentRequirements.any { req ->
            equipmentById[req.equipmentId]?.category == EquipmentCategory.CABLE
        }
        if (hasCableEq) return true
        val text = (listOf(exercise.name) + exercise.alternativeNames + exercise.tags)
            .joinToString(" ")
            .lowercase()
        return "poulie" in text || "câble" in text || "cable" in text
    }

    fun gripOptionsFor(
        exercise: Exercise?,
        equipmentById: Map<String, Equipment>,
    ): GripPresetConfig? {
        if (exercise == null || isCardioBlockExercise(exercise)) return null

        val lowerText = (listOf(exercise.name) + exercise.alternativeNames + exercise.tags)
            .joinToString(" ")
            .lowercase()
        val isCable = isCableExercise(exercise, equipmentById)

        if (isCable) {
            return when {
                exercise.primaryMuscle == MuscleGroup.TRICEPS ||
                    "triceps" in lowerText ||
                    "pushdown" in lowerText ||
                    "extension" in lowerText -> GripPresetConfig(
                    chipPlaceholder = "Accessoire…",
                    options = listOf(
                        "Corde",
                        "Barre droite",
                        "Barre V",
                        "Barre EZ",
                        "Poignée D (1 bras)",
                        "Sangle",
                    ),
                )

                exercise.primaryMuscle in setOf(
                    MuscleGroup.LATS,
                    MuscleGroup.UPPER_BACK,
                    MuscleGroup.REAR_DELTS,
                ) || exercise.movementPattern in setOf(
                    MovementPattern.VERTICAL_PULL,
                    MovementPattern.HORIZONTAL_PULL,
                ) -> GripPresetConfig(
                    chipPlaceholder = "Accessoire…",
                    options = listOf(
                        "Barre large",
                        "Triangle (neutre)",
                        "Barre droite",
                        "Poignée D (1 bras)",
                        "Corde",
                        "Prise serrée",
                        "Supination",
                    ),
                )

                else -> GripPresetConfig(
                    chipPlaceholder = "Accessoire…",
                    options = listOf(
                        "Poignée D (1 bras)",
                        "Barre droite",
                        "Barre EZ",
                        "Corde",
                        "Sangle",
                    ),
                )
            }
        }

        if (exercise.movementPattern == MovementPattern.VERTICAL_PULL) {
            return GripPresetConfig(
                chipPlaceholder = "Prise…",
                options = listOf(
                    "Pronation",
                    "Supination",
                    "Prise neutre",
                    "Prise large",
                    "Prise serrée",
                ),
            )
        }

        val hasBarbellOrMachine = exercise.equipmentRequirements.any { req ->
            val cat = equipmentById[req.equipmentId]?.category
            cat == EquipmentCategory.BARBELL || cat == EquipmentCategory.MACHINE
        }
        val hasDumbbellOnly = exercise.equipmentRequirements.isNotEmpty() &&
            exercise.equipmentRequirements.all { req ->
                equipmentById[req.equipmentId]?.category == EquipmentCategory.DUMBBELL
            }

        if (
            exercise.movementPattern == MovementPattern.HORIZONTAL_PULL &&
            (!hasDumbbellOnly && (hasBarbellOrMachine || "rowing" in lowerText || "tirage" in lowerText))
        ) {
            return GripPresetConfig(
                chipPlaceholder = "Prise…",
                options = listOf(
                    "Pronation",
                    "Supination",
                    "Prise neutre",
                    "Prise large",
                    "Prise serrée",
                ),
            )
        }

        val isBarbellArmExercise = exercise.primaryMuscle in setOf(
            MuscleGroup.BICEPS,
            MuscleGroup.FOREARMS,
        ) && (hasBarbellOrMachine || "barre" in lowerText || "ez" in lowerText) &&
            !hasDumbbellOnly

        if (isBarbellArmExercise) {
            return GripPresetConfig(
                chipPlaceholder = "Barre / Prise…",
                options = listOf(
                    "Barre EZ",
                    "Barre droite",
                    "Prise large",
                    "Prise serrée",
                    "Pronation",
                ),
            )
        }

        return null
    }
}
