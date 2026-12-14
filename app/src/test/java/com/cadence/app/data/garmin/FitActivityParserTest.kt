package com.cadence.app.data.garmin

import com.cadence.app.core.model.SessionType
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FitActivityParserTest {

    private val parser = FitActivityParser()

    @Test
    fun `parses binary FIT session message accurately`() {
        val payload = ByteArrayOutputStream().apply {
            // Definition header: localMsgType=0, isDefinition=1 (0x40)
            write(0x40)
            write(0x00) // reserved
            write(0x00) // little endian
            writeU16LE(18) // globalMsgNum = Session (18)
            write(6) // 6 fields: start_time(2), sport(5), total_timer_time(8), total_distance(9), avg_hr(16), total_ascent(22)
            write(byteArrayOf(2, 4, 0x86.toByte()))
            write(byteArrayOf(5, 1, 0x00))
            write(byteArrayOf(8, 4, 0x86.toByte()))
            write(byteArrayOf(9, 4, 0x86.toByte()))
            write(byteArrayOf(16, 1, 0x02))
            write(byteArrayOf(22, 2, 0x84.toByte()))

            // Data record header: localMsgType=0 (0x00)
            write(0x00)
            writeU32LE(1_000_000_000L) // start_time FIT seconds
            write(5) // sport = 5 (SWIMMING)
            writeU32LE(1_800_000L) // 1800 s
            writeU32LE(150_000L) // 1500.0 m (cm)
            write(148) // avg HR = 148
            writeU16LE(0) // total ascent = 0
        }.toByteArray()

        val fitBytes = ByteArrayOutputStream().apply {
            write(14) // header size
            write(0x20) // protocol version
            writeU16LE(2100) // profile version
            writeU32LE(payload.size.toLong())
            write(".FIT".toByteArray(Charsets.US_ASCII))
            writeU16LE(0) // header CRC
            write(payload)
        }.toByteArray()

        val parsed = parser.parse(fitBytes.inputStream(), ZoneOffset.UTC).getOrThrow()
        assertEquals(SessionType.SWIMMING, parsed.sessionType)
        assertEquals(1800, parsed.durationSeconds)
        assertEquals(1500.0, parsed.distanceMeters!!, 1e-6)
        assertEquals(148, parsed.avgHeartRate)
        assertEquals("fit-1000000000-5", parsed.externalId)
    }

    @Test
    fun `rejects non-fit file cleanly`() {
        val result = parser.parse("not a fit file at all".byteInputStream())
        assertTrue(result.isFailure)
    }

    private fun ByteArrayOutputStream.writeU16LE(v: Int) {
        val buf = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(v.toShort())
        write(buf.array())
    }

    private fun ByteArrayOutputStream.writeU32LE(v: Long) {
        val buf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v.toInt())
        write(buf.array())
    }
}
