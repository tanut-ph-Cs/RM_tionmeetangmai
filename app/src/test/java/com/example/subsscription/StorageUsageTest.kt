package com.example.subsscription

import com.example.subsscription.domain.ReceiptParser
import com.example.subsscription.domain.ServiceCatalog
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
        assertEquals(15.0, StorageUsage.freeGb("Drive ของฉัน", drive)!!, 0.0)
        assertTrue(StorageUsage.canFetch("Google One / Drive", drive))
        assertFalse(StorageUsage.canFetch("OneDrive", "com.microsoft.skydrive"))
    }

    /** บริการที่พิมพ์ชื่อเองก็ไม่มี package เหมือน iCloud+ ต้องไม่ถูกมองเป็นตัวเดียวกัน */
    @Test fun icloud_matchesByNameOnly() {
        assertEquals(5.0, StorageUsage.freeGb("iCloud+", null)!!, 0.0)
        assertFalse(StorageUsage.canFetch("iCloud+", null))
        assertNull(StorageUsage.freeGb("Make by kbank", null))
        assertNull(ServiceCatalog.find("Make by kbank", null))
    }

    @Test fun icloud_receiptDetectedWithoutStealingOthers() {
        assertEquals("icloud", ReceiptParser.parse("Apple\niCloud+ with 200 GB\nTotal 99.00 บาท").service?.id)
        assertEquals("chatgpt", ReceiptParser.parse("ChatGPT Plus\n699.00 บาท\nApple Music, iCloud, App Store").service?.id)
    }
}
