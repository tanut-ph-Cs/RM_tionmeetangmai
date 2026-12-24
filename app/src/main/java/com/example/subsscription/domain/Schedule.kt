package com.example.subsscription.domain

import java.time.LocalDate

/** การคำนวณวันตามโปรโตคอล (ข้อ 11): ประเมิน 3 วันก่อนครบกำหนด ติดตามผลถึง 7 วันหลัง */
object Schedule {
    /** จุดประเมิน = 3 วันก่อนวันครบกำหนดต่ออายุ */
    fun evaluationPoint(renewal: LocalDate): LocalDate =
        renewal.minusDays(StudyConfig.SURVEY_DAYS_BEFORE_RENEWAL)

    fun followUpDeadline(renewal: LocalDate): LocalDate =
        renewal.plusDays(StudyConfig.FOLLOW_UP_DAYS_AFTER_RENEWAL)

    /** แบบประเมินก่อนต่ออายุเปิดตั้งแต่จุดประเมินจนถึงวันครบกำหนด */
    fun isSurveyOpen(today: LocalDate, renewal: LocalDate): Boolean =
        !today.isBefore(evaluationPoint(renewal)) && !today.isAfter(renewal)

    /** แบบติดตามผลเปิดหลังวันครบกำหนด */
    fun isFollowUpOpen(today: LocalDate, renewal: LocalDate): Boolean = today.isAfter(renewal)

    fun isFollowUpLate(today: LocalDate, renewal: LocalDate): Boolean =
        today.isAfter(followUpDeadline(renewal))

    /** รอบบิลสิ้นสุดก่อนวันต่ออายุ 1 วัน */
    fun cycleEnd(start: LocalDate, period: BillingPeriod = BillingPeriod.MONTHLY): LocalDate = renewalDate(start, period).minusDays(1)

    fun renewalDate(start: LocalDate, period: BillingPeriod = BillingPeriod.MONTHLY): LocalDate = start.plusMonths(period.months)
}
