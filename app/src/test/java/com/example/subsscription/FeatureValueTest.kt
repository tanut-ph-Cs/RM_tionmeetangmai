package com.example.subsscription

import com.example.subsscription.domain.FeatureFit
import com.example.subsscription.domain.FeatureItem
import com.example.subsscription.domain.FeatureValue
import com.example.subsscription.domain.ServiceCategory
import com.example.subsscription.domain.StudyConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FeatureValueTest {
    private fun value(vararg baht: Double, cost: Double = 57.5) = FeatureValue.of(baht.map { FeatureItem("x", it) }, cost)

    @Test fun sumAgainstMonthlyCost() {
        val v = value(40.0, 20.0, 0.0)!!
        assertEquals(2.5, v.net, 1e-9)
        assertEquals(FeatureFit.WORTH, v.fit())
        assertEquals(7, v.level())
        assertNull(value())
        assertNull(value(10.0, cost = 0.0))
    }

    @Test fun fit_boundaries() {
        assertEquals(FeatureFit.WORTH, value(100.0, cost = 100.0)!!.fit())
        assertEquals(FeatureFit.ALMOST, value(70.0, cost = 100.0)!!.fit())
        assertEquals(FeatureFit.NOT_WORTH, value(69.0, cost = 100.0)!!.fit())
        assertEquals(0, value(0.0)!!.level())
    }

    /** ช่องเงินที่ว่างไม่เท่ากับ 0 บาท ผู้ใช้ต้องตอบเอง */
    @Test fun parse() {
        assertEquals(listOf(FeatureItem("หมวด", 1200.0), FeatureItem("ธีม", 0.0)), FeatureValue.parse(listOf(" หมวด " to "1,200", "" to " ", "ธีม" to "0")))
        assertNull(FeatureValue.parse(listOf("หมวด" to "")))
        assertNull(FeatureValue.parse(listOf("" to "10")))
        assertNull(FeatureValue.parse(listOf("หมวด" to "-1")))
        assertNull(FeatureValue.parse(listOf("" to "")))
    }

    @Test fun parseCount() {
        val item = FeatureValue.parseCount("รายการ", "60", "1.5")!!
        assertEquals(90.0, item.bahtPerMonth, 1e-9)
        assertEquals(1.5, item.bahtPerUse!!, 1e-9)
        assertEquals(32.5, FeatureValue.of(listOf(item), 57.5)!!.net, 1e-9)
        assertNull(FeatureValue.parseCount("รายการ", "0", "1")!!.bahtPerUse)
        for ((n, b) in listOf("" to "1", "10" to "", "1.5" to "1", "-1" to "1", "10" to "-1"))
            assertNull("$n/$b", FeatureValue.parseCount("รายการ", n, b))
    }

    /** หมวดการเงินใช้ดูส่วนตัว ขอบเขตงานวิจัยต้องไม่เปลี่ยน */
    @Test fun studyScopeUnchanged() {
        assertEquals(setOf(ServiceCategory.VIDEO, ServiceCategory.STORAGE, ServiceCategory.AI), StudyConfig.ENABLED_CATEGORIES)
    }
}
