package com.cadence.app.core.format

import com.cadence.app.core.model.PaceUnit
import com.cadence.app.core.model.WeightUnit
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Formats canonical metric values (kg, m, s) for display. */
object UnitFormatter {

    const val LBS_PER_KG: Double = 2.20462262185

    private val frenchSymbols = DecimalFormatSymbols(Locale.FRANCE)

    fun kgToLbs(kg: Double): Double = kg * LBS_PER_KG

    fun lbsToKg(lbs: Double): Double = lbs / LBS_PER_KG

    fun formatDecimal(value: Double, maxDecimals: Int = 1): String {
        val safeMaxDecimals = maxDecimals.coerceAtLeast(0)
        val normalized = if (abs(value) < 1e-9) 0.0 else value
        val pattern = if (safeMaxDecimals == 0) {
            "0"
        } else {
            "0." + "#".repeat(safeMaxDecimals)
        }
        val formatter = DecimalFormat(pattern, frenchSymbols)
        val result = formatter.format(normalized)
        return if (result == "-0") "0" else result
    }

    fun formatWeight(kg: Double, unit: WeightUnit): String = when (unit) {
        WeightUnit.KG -> "${formatDecimal(kg, maxDecimals = 1)} kg"
        WeightUnit.LBS -> "${formatDecimal(kgToLbs(kg), maxDecimals = 1)} lbs"
    }

    fun formatReps(reps: Double): String = formatDecimal(reps, maxDecimals = 1)

    fun formatDistance(meters: Double): String {
        if (meters <= 0.0) return "0 m"
        return if (meters < 1000.0) {
            "${formatDecimal(meters, maxDecimals = 0)} m"
        } else {
            "${formatDecimal(meters / 1000.0, maxDecimals = 2)} km"
        }
    }

    fun formatDuration(seconds: Int): String {
        if (seconds <= 0) return "0 s"
        if (seconds < 60) return "$seconds s"
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val remainingSeconds = seconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, remainingSeconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, remainingSeconds)
        }
    }

    /**
     * Computes and formats pace or speed from canonical meters and seconds.
     * Returns null when distance or duration is non-positive.
     */
    fun formatPace(
        distanceMeters: Double,
        durationSeconds: Int,
        paceUnit: PaceUnit,
    ): String? {
        if (distanceMeters <= 0.0 || durationSeconds <= 0) return null

        return when (paceUnit) {
            PaceUnit.KM_PER_H -> {
                val speedKmh = (distanceMeters / 1000.0) / (durationSeconds / 3600.0)
                "${formatDecimal(speedKmh, maxDecimals = 1)} km/h"
            }

            PaceUnit.MIN_PER_KM -> formatSplitPace(distanceMeters, durationSeconds, 1000.0, "/km")
            PaceUnit.MIN_PER_100M -> formatSplitPace(distanceMeters, durationSeconds, 100.0, "/100m")
            PaceUnit.MIN_PER_500M -> formatSplitPace(distanceMeters, durationSeconds, 500.0, "/500m")
        }
    }

    private fun formatSplitPace(
        distanceMeters: Double,
        durationSeconds: Int,
        splitMeters: Double,
        unitSuffix: String,
    ): String {
        val secondsPerSplit = durationSeconds * (splitMeters / distanceMeters)
        val roundedTotalSeconds = secondsPerSplit.roundToInt().coerceAtLeast(1)
        val minutes = roundedTotalSeconds / 60
        val seconds = roundedTotalSeconds % 60
        return String.format(Locale.US, "%d:%02d %s", minutes, seconds, unitSuffix)
    }
}
