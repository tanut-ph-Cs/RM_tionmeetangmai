package com.example.subsscription.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * PAY_SOON  ใกล้ถึงวันจ่าย (เริ่ม 3 วันก่อน ตรงกับวันเปิดแบบประเมิน จึงรวมเป็นแจ้งเตือนเดียว)
 * PAY_DAY   วันจ่าย
 * FOLLOW_UP หลังวันจ่าย ยังไม่ได้บันทึกผล
 */
enum class ReminderType { PAY_SOON, PAY_DAY, FOLLOW_UP }

object ReminderRules {
    /** แต่ละรอบบิลมีแจ้งเตือนที่ถึงเวลาได้ครั้งละ 1 แบบ, null = ยังไม่ถึงเวลา */
    fun due(
        today: LocalDate, renewal: LocalDate, isFree: Boolean, followedUp: Boolean, period: BillingPeriod = BillingPeriod.MONTHLY,
    ): ReminderType? = when {
        Schedule.isFollowUpOpen(today, renewal) ->
            ReminderType.FOLLOW_UP.takeIf { !followedUp && !Schedule.isFollowUpLate(today, renewal) }
        isFree -> null // บริการฟรี/ทดลองไม่มียอดต้องจ่าย
        today == renewal -> ReminderType.PAY_DAY
        today.isBefore(renewal) && !today.isBefore(renewal.minusDays(soonDays(period))) -> ReminderType.PAY_SOON
        else -> null
    }

    /** รายปียอดสูงกว่า จึงเตือนล่วงหน้านานกว่า */
    fun soonDays(period: BillingPeriod): Long =
        if (period == BillingPeriod.YEARLY) 7L else StudyConfig.SURVEY_DAYS_BEFORE_RENEWAL

    /** เวลาที่ต้องรอถึง 9 โมงเช้าครั้งถัดไป */
    fun minutesUntilMorning(now: LocalDateTime): Long {
        val today9 = now.toLocalDate().atTime(9, 0)
        return ChronoUnit.MINUTES.between(now, if (now.isBefore(today9)) today9 else today9.plusDays(1))
    }
}
