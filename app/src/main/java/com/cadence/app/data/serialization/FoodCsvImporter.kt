package com.cadence.app.data.serialization

import com.cadence.app.core.model.FoodSource
import com.cadence.app.core.model.NutritionReferenceUnit
import com.cadence.app.domain.model.Food
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Parses CSV food tables (e.g. Ciqual/custom exports) with `;` or `,` delimiter.
 * Expected columns: name, brand, kcal_per_100, protein_per_100, carbs_per_100, fat_per_100, [fiber_per_100]
 */
@Singleton
class FoodCsvImporter @Inject constructor() {

    fun parseCsv(rawCsv: String, now: Instant = Instant.now()): Result<List<Food>> = runCatching {
        val lines = rawCsv.lines().map { it.trim() }.filter { it.isNotEmpty() }
        require(lines.isNotEmpty()) { "Fichier CSV vide." }

        val delimiter = if (lines.first().count { it == ';' } > lines.first().count { it == ',' }) ';' else ','
        val startIndex = if (lines.first().lowercase().contains("kcal") || lines.first().lowercase().contains("name") || lines.first().lowercase().contains("nom")) 1 else 0

        val result = mutableListOf<Food>()
        for (i in startIndex until lines.size) {
            val cols = splitCsvLine(lines[i], delimiter)
            if (cols.size < 6) continue
            val name = cols[0].trim()
            if (name.isEmpty()) continue
            val brand = cols[1].trim().takeIf { it.isNotEmpty() }
            val kcal = parseNum(cols[2]) ?: continue
            val protein = parseNum(cols[3]) ?: 0.0
            val carbs = parseNum(cols[4]) ?: 0.0
            val fat = parseNum(cols[5]) ?: 0.0
            val fiber = cols.getOrNull(6)?.let(::parseNum)

            result += Food(
                id = UUID.randomUUID().toString(),
                name = name,
                brand = brand,
                source = FoodSource.CSV_IMPORT,
                referenceAmount = 100.0,
                referenceUnit = NutritionReferenceUnit.GRAM,
                kcalPer100 = kcal.coerceAtLeast(0.0),
                proteinPer100 = protein.coerceAtLeast(0.0),
                carbsPer100 = carbs.coerceAtLeast(0.0),
                fatPer100 = fat.coerceAtLeast(0.0),
                fiberPer100 = fiber?.coerceAtLeast(0.0),
                updatedAt = now,
            )
        }
        result
    }

    private fun parseNum(raw: String): Double? {
        return raw.trim().replace(',', '.').toDoubleOrNull()
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var idx = 0
        while (idx < line.length) {
            val ch = line[idx]
            when {
                ch == '"' -> {
                    if (inQuotes && idx + 1 < line.length && line[idx + 1] == '"') {
                        current.append('"')
                        idx++
                    } else {
                        inQuotes = !inQuotes
                    }
                }

                ch == delimiter && !inQuotes -> {
                    fields += current.toString()
                    current.clear()
                }

                else -> current.append(ch)
            }
            idx++
        }
        fields += current.toString()
        return fields
    }
}
