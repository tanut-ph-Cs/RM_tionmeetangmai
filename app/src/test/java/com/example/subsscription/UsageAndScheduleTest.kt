package com.example.subsscription

import com.example.subsscription.domain.Completeness
import com.example.subsscription.domain.ForegroundEvent
import com.example.subsscription.domain.ForegroundTime
import com.example.subsscription.domain.Schedule
import com.example.subsscription.domain.UsageAggregation
import com.example.subsscription.domain.UsageSlice
import com.example.subsscription.domain.UsageSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UsageAndScheduleTest {
    private val d1 = LocalDate.of(2026, 11, 1)

    // ---------- กันนับซ้ำ ----------

    @Test fun manualEntrySameDeviceAndPeriod_isNotDoubleCounted() {
        val key = UsageAggregation.manualKey(7, "TV ", d1, d1.plusDays(9))
        val slices = listOf(
            UsageSlice(5.0, UsageSource.MANUAL_OTHER_DEVICE, d1, d1.plusDays(9), Completeness.ESTIMATED, key),
            UsageSlice(6.0, UsageSource.MANUAL_OTHER_DEVICE, d1, d1.plusDays(9), Completeness.ESTIMATED,
                UsageAggregation.manualKey(7, "tv", d1, d1.plusDays(9))),
        )
        val s = UsageAggregation.summarize(slices, d1, d1.plusDays(10))
        assertEquals(6.0, s.hours, 1e-9) // นับเฉพาะรายการหลังสุด
    }

    @Test fun phoneAndTv_areSummedSeparately() {
        val slices = (0L until 10L).map {
            val d = d1.plusDays(it)
            UsageSlice(1.0, UsageSource.AUTO_ANDROID, d, d, Completeness.COMPLETE, UsageAggregation.autoKey(1, d))
        } + UsageSlice(4.0, UsageSource.MANUAL_OTHER_DEVICE, d1, d1.plusDays(9), Completeness.ESTIMATED,
            UsageAggregation.manualKey(1, "tv", d1, d1.plusDays(9)))
        val s = UsageAggregation.summarize(slices, d1, d1.plusDays(10))
        assertEquals(10.0, s.autoHours, 1e-9)
        assertEquals(4.0, s.manualHours, 1e-9)
        assertEquals(14.0, s.hours, 1e-9)
        assertTrue(s.fullyCovered)
        assertTrue(s.hasEstimated)
    }

    @Test fun manualEntryCrossingPeriod_isProrated() {
        // 10 ชม. ครอบ 10 วัน แต่ช่วงประเมินทับเพียง 5 วัน → 5 ชม.
        val slice = UsageSlice(10.0, UsageSource.MANUAL_OTHER_DEVICE, d1, d1.plusDays(9), Completeness.COMPLETE, "k")
        val s = UsageAggregation.summarize(listOf(slice), d1, d1.plusDays(5))
        assertEquals(5.0, s.hours, 1e-9)
        assertEquals(5, s.coveredDays)
    }

    // ---------- whitelist ----------

    @Test fun foregroundTime_ignoresAppsOutsideWhitelist() {
        val events = listOf(
            ForegroundEvent("com.netflix.mediaclient", true, 1_000),
            ForegroundEvent("com.other.app", true, 1_500),
            ForegroundEvent("com.other.app", false, 9_000),
            ForegroundEvent("com.netflix.mediaclient", false, 4_000),
        )
        val r = ForegroundTime.compute(events, setOf("com.netflix.mediaclient"), 0, 10_000)
        assertEquals(setOf("com.netflix.mediaclient"), r.keys)
        assertEquals(3_000L, r["com.netflix.mediaclient"])
    }

    @Test fun foregroundTime_handlesSessionsCrossingRangeEdges() {
        val pkg = "p"
        val events = listOf(
            ForegroundEvent(pkg, false, 2_000), // เปิดค้างมาก่อนช่วง
            ForegroundEvent(pkg, true, 5_000),  // เปิดค้างจนจบช่วง
        )
        val r = ForegroundTime.compute(events, setOf(pkg), 1_000, 8_000)
        assertEquals((2_000L - 1_000) + (8_000 - 5_000), r[pkg])
    }

    // ---------- วันแจ้งเตือน ----------

    @Test fun surveyOpens3DaysBeforeRenewal() {
        val renewal = LocalDate.of(2026, 12, 1)
        assertEquals(LocalDate.of(2026, 11, 28), Schedule.evaluationPoint(renewal))
        assertFalse(Schedule.isSurveyOpen(LocalDate.of(2026, 11, 27), renewal))
        assertTrue(Schedule.isSurveyOpen(LocalDate.of(2026, 11, 28), renewal))
        assertTrue(Schedule.isSurveyOpen(renewal, renewal))
        assertFalse(Schedule.isSurveyOpen(renewal.plusDays(1), renewal))
    }

    @Test fun followUpWindowIs7DaysAfterRenewal() {
        val renewal = LocalDate.of(2026, 12, 1)
        assertEquals(LocalDate.of(2026, 12, 8), Schedule.followUpDeadline(renewal))
        assertFalse(Schedule.isFollowUpOpen(renewal, renewal))
        assertTrue(Schedule.isFollowUpOpen(renewal.plusDays(1), renewal))
        assertFalse(Schedule.isFollowUpLate(renewal.plusDays(7), renewal))
        assertTrue(Schedule.isFollowUpLate(renewal.plusDays(8), renewal))
    }

    @Test fun monthlyCycleDates_handleMonthEnd() {
        val start = LocalDate.of(2026, 1, 31)
        assertEquals(LocalDate.of(2026, 2, 28), Schedule.renewalDate(start))
        assertEquals(LocalDate.of(2026, 2, 27), Schedule.cycleEnd(start))
    }
}
