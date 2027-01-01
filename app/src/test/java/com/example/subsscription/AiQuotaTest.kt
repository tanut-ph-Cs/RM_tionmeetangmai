package com.example.subsscription

import com.example.subsscription.domain.AiFit
import com.example.subsscription.domain.AiQuota
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AiQuotaTest {
    @Test fun parse_acceptsValidAndOptionalDays() {
        assertEquals(AiQuota(62.5, 20), AiQuota.parse(" 62.5% ", "20"))
        assertEquals(AiQuota(0.0, null), AiQuota.parse("0", " "))
    }

    @Test fun parse_rejectsBadInput() {
        for ((p, d) in listOf("" to "", "-1" to "", "101" to "", "NaN" to "", "a" to "", "50" to "32", "50" to "-1", "50" to "1.5"))
            assertNull("$p/$d", AiQuota.parse(p, d))
    }

    @Test fun fit_boundaries() {
        assertEquals(AiFit.LIGHT, AiQuota(29.9, null).fit())
        assertEquals(AiFit.GOOD, AiQuota(30.0, null).fit())
        assertEquals(AiFit.NEAR_LIMIT, AiQuota(90.0, null).fit())
    }

    @Test fun costPerDay_andLevel() {
        assertEquals(35.0, AiQuota(50.0, 20).bahtPerDay(700.0)!!, 1e-9)
        assertNull(AiQuota(50.0, null).bahtPerDay(700.0))
        assertNull(AiQuota(50.0, 0).bahtPerDay(700.0))
        assertNull(AiQuota(50.0, 20).bahtPerDay(0.0))
        assertEquals(0, AiQuota(0.0, null).level())
        assertEquals(7, AiQuota(100.0, null).level())
    }
}
