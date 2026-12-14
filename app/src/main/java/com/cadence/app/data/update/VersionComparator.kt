package com.cadence.app.data.update

object VersionComparator {

    fun parseSemverParts(rawVersion: String): List<Int> {
        val cleaned = rawVersion.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isEmpty()) return listOf(0, 0, 0)
        return cleaned.split('.').map { it.toIntOrNull() ?: 0 }.let { parts ->
            listOf(
                parts.getOrElse(0) { 0 },
                parts.getOrElse(1) { 0 },
                parts.getOrElse(2) { 0 },
            )
        }
    }

    fun isNewerVersion(candidateTag: String, currentVersionName: String): Boolean {
        val candidate = parseSemverParts(candidateTag)
        val current = parseSemverParts(currentVersionName)
        for (i in 0..2) {
            if (candidate[i] > current[i]) return true
            if (candidate[i] < current[i]) return false
        }
        return false
    }
}
