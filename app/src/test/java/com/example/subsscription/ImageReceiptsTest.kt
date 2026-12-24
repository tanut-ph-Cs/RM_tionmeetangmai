package com.example.subsscription

import com.example.subsscription.domain.ImageReceipts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ImageReceiptsTest {
    private val today = LocalDate.of(2026, 12, 24)
    private fun parse(t: String) = ImageReceipts.parse(t, today)

    @Test fun cardStatementLine() {
        val r = parse("NETFLIX.COM\n-419.00\n15/12/2026 10:32")
        assertEquals("netflix", r.service?.id)
        assertEquals(listOf(419.0), r.amounts)
        assertEquals(LocalDate.of(2026, 12, 15), r.date)
    }

    @Test fun merchantWrittenWithoutSpaces() {
        assertEquals("youtube", parse("GOOGLE *YouTubePremium 179.00").service?.id)
        assertEquals("chatgpt", parse("OPENAI *CHATGPT SUBSCR 745.31").service?.id)
        assertEquals("m365", parse("MICROSOFT*365 209.00").service?.id)
    }

    @Test fun severalAmountsAreLeftToTheUser() =
        assertEquals(listOf(419.0, 1250.5), parse("Netflix 419.00\nBalance 1,250.50\nFee 0.00").amounts)

    @Test fun bahtIsChosenOverForeignAmount() {
        assertEquals(listOf(745.31), parse("OPENAI *CHATGPT SUBSCR\nUSD 20.00 THB 745.31").amounts)
        assertEquals(listOf(745.31), parse("CLAUDE.AI 20.00 USD\n745.31").amounts)
        assertTrue(parse("Claude $21.40").amounts.isEmpty())
        // สองยอดติดกันจนแยกสกุลไม่ได้ → ให้ผู้ใช้เลือก ไม่เดา
        assertEquals(listOf(745.31, 20.0), parse("CLAUDE.AI 745.31 USD 20.00").amounts)
        assertEquals(listOf(20.0, 745.31), parse("CLAUDE.AI 20.00 USD 745.31").amounts)
    }

    @Test fun timesPhoneNumbersAndRatesAreNotAmounts() =
        assertTrue(parse("10.32.15 Ref 2026.12.24 VAT 7.00% 08123456").amounts.isEmpty())

    @Test fun oldOrFutureDatesAreIgnored() {
        assertNull(parse("Netflix 01/02/2025").date)
        assertNull(parse("Netflix 01/02/2027").date)
    }

    @Test fun unrelatedImageGivesNothing() = assertTrue(parse("hello world").isEmpty)
}
