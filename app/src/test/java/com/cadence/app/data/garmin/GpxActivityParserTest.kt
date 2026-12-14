package com.cadence.app.data.garmin

import com.cadence.app.core.model.SessionType
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GpxActivityParserTest {

    private val parser = GpxActivityParser()

    @Test
    fun `parses valid garmin GPX track with distance, elevation, duration and HR`() {
        val gpx = """
            <?xml version="1.0" encoding="UTF-8"?>
            <gpx version="1.1" creator="Garmin Connect" xmlns="http://www.topografix.com/GPX/1/1" xmlns:gpxtpx="http://www.garmin.com/xmlschemas/TrackPointExtension/v1">
              <trk>
                <name>Sortie footing</name>
                <type>running</type>
                <trkseg>
                  <trkpt lat="48.8566" lon="2.3522">
                    <ele>35.0</ele>
                    <time>2026-12-11T08:00:00Z</time>
                    <extensions><gpxtpx:TrackPointExtension><gpxtpx:hr>140</gpxtpx:hr></gpxtpx:TrackPointExtension></extensions>
                  </trkpt>
                  <trkpt lat="48.8656" lon="2.3522">
                    <ele>50.0</ele>
                    <time>2026-12-11T08:05:00Z</time>
                    <extensions><gpxtpx:TrackPointExtension><gpxtpx:hr>160</gpxtpx:hr></gpxtpx:TrackPointExtension></extensions>
                  </trkpt>
                </trkseg>
              </trk>
            </gpx>
        """.trimIndent()

        val result = parser.parse(gpx.byteInputStream(), ZoneOffset.UTC).getOrThrow()
        assertEquals("Sortie footing", result.title)
        assertEquals(SessionType.RUNNING, result.sessionType)
        assertEquals(300, result.durationSeconds)
        assertEquals(15.0, result.elevationGainMeters!!, 0.1)
        assertEquals(150, result.avgHeartRate)
        assertEquals(160, result.maxHeartRate)
        // ~1000m north (0.009 deg lat)
        assertTrue(result.distanceMeters!! in 950.0..1050.0)
    }

    @Test
    fun `returns failure cleanly on invalid xml`() {
        val result = parser.parse("<invalid>".byteInputStream())
        assertTrue(result.isFailure)
    }
}
