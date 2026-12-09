package com.cadence.app.core.time

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DateTimeConvertersTest {

    @Test
    fun `localDate ISO round-trip preserves exact calendar date`() {
        val date = LocalDate.of(2026, 12, 7)
        val iso = DateTimeConverters.localDateToIso(date)
        assertEquals("2026-12-07", iso)
        assertEquals(date, DateTimeConverters.isoToLocalDate(iso))
    }

    @Test
    fun `isoToLocalDate returns null cleanly on invalid input`() {
        assertNull(DateTimeConverters.isoToLocalDate(""))
        assertNull(DateTimeConverters.isoToLocalDate("not-a-date"))
        assertNull(DateTimeConverters.isoToLocalDate("2026-02-30"))
    }

    @Test
    fun `instant epoch millis round-trip is lossless`() {
        val instant = Instant.parse("2026-12-07T17:31:00.123Z")
        val millis = DateTimeConverters.instantToEpochMillis(instant)
        assertEquals(instant, DateTimeConverters.epochMillisToInstant(millis))
    }
}
