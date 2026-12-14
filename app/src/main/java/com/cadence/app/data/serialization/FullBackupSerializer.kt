package com.cadence.app.data.serialization

import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class FullBackupSerializer @Inject constructor() {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(payload: FullBackupPayload): String {
        return json.encodeToString(payload)
    }

    fun decode(rawJson: String): Result<FullBackupPayload> = runCatching {
        require(rawJson.isNotBlank()) { "Fichier JSON vide." }
        val payload = json.decodeFromString<FullBackupPayload>(rawJson)
        validatePayload(payload)
        payload
    }

    fun preview(rawJson: String): Result<BackupPreviewSummary> {
        return decode(rawJson).map { payload ->
            val setCount = payload.workoutSessions.sumOf { session ->
                session.exerciseLogs.sumOf { it.setLogs.size }
            }
            BackupPreviewSummary(
                exportSchemaVersion = payload.exportSchemaVersion,
                exportedAt = payload.exportedAt,
                appVersion = payload.appVersion,
                equipmentCount = payload.equipment.size,
                exerciseCount = payload.exercises.size,
                routineCount = payload.routines.size,
                workoutSessionCount = payload.workoutSessions.size,
                setCount = setCount,
                dailyCheckInCount = payload.dailyCheckIns.size,
                personalRecordCount = payload.personalRecords.size,
                bodyMetricCount = payload.bodyMetrics.size,
            )
        }
    }

    private fun validatePayload(payload: FullBackupPayload) {
        require(
            payload.exportSchemaVersion in 1..FullBackupPayload.CURRENT_EXPORT_SCHEMA_VERSION,
        ) {
            "Version de sauvegarde non supportée : ${payload.exportSchemaVersion}"
        }
        require(payload.exportedAt.isNotBlank()) { "Horodatage d'export manquant." }
        runCatching { Instant.parse(payload.exportedAt) }
            .getOrElse { throw IllegalArgumentException("Format exportedAt invalide.", it) }

        payload.equipment.forEach { eq ->
            require(eq.id.isNotBlank() && eq.name.isNotBlank()) { "Équipement invalide." }
        }
        payload.exercises.forEach { ex ->
            require(ex.id.isNotBlank() && ex.name.isNotBlank()) { "Exercice invalide." }
        }
        payload.routines.forEach { r ->
            require(r.id.isNotBlank() && r.name.isNotBlank()) { "Routine invalide." }
            r.days.forEach { d ->
                require(d.id.isNotBlank() && d.name.isNotBlank()) { "Jour de routine invalide." }
                d.exercises.forEach { re ->
                    require(re.id.isNotBlank() && re.exerciseId.isNotBlank()) {
                        "Exercice de routine invalide."
                    }
                }
            }
        }
        payload.workoutSessions.forEach { ws ->
            require(ws.id.isNotBlank() && ws.name.isNotBlank()) { "Séance invalide." }
            LocalDate.parse(ws.date)
            ws.exerciseLogs.forEach { log ->
                require(log.id.isNotBlank() && log.exerciseId.isNotBlank()) {
                    "Journal d'exercice invalide."
                }
                log.setLogs.forEach { set ->
                    require(set.id.isNotBlank()) { "Série invalide." }
                }
            }
        }
        payload.dailyCheckIns.forEach { ci ->
            require(ci.id.isNotBlank()) { "Check-in invalide." }
            LocalDate.parse(ci.date)
        }
        payload.personalRecords.forEach { pr ->
            require(pr.id.isNotBlank() && pr.exerciseId.isNotBlank()) { "Record personnel invalide." }
            LocalDate.parse(pr.date)
        }
        payload.bodyMetrics.forEach { bm ->
            require(bm.id.isNotBlank()) { "Mesure corporelle invalide." }
            LocalDate.parse(bm.date)
        }
    }
}
