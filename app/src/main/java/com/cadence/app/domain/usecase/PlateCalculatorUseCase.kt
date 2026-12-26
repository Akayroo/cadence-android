package com.cadence.app.domain.usecase

import com.cadence.app.core.model.EquipmentCategory
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import javax.inject.Inject
import kotlin.math.abs

data class PlateCount(
    val weightKg: Double,
    val countPerSide: Int,
)

data class PlateBreakdown(
    val targetWeightKg: Double,
    val barbellWeightKg: Double,
    val platesPerSide: List<PlateCount>,
    val achievedWeightKg: Double,
    val remainderKg: Double,
)

/** Computes per-side barbell plate loading using a greedy descending pass. */
class PlateCalculatorUseCase @Inject constructor() {

    operator fun invoke(
        targetWeightKg: Double,
        barbellWeightKg: Double = DEFAULT_BARBELL_KG,
        availablePlatesKg: List<Double> = DEFAULT_PLATES_KG,
    ): PlateBreakdown {
        val safeTarget = targetWeightKg.coerceAtLeast(0.0)
        val safeBar = barbellWeightKg.coerceAtLeast(0.0)
        if (safeTarget <= safeBar) {
            return PlateBreakdown(
                targetWeightKg = safeTarget,
                barbellWeightKg = safeBar,
                platesPerSide = emptyList(),
                achievedWeightKg = safeBar,
                remainderKg = (safeTarget - safeBar).coerceAtMost(0.0),
            )
        }

        val sortedPlates = availablePlatesKg
            .filter { it > 0.0 }
            .distinct()
            .sortedDescending()

        var remainingPerSide = (safeTarget - safeBar) / 2.0
        val counts = mutableListOf<PlateCount>()

        for (plate in sortedPlates) {
            val count = ((remainingPerSide + EPSILON) / plate).toInt()
            if (count > 0) {
                counts += PlateCount(weightKg = plate, countPerSide = count)
                remainingPerSide -= count * plate
                if (remainingPerSide < 0.0) remainingPerSide = 0.0
            }
        }

        val loadedPlatesWeight = counts.sumOf { it.weightKg * it.countPerSide * 2.0 }
        val achieved = safeBar + loadedPlatesWeight
        val remainder = (safeTarget - achieved).let { if (abs(it) < 1e-6) 0.0 else it }

        return PlateBreakdown(
            targetWeightKg = safeTarget,
            barbellWeightKg = safeBar,
            platesPerSide = counts,
            achievedWeightKg = achieved,
            remainderKg = remainder,
        )
    }

    companion object {
        const val DEFAULT_BARBELL_KG = 20.0
        val DEFAULT_PLATES_KG = listOf(20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
        val BAR_WEIGHT_PRESETS_KG = listOf(0.0, 10.0, 15.0, 20.0, 25.0)
        private const val EPSILON = 1e-6

        private val EXCLUDED_KEYWORDS = listOf(
            "barre fixe",
            "barre de traction",
            "barres parallèles",
            "poulie",
            "câble",
            "cable",
            "haltère",
            "haltere",
            "dumbbell",
            "kettlebell",
        )

        private val PLATE_LOADED_KEYWORDS = listOf(
            "barre",
            "barbell",
            "ez",
            "trap bar",
            "hex bar",
            "smith",
            "hack squat",
            "presse à cuisses",
            "leg press",
            "t-bar",
            "landmine",
            "pendulum",
            "belt squat",
        )

        fun supportsPlateCalculator(
            exercise: Exercise?,
            equipmentById: Map<String, Equipment>,
        ): Boolean {
            if (exercise == null) return false
            val text = (listOf(exercise.name) + exercise.alternativeNames + exercise.tags)
                .joinToString(" ")
                .lowercase()
            if (EXCLUDED_KEYWORDS.any { it in text }) return false
            val hasBarbellEquipment = exercise.equipmentRequirements.any { req ->
                equipmentById[req.equipmentId]?.category == EquipmentCategory.BARBELL
            }
            if (hasBarbellEquipment) return true
            return PLATE_LOADED_KEYWORDS.any { it in text }
        }

        fun defaultBarWeightKg(
            exercise: Exercise?,
            userDefaultBarKg: Double,
        ): Double {
            if (exercise == null) return userDefaultBarKg
            val text = (listOf(exercise.name) + exercise.alternativeNames)
                .joinToString(" ")
                .lowercase()
            return when {
                "ez" in text || "pupitre" in text -> 10.0
                "trap bar" in text || "hex bar" in text -> 25.0
                "presse à cuisses" in text ||
                    "leg press" in text ||
                    "hack squat" in text ||
                    "belt squat" in text ||
                    "pendulum" in text ||
                    "t-bar" in text -> 0.0
                "smith" in text -> 15.0
                else -> userDefaultBarKg
            }
        }
    }
}
