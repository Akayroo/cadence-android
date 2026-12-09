package com.cadence.app.core.time

import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Converts between ISO-8601 calendar dates / UTC timestamps and persistence primitives. */
object DateTimeConverters {

    fun localDateToIso(date: LocalDate): String = date.toString()

    fun isoToLocalDate(value: String): LocalDate? = try {
        LocalDate.parse(value)
    } catch (_: DateTimeParseException) {
        null
    }

    fun instantToEpochMillis(instant: Instant): Long = instant.toEpochMilli()

    fun epochMillisToInstant(epochMillis: Long): Instant = Instant.ofEpochMilli(epochMillis)
}
