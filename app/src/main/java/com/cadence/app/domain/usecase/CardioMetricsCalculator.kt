package com.cadence.app.domain.usecase

import com.cadence.app.domain.model.SetLog
import kotlin.math.roundToInt

enum class CardioField {
    DURATION,
    DISTANCE,
    SPEED,
    OTHER,
}

object CardioMetricsCalculator {

    fun deriveMissingMetrics(set: SetLog, editedField: CardioField): SetLog {
        val durSec = set.durationSeconds?.takeIf { it > 0 }
        val distM = set.distanceMeters?.takeIf { it > 0.0 }
        val speedKmh = set.avgSpeedKmh?.takeIf { it > 0.0 }

        return when {
            durSec != null && speedKmh != null && distM == null -> {
                val computedMeters = (speedKmh * (durSec / 3600.0) * 1000.0).roundToInt().toDouble()
                set.copy(distanceMeters = computedMeters)
            }

            durSec != null && distM != null && speedKmh == null -> {
                val rawKmh = (distM / 1000.0) / (durSec / 3600.0)
                val roundedKmh = (rawKmh * 10.0).roundToInt() / 10.0
                set.copy(avgSpeedKmh = roundedKmh)
            }

            distM != null && speedKmh != null && durSec == null -> {
                val computedSeconds = ((distM / 1000.0) / speedKmh * 3600.0).roundToInt().coerceAtLeast(1)
                set.copy(durationSeconds = computedSeconds)
            }

            editedField == CardioField.SPEED && durSec != null && speedKmh != null -> {
                val computedMeters = (speedKmh * (durSec / 3600.0) * 1000.0).roundToInt().toDouble()
                set.copy(distanceMeters = computedMeters)
            }

            else -> set
        }
    }
}
