package com.example.subsscription

import com.example.subsscription.domain.ReminderRules
import com.example.subsscription.domain.ReminderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderRulesTest {
    private val renewal = LocalDate.of(2026, 12, 26)
    private fun due(offset: Long, free: Boolean = false, followed: Boolean = false) =
        ReminderRules.due(renewal.plusDays(offset), renewal, free, followed)

    @Test fun soonFromThreeDaysBeforeThenPayDay() {
        assertNull(due(-4))
        assertEquals(ReminderType.PAY_SOON, due(-3))
        assertEquals(ReminderType.PAY_SOON, due(-1))
        assertEquals(ReminderType.PAY_DAY, due(0))
    }

    @Test fun followUpUntilSevenDaysOrRecorded() {
        assertEquals(ReminderType.FOLLOW_UP, due(1))
        assertEquals(ReminderType.FOLLOW_UP, due(7))
        assertNull(due(8))
        assertNull(due(1, followed = true))
    }

    @Test fun freeServicesHaveNoPaymentReminder() {
        assertNull(due(-2, free = true)); assertNull(due(0, free = true))
    }

    @Test fun nextMorning() {
        assertEquals(60, ReminderRules.minutesUntilMorning(LocalDateTime.of(2026, 12, 24, 8, 0)))
        assertEquals(24 * 60, ReminderRules.minutesUntilMorning(LocalDateTime.of(2026, 12, 24, 9, 0)))
        assertEquals(20 * 60, ReminderRules.minutesUntilMorning(LocalDateTime.of(2026, 12, 24, 13, 0)))
    }
}
