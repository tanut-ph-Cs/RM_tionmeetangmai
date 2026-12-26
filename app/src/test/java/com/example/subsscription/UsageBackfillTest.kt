package com.example.subsscription

import com.example.subsscription.domain.Completeness
import com.example.subsscription.domain.UsageAggregation
import com.example.subsscription.domain.UsageBackfill
import com.example.subsscription.domain.UsageBackfill.Entry
import com.example.subsscription.domain.UsageSlice
import com.example.subsscription.domain.UsageSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UsageBackfillTest {
    private fun dec(d: Int) = LocalDate.of(2026, 12, d)
    private val start = dec(14)
    private val today = dec(26)
    private val granted = dec(24)

    private fun auto(day: LocalDate, h: Double, c: Completeness = Completeness.COMPLETE) =
        UsageSlice(h, UsageSource.AUTO_ANDROID, day, day, c, UsageAggregation.autoKey(1, day))

    private fun phone(day: LocalDate, h: Double) =
        UsageSlice(h, UsageSource.MANUAL_THIS_PHONE, day, day, Completeness.COMPLETE, UsageAggregation.phoneKey(1, day))

    @Test fun backfill_goesBeforeGrantDay_butSkipsPossiblyTruncatedFirstDay() {
        assertEquals(dec(18), UsageBackfill.firstDay(start, today, granted, dec(17), null))
    }

    @Test fun backfill_neverBeforeCycleStart() {
        assertEquals(start, UsageBackfill.firstDay(start, today, granted, dec(1), null))
    }

    @Test fun backfill_unknownRetention_fallsBackToGrantDay() {
        assertEquals(granted, UsageBackfill.firstDay(start, today, granted, null, null))
        assertEquals(dec(21), UsageBackfill.firstDay(start, today, dec(1), null, null))
    }

    @Test fun backfill_neverReadsWithdrawnPeriod() {
        assertEquals(dec(25), UsageBackfill.firstDay(start, today, dec(15), dec(16), dec(25)))
    }

    @Test fun missingDays_excludesAutoDaysAndToday() {
        assertEquals((14..23).map(::dec), UsageBackfill.missingDays(start, dec(31), today, setOf(dec(24), dec(25))))
        assertEquals(emptyList<LocalDate>(), UsageBackfill.missingDays(today, dec(31), today, emptySet()))
    }

    @Test fun autoDay_replacesPhoneEntryOfSameDay_butNotOtherDevices() {
        val tv = UsageSlice(1.0, UsageSource.MANUAL_OTHER_DEVICE, dec(22), dec(22), Completeness.COMPLETE, "tv")
        val s = UsageAggregation.summarize(listOf(phone(dec(21), 3.0), phone(dec(22), 2.0), auto(dec(22), 2.1), tv), start, today)
        assertEquals(2.1, s.autoHours, 1e-9)
        assertEquals(3.0, s.phoneManualHours, 1e-9)
        assertEquals(1.0, s.manualHours, 1e-9)
        assertEquals(6.1, s.hours, 1e-9)
        assertEquals(2, s.coveredDays)
    }

    @Test fun parse_distinguishesBlankZeroAndInvalid() {
        assertEquals(Entry.Blank, UsageBackfill.parse("", " "))
        assertEquals(Entry.Hours(0.0), UsageBackfill.parse("0", ""))
        assertEquals(Entry.Hours(7.1), UsageBackfill.parse("7", "6"))
        assertEquals(Entry.Hours(0.65), UsageBackfill.parse("", "39"))
        assertTrue(listOf("1.5" to "", "1" to "60", "24" to "1", "-1" to "", "x" to "3").all { (h, m) -> UsageBackfill.parse(h, m) == Entry.Invalid })
    }
}
