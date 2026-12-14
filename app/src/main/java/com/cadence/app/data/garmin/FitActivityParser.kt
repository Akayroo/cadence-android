package com.cadence.app.data.garmin

import com.cadence.app.core.model.SessionType
import com.cadence.app.domain.model.ImportedActivity
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/**
 * Lightweight pure-Kotlin binary Garmin .FIT parser extracting Session (globalMsgNum 18) metrics:
 * sport, start_time, total_elapsed_time, total_distance, avg_heart_rate, max_heart_rate, total_ascent.
 */
class FitActivityParser @Inject constructor() {

    private data class FieldDef(
        val fieldNum: Int,
        val size: Int,
        val baseType: Int,
    )

    private data class LocalMsgDef(
        val globalMsgNum: Int,
        val isBigEndian: Boolean,
        val fields: List<FieldDef>,
        val devFieldTotalBytes: Int,
    )

    fun parse(
        inputStream: InputStream,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Result<ImportedActivity> = runCatching {
        val bytes = inputStream.readBytes()
        require(bytes.size >= 14) { "FIT file too small" }

        val headerSize = bytes[0].toInt() and 0xFF
        require(headerSize == 12 || headerSize == 14) { "Unsupported FIT header size: $headerSize" }
        require(
            bytes[8] == '.'.code.toByte() &&
                bytes[9] == 'F'.code.toByte() &&
                bytes[10] == 'I'.code.toByte() &&
                bytes[11] == 'T'.code.toByte(),
        ) { "Invalid FIT magic bytes" }

        val dataSize = ByteBuffer.wrap(bytes, 4, 4)
            .order(ByteOrder.LITTLE_ENDIAN)
            .int
        val dataEnd = (headerSize + dataSize).coerceAtMost(bytes.size)

        val localDefs = HashMap<Int, LocalMsgDef>()
        var offset = headerSize

        var sportCode: Int? = null
        var startTimeFitSec: Long? = null
        var totalElapsedMs: Long? = null
        var totalTimerMs: Long? = null
        var totalDistanceCm: Long? = null
        var avgHr: Int? = null
        var maxHr: Int? = null
        var totalAscentM: Int? = null

        while (offset < dataEnd) {
            val recordHeader = bytes[offset++].toInt() and 0xFF
            val isCompressedTimestamp = (recordHeader and 0x80) != 0

            if (isCompressedTimestamp) {
                val localMsgType = (recordHeader ushr 5) and 0x03
                val def = localDefs[localMsgType] ?: break
                val totalLen = def.fields.sumOf { it.size } + def.devFieldTotalBytes
                if (offset + totalLen > dataEnd) break
                offset += totalLen
                continue
            }

            val isDefinition = (recordHeader and 0x40) != 0
            val hasDevData = (recordHeader and 0x20) != 0
            val localMsgType = recordHeader and 0x0F

            if (isDefinition) {
                if (offset + 5 > dataEnd) break
                offset++ // reserved
                val arch = bytes[offset++].toInt() and 0xFF
                val isBigEndian = arch == 1
                val globalMsgNum = readUInt16(bytes, offset, isBigEndian)
                offset += 2
                val numFields = bytes[offset++].toInt() and 0xFF

                val fields = ArrayList<FieldDef>(numFields)
                for (i in 0 until numFields) {
                    if (offset + 3 > dataEnd) break
                    val fieldNum = bytes[offset++].toInt() and 0xFF
                    val size = bytes[offset++].toInt() and 0xFF
                    val baseType = bytes[offset++].toInt() and 0xFF
                    fields += FieldDef(fieldNum, size, baseType)
                }

                var devTotalBytes = 0
                if (hasDevData && offset < dataEnd) {
                    val numDevFields = bytes[offset++].toInt() and 0xFF
                    for (i in 0 until numDevFields) {
                        if (offset + 3 > dataEnd) break
                        offset++ // field_number
                        val devSize = bytes[offset++].toInt() and 0xFF
                        offset++ // developer_data_index
                        devTotalBytes += devSize
                    }
                }

                localDefs[localMsgType] = LocalMsgDef(
                    globalMsgNum = globalMsgNum,
                    isBigEndian = isBigEndian,
                    fields = fields,
                    devFieldTotalBytes = devTotalBytes,
                )
            } else {
                val def = localDefs[localMsgType] ?: break
                val payloadStart = offset
                for (field in def.fields) {
                    if (offset + field.size > dataEnd) break
                    if (def.globalMsgNum == MSG_SESSION) {
                        when (field.fieldNum) {
                            2 -> if (field.size == 4) {
                                val raw = readUInt32(bytes, offset, def.isBigEndian)
                                if (raw != 0xFFFFFFFFL) startTimeFitSec = raw
                            }
                            5 -> if (field.size == 1) {
                                val raw = bytes[offset].toInt() and 0xFF
                                if (raw != 0xFF) sportCode = raw
                            }
                            7 -> if (field.size == 4) {
                                val raw = readUInt32(bytes, offset, def.isBigEndian)
                                if (raw != 0xFFFFFFFFL) totalElapsedMs = raw
                            }
                            8 -> if (field.size == 4) {
                                val raw = readUInt32(bytes, offset, def.isBigEndian)
                                if (raw != 0xFFFFFFFFL) totalTimerMs = raw
                            }
                            9 -> if (field.size == 4) {
                                val raw = readUInt32(bytes, offset, def.isBigEndian)
                                if (raw != 0xFFFFFFFFL) totalDistanceCm = raw
                            }
                            16 -> if (field.size == 1) {
                                val raw = bytes[offset].toInt() and 0xFF
                                if (raw != 0xFF) avgHr = raw
                            }
                            17 -> if (field.size == 1) {
                                val raw = bytes[offset].toInt() and 0xFF
                                if (raw != 0xFF) maxHr = raw
                            }
                            22 -> if (field.size == 2) {
                                val raw = readUInt16(bytes, offset, def.isBigEndian)
                                if (raw != 0xFFFF) totalAscentM = raw
                            }
                        }
                    }
                    offset += field.size
                }
                offset = payloadStart + def.fields.sumOf { it.size } + def.devFieldTotalBytes
            }
        }

        val startSec = startTimeFitSec ?: error("No FIT session start_time found")
        val startedAt = Instant.ofEpochSecond(startSec + FIT_EPOCH_OFFSET_SECONDS)
        val durationSec = ((totalTimerMs ?: totalElapsedMs ?: 1000L) / 1000L).toInt().coerceAtLeast(1)
        val endedAt = startedAt.plusSeconds(durationSec.toLong())
        val (sessionType, defaultTitle) = mapSport(sportCode)

        ImportedActivity(
            externalSource = SOURCE_GARMIN_FIT,
            externalId = "fit-$startSec-${sportCode ?: 0}",
            title = defaultTitle,
            sessionType = sessionType,
            date = startedAt.atZone(zoneId).toLocalDate(),
            startedAt = startedAt,
            endedAt = endedAt,
            durationSeconds = durationSec,
            distanceMeters = totalDistanceCm?.let { it / 100.0 }?.takeIf { it > 0.0 },
            elevationGainMeters = totalAscentM?.toDouble()?.takeIf { it > 0.0 },
            avgHeartRate = avgHr,
            maxHeartRate = maxHr,
        )
    }

    private fun readUInt16(bytes: ByteArray, offset: Int, isBigEndian: Boolean): Int =
        if (isBigEndian) {
            ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
        } else {
            (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
        }

    private fun readUInt32(bytes: ByteArray, offset: Int, isBigEndian: Boolean): Long {
        val b0 = (bytes[offset].toLong() and 0xFFL)
        val b1 = (bytes[offset + 1].toLong() and 0xFFL)
        val b2 = (bytes[offset + 2].toLong() and 0xFFL)
        val b3 = (bytes[offset + 3].toLong() and 0xFFL)
        return if (isBigEndian) {
            (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
        } else {
            b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
        }
    }

    private fun mapSport(sportCode: Int?): Pair<SessionType, String> = when (sportCode) {
        1 -> SessionType.RUNNING to "Course à pied (Garmin)"
        2 -> SessionType.CYCLING to "Vélo (Garmin)"
        5 -> SessionType.SWIMMING to "Natation (Garmin)"
        10 -> SessionType.STRENGTH to "Musculation (Garmin)"
        15 -> SessionType.ENDURANCE to "Rameur / Multisport (Garmin)"
        else -> SessionType.ENDURANCE to "Activité Garmin"
    }

    companion object {
        const val SOURCE_GARMIN_FIT = "GARMIN_FIT"
        private const val MSG_SESSION = 18
        private const val FIT_EPOCH_OFFSET_SECONDS = 631_065_600L // 1989-12-31T00:00:00Z
    }
}
