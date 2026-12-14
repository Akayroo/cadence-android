package com.cadence.app.data.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun `detects newer semantic version tags with v prefix and suffix`() {
        assertTrue(VersionComparator.isNewerVersion("v1.4.0-debug", "1.3.0"))
        assertTrue(VersionComparator.isNewerVersion("v2.0.0", "1.9.9"))
        assertTrue(VersionComparator.isNewerVersion("1.4.1", "1.4.0"))
        assertFalse(VersionComparator.isNewerVersion("v1.4.0-debug", "1.4.0"))
        assertFalse(VersionComparator.isNewerVersion("v1.3.0-debug", "1.4.0"))
    }
}
