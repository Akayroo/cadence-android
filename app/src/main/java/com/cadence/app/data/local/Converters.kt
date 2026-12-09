package com.cadence.app.data.local

import androidx.room.TypeConverter
import com.cadence.app.core.time.DateTimeConverters
import java.time.Instant
import java.time.LocalDate

/** Room type converters for calendar dates and UTC timestamps. */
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
}
