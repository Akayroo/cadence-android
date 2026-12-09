package com.cadence.app.core.format

import com.cadence.app.core.model.PaceUnit
import com.cadence.app.core.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnitFormatterTest {

    @Test
    fun `kg and lbs conversion round-trip stays accurate`() {
        val originalKg = 100.0
        val lbs = UnitFormatter.kgToLbs(originalKg)
        assertEquals(220.462262185, lbs, 1e-6)
        assertEquals(originalKg, UnitFormatter.lbsToKg(lbs), 1e-9)
    }

    @Test
    fun `formatWeight formats kg and lbs cleanly`() {
        assertEquals("80 kg", UnitFormatter.formatWeight(80.0, WeightUnit.KG))
        assertEquals("82,5 kg", UnitFormatter.formatWeight(82.5, WeightUnit.KG))
        assertEquals("0 kg", UnitFormatter.formatWeight(-0.0, WeightUnit.KG))
        assertEquals("176,4 lbs", UnitFormatter.formatWeight(80.0, WeightUnit.LBS))
    }

    @Test
    fun `formatDistance switches between meters and kilometers`() {
        assertEquals("0 m", UnitFormatter.formatDistance(0.0))
        assertEquals("0 m", UnitFormatter.formatDistance(-50.0))
        assertEquals("400 m", UnitFormatter.formatDistance(400.0))
        assertEquals("1 km", UnitFormatter.formatDistance(1000.0))
        assertEquals("1,5 km", UnitFormatter.formatDistance(1500.0))
        assertEquals("10 km", UnitFormatter.formatDistance(10_000.0))
        assertEquals("21,1 km", UnitFormatter.formatDistance(21_097.0))
    }

    @Test
    fun `formatDuration handles edge cases and hours`() {
        assertEquals("0 s", UnitFormatter.formatDuration(-5))
        assertEquals("0 s", UnitFormatter.formatDuration(0))
        assertEquals("45 s", UnitFormatter.formatDuration(45))
        assertEquals("1:00", UnitFormatter.formatDuration(60))
        assertEquals("3:05", UnitFormatter.formatDuration(185))
        assertEquals("1:02:15", UnitFormatter.formatDuration(3735))
    }

    @Test
    fun `formatPace returns null for non-positive distance or duration`() {
        assertNull(UnitFormatter.formatPace(0.0, 300, PaceUnit.MIN_PER_KM))
        assertNull(UnitFormatter.formatPace(-100.0, 300, PaceUnit.MIN_PER_KM))
        assertNull(UnitFormatter.formatPace(1000.0, 0, PaceUnit.MIN_PER_KM))
        assertNull(UnitFormatter.formatPace(1000.0, -10, PaceUnit.MIN_PER_KM))
    }

    @Test
    fun `formatPace formats all four pace and speed units`() {
        assertEquals("4:30 /km", UnitFormatter.formatPace(10_000.0, 2_700, PaceUnit.MIN_PER_KM))
        assertEquals("1:50 /100m", UnitFormatter.formatPace(1_500.0, 1_650, PaceUnit.MIN_PER_100M))
        assertEquals("2:05 /500m", UnitFormatter.formatPace(2_000.0, 500, PaceUnit.MIN_PER_500M))
        assertEquals("28,5 km/h", UnitFormatter.formatPace(28_500.0, 3_600, PaceUnit.KM_PER_H))
    }

    @Test
    fun `formatPace rolls rounding overflow 59_6 seconds cleanly into next minute`() {
        // 1000m in 299.6s per km: 2000m in 599s -> 299.5s/km -> rounds to 300s -> 5:00 /km (never 4:60)
        assertEquals("5:00 /km", UnitFormatter.formatPace(2_000.0, 599, PaceUnit.MIN_PER_KM))
        // 500m in 299.6s -> 1000m in 599.2s -> 500m pace = 149.8s -> 2:30 /500m
        assertEquals("5:00 /km", UnitFormatter.formatPace(1_000.0, 300, PaceUnit.MIN_PER_KM))
    }
}
