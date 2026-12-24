package com.example.subsscription

import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.domain.Currencies
import com.example.subsscription.domain.ForeignAmount
import com.example.subsscription.domain.ImageReceipts
import com.example.subsscription.domain.ReceiptParser
import com.example.subsscription.domain.ReminderRules
import com.example.subsscription.domain.ReminderType
import com.example.subsscription.domain.Schedule
import com.example.subsscription.domain.ScoreInput
import com.example.subsscription.domain.ScoreReason
import com.example.subsscription.domain.ServiceCategory
import com.example.subsscription.domain.WorthScoreCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class YearlyAndCurrencyTest {
    private val start = LocalDate.of(2026, 12, 24)

    @Test fun yearlyCycleDates() {
        assertEquals(LocalDate.of(2027, 12, 24), Schedule.renewalDate(start, BillingPeriod.YEARLY))
        assertEquals(LocalDate.of(2027, 12, 23), Schedule.cycleEnd(start, BillingPeriod.YEARLY))
        assertEquals(LocalDate.of(2029, 2, 28), Schedule.renewalDate(LocalDate.of(2028, 2, 29), BillingPeriod.YEARLY))
        assertEquals(LocalDate.of(2027, 1, 24), Schedule.renewalDate(start))
    }

    @Test fun yearlyIsRemindedSevenDaysAhead() {
        fun due(before: Long, p: BillingPeriod) = ReminderRules.due(start.minusDays(before), start, isFree = false, followedUp = false, period = p)
        assertNull(due(8, BillingPeriod.YEARLY))
        assertEquals(ReminderType.PAY_SOON, due(7, BillingPeriod.YEARLY))
        assertEquals(ReminderType.PAY_DAY, due(0, BillingPeriod.YEARLY))
        assertNull(due(4, BillingPeriod.MONTHLY))
    }

    @Test fun yearlyIsOutsideTheStudy() {
        val o = WorthScoreCalculator.evaluate(
            ScoreInput(ServiceCategory.VIDEO, false, false, false, false, 1290.0, start, start.plusYears(1), start, false, emptyList(), BillingPeriod.YEARLY), null)
        assertEquals(ScoreReason.YEARLY_NOT_IN_SCOPE, o.reason)
        assertNull(o.worthScore)
    }

    @Test fun convertsWithTwoDecimals() {
        assertEquals(728.99, ForeignAmount(21.40, "USD").toBaht(34.065), 0.0)
        assertEquals("21.40 USD", ForeignAmount(21.4, "USD").label())
    }

    @Test fun findsForeignAmountOnEitherSide() {
        assertEquals(ForeignAmount(21.4, "USD"), ReceiptParser.findForeignAmount("Subtotal $20.00\nTotal $21.40\nAmount paid $21.40"))
        assertEquals(ForeignAmount(1200.0, "JPY"), ReceiptParser.findForeignAmount("Total 1,200 JPY"))
        assertEquals(ForeignAmount(9.99, "EUR"), ReceiptParser.findForeignAmount("Total: €9.99"))
        assertNull(ReceiptParser.findForeignAmount("Total 419.00 บาท"))
        assertNull(ReceiptParser.findForeignAmount("Total 419.00 THB"))
        assertNull(Currencies.codeOf("THB"))
    }

    @Test fun yearlyPrice() {
        assertTrue(ReceiptParser.hasYearlyPrice("Total: ฿1,290.00/year"))
        assertTrue(ReceiptParser.hasYearlyPrice("ยอดรวม 1,290.00 บาท/ปี"))
        assertFalse(ReceiptParser.hasYearlyPrice("Total: ฿119.00/month · Switch to annual plan"))
    }

    @Test fun imageWithOnlyForeignAmount() {
        assertEquals(ForeignAmount(20.0, "USD"), ImageReceipts.parse("Claude\nUSD 20.00", start).foreign)
        assertNull(ImageReceipts.parse("ChatGPT\nUSD 20.00 THB 745.31", start).foreign)
    }
}
