package com.example.subsscription

import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.domain.EmailReceipts
import com.example.subsscription.domain.EmailText
import com.example.subsscription.domain.ForeignAmount
import com.example.subsscription.domain.ReceiptParser
import com.example.subsscription.domain.ServiceCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EmailReceiptsTest {
    private fun svc(id: String) = ServiceCatalog.all.first { it.id == id }
    private val day = LocalDate.of(2026, 12, 20)

    @Test fun htmlTableReceipt() {
        val html = "<html><head><style>.a{color:red}</style></head><body><p>Netflix</p><table><tr><td>Total</td><td><b>THB&nbsp;419.00</b></td></tr></table><p>Date: 19 Dec 2026</p></body></html>"
        val r = EmailReceipts.pick(svc("netflix"), listOf(EmailText(day, EmailReceipts.htmlToText(html))))!!
        assertEquals(419.0, r.amount!!, 0.0)
        assertEquals(LocalDate.of(2026, 12, 19), r.date)
    }

    @Test fun latestReceiptWithAmountWins() {
        val r = EmailReceipts.pick(svc("viu"), listOf(
            EmailText(day.minusDays(30), "Viu total 99 บาท"), EmailText(day, "Viu total 119 บาท"), EmailText(day.plusDays(1), "Viu ขอบคุณ"),
        ))!!
        assertEquals(119.0, r.amount!!, 0.0)
        assertEquals(day, r.date)
    }

    @Test fun foreignCurrencyIsNotReadAsBaht() {
        assertNull(ReceiptParser.findAmount("Total 20.00 USD"))
        assertNull(ReceiptParser.findAmount("Total: $20.00"))
        val r = EmailReceipts.pick(svc("chatgpt"), listOf(EmailText(day, "ChatGPT Plus\nTotal 20.00 USD")))!!
        assertNull(r.amount)
    }

    private val stripe = listOf(
        "Receipt from Anthropic, PBC", "$21.40", "Paid on November 29, 2026 with", "Nov 26–Dec 26, 2026", "Claude Pro $20.00", "Qty 1",
        "Subtotal $20.00", "Total excluding tax $20.00", "VAT - Thailand (7%) $1.40", "Total $21.40", "Amount paid $21.40",
    ).joinToString("\n")

    @Test fun dollarReceiptUsesBillingPeriodAndShowsForeignAmount() {
        val r = EmailReceipts.pick(svc("claude"), listOf(EmailText(LocalDate.of(2026, 11, 30), stripe)))!!
        assertNull(r.amount)
        assertEquals(ForeignAmount(21.40, "USD"), r.foreignAmount)
        assertEquals(LocalDate.of(2026, 11, 26), r.date)
        assertFalse(r.credited)
    }

    @Test fun creditedReceiptIsFlagged() =
        assertTrue(EmailReceipts.pick(svc("claude"), listOf(EmailText(LocalDate.of(2026, 11, 30), stripe + "\nCredited subtotal -$20.00")))!!.credited)

    @Test fun periodRules() {
        assertEquals(LocalDate.of(2026, 12, 20) to BillingPeriod.MONTHLY, ReceiptParser.findPeriod("Dec 20 – Jan 20, 2027"))
        assertEquals(LocalDate.of(2026, 11, 26) to BillingPeriod.YEARLY, ReceiptParser.findPeriod("Nov 26, 2026 - Nov 26, 2027"))
        assertNull(ReceiptParser.findPeriod("Nov 26 - Dec 5, 2026"))
        assertEquals(LocalDate.of(2026, 11, 29), ReceiptParser.findDate("Paid on November 29, 2026"))
    }

    @Test fun subtotalIsNotMistakenForTotal() =
        assertEquals(107.0, ReceiptParser.findAmount("Subtotal 100.00 บาท\nTotal 107.00 บาท")!!, 0.0)

    @Test fun emailAboutAnotherServiceIsIgnored() =
        assertNull(EmailReceipts.pick(svc("netflix"), listOf(EmailText(day, "Viu total 119 บาท"))))

    @Test fun farAwayDateFallsBackToReceivedDate() {
        val r = EmailReceipts.pick(svc("claude"), listOf(EmailText(day, "Claude Pro total 700 บาท\nExpires 1 Jan 2028")))!!
        assertEquals(day, r.date)
    }

    @Test fun queryIsLimitedToChosenServiceAndRecentReceipts() {
        val q = EmailReceipts.query(svc("netflix"))
        assertTrue(q.contains("\"Netflix\"") && q.contains("newer_than:35d") && q.contains("subject:receipt"))
        assertFalse(q.contains("Viu"))
    }
}
