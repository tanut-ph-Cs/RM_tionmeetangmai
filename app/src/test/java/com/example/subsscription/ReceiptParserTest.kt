package com.example.subsscription

import com.example.subsscription.domain.ReceiptParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReceiptParserTest {

    @Test fun englishReceipt() {
        val r = ReceiptParser.parse(
            """
            Your Netflix membership
            Plan: Standard
            Date: 30 Nov 2026
            Total: THB 419.00
            """.trimIndent()
        )
        assertEquals("netflix", r.service?.id)
        assertEquals(419.0, r.amount!!, 0.0)
        assertEquals(LocalDate.of(2026, 11, 30), r.date)
    }

    @Test fun thaiReceiptWithBuddhistYear() {
        val r = ReceiptParser.parse(
            """
            ใบเสร็จ Disney+ Hotstar
            วันที่ 5 พ.ย. 2569
            ยอดชำระ 1,299.50 บาท
            """.trimIndent()
        )
        assertEquals("disney", r.service?.id)
        assertEquals(1299.5, r.amount!!, 1e-9)
        assertEquals(LocalDate.of(2026, 11, 5), r.date)
    }

    @Test fun numericDateAndCurrencyPrefix() {
        val r = ReceiptParser.parse("Viu Premium ฿119 paid on 01/12/2026")
        assertEquals("viu", r.service?.id)
        assertEquals(119.0, r.amount!!, 0.0)
        assertEquals(LocalDate.of(2026, 12, 1), r.date)
    }

    @Test fun ambiguousAmounts_areNotGuessed() {
        val r = ReceiptParser.parse("Netflix ฿199 or ฿299 depending on plan")
        assertNull(r.amount)
    }

    @Test fun twoServices_areNotGuessed() {
        val r = ReceiptParser.parse("Netflix and Viu bundle 299 บาท")
        assertNull(r.service)
        assertEquals(299.0, r.amount!!, 0.0)
    }

    @Test fun unsupportedText_returnsEmpty() {
        val r = ReceiptParser.parse("สวัสดีครับ วันนี้อากาศดี")
        assertTrue(r.isEmpty)
    }

    @Test fun invalidDate_isRejected() {
        assertNull(ReceiptParser.findDate("Date: 31/02/2026"))
    }
}
