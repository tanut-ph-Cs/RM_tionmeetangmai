package com.example.subsscription

import com.example.subsscription.domain.StorageFit
import com.example.subsscription.domain.StorageUsage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageUsageTest {
    private val drive = "com.google.android.apps.docs"
    private val gb = 1024L * 1024 * 1024

    @Test fun bytes_matchProviderGb() {
        assertEquals(StorageUsage(100.0, 60.0), StorageUsage.fromBytes(100 * gb, 60 * gb))
        assertNull(StorageUsage.fromBytes(0, gb))
        assertNull(StorageUsage.fromBytes(100 * gb, -1))
    }

    @Test fun metrics() {
        val u = StorageUsage(100.0, 60.0)
        assertEquals(60.0, u.percent, 1e-9)
        assertEquals(45.0, u.aboveFree(15.0), 1e-9)
        assertEquals(0.0, StorageUsage(100.0, 9.0).aboveFree(15.0), 1e-9)
        assertEquals(1.0, u.bahtPerGb(60.0)!!, 1e-9)
        assertNull(StorageUsage(100.0, 0.0).bahtPerGb(60.0))
        assertNull(u.bahtPerGb(0.0))
    }

    @Test fun fit_boundaries() {
        fun fit(used: Double, free: Double? = 15.0) = StorageUsage(100.0, used).fit(free)
        assertEquals(StorageFit.FREE_IS_ENOUGH, fit(15.0))
        assertEquals(StorageFit.TOO_BIG, fit(15.1))
        assertEquals(StorageFit.TOO_BIG, fit(10.0, free = null))
        assertEquals(StorageFit.GOOD, fit(50.0))
        assertEquals(StorageFit.ALMOST_FULL, fit(90.0))
        assertEquals(StorageFit.ALMOST_FULL, fit(120.0))
    }

    @Test fun level_fillsSevenSteps() {
        assertEquals(0, StorageUsage(100.0, 0.0).level())
        assertEquals(1, StorageUsage(100.0, 1.0).level())
        assertEquals(5, StorageUsage(100.0, 60.0).level())
        assertEquals(7, StorageUsage(100.0, 130.0).level())
    }

    @Test fun parse_rejectsBadInput() {
        assertEquals(StorageUsage(2048.0, 60.5), StorageUsage.parse(" 2,048 ", "60.5"))
        assertEquals(StorageUsage(15.0, 16.0), StorageUsage.parse("15", "16"))
        for ((p, u) in listOf("" to "1", "100" to "", "0" to "1", "-1" to "1", "100" to "-1", "a" to "1", "NaN" to "1", "Infinity" to "1"))
            assertNull("$p/$u", StorageUsage.parse(p, u))
    }

    @Test fun providers() {
        assertEquals(15.0, StorageUsage.freeGb(drive)!!, 0.0)
        assertNull(StorageUsage.freeGb(null))
        assertTrue(StorageUsage.canFetch(drive))
        assertFalse(StorageUsage.canFetch("com.microsoft.skydrive"))
        assertFalse(StorageUsage.canFetch(null))
    }
}
