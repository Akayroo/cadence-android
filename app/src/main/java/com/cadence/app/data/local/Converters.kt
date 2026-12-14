package com.cadence.app.data.local

import androidx.room.TypeConverter
import com.cadence.app.core.time.DateTimeConverters
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Room type converters for calendar dates, UTC timestamps, and string lists. */
class Converters {

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? =
        value?.let(DateTimeConverters::localDateToIso)

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? =
        value?.let(DateTimeConverters::isoToLocalDate)

    @TypeConverter
    fun fromInstant(value: Instant?): Long? =
        value?.let(DateTimeConverters::instantToEpochMillis)

    @TypeConverter
    fun toInstant(value: Long?): Instant? =
        value?.let(DateTimeConverters::epochMillisToInstant)

    @TypeConverter
    fun fromStringList(value: List<String>?): String =
        Json.encodeToString(value ?: emptyList())

    @TypeConverter
    fun toStringList(value: String?): List<String> {
        if (value.isNullOrBlank()) return emptyList()
        return runCatching { Json.decodeFromString<List<String>>(value) }
            .getOrDefault(emptyList())
    }
}
