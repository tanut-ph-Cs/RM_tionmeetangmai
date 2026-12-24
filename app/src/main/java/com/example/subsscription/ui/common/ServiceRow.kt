package com.example.subsscription.ui.common

import com.example.subsscription.data.Repository
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.ServiceEntity
import com.example.subsscription.data.db.UsageRecordEntity
import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.domain.Schedule
import com.example.subsscription.domain.ScoreOutcome
import com.example.subsscription.domain.ServiceCatalog
import com.example.subsscription.domain.UsageAggregation
import com.example.subsscription.domain.UsageSlice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** สรุปบริการ 1 รายการกับรอบบิลล่าสุด ใช้ร่วมกันหลายหน้า (ภาพรวม แจ้งเตือน บริการทั้งหมด โปรไฟล์) */
data class ServiceRow(
    val service: ServiceEntity,
    val cycle: BillingCycleEntity?,
    val surveyDue: Boolean,
    val followUpDue: Boolean,
    val surveyAnswered: Boolean,
    val score: ScoreOutcome?,
    /** ชั่วโมงที่มีข้อมูลตั้งแต่ต้นรอบถึงวันนี้ (ไม่รวมวันที่ไม่มีข้อมูล) */
    val hoursSoFar: Double,
    val daysToRenewal: Long?,
    /** สัดส่วนรอบบิลที่ผ่านไปแล้ว 0..1 */
    val cycleProgress: Float,
) {
    val isYearly get() = service.billingCycle == BillingPeriod.YEARLY
    /** ค่าใช้จ่ายเฉลี่ยต่อเดือน (รายปีหาร 12) — ใช้รวมบริการที่รอบบิลต่างกัน */
    val monthlyCost get() = (cycle?.amountPaidByUser ?: 0.0) / service.billingCycle.months
}

fun UsageRecordEntity.slice() = UsageSlice(hours, source, coverageStart, coverageEnd, completeness, dedupeKey)

/** รายการบริการเรียงตามวันครบกำหนดที่ใกล้ที่สุดก่อน */
fun Repository.serviceRows(): Flow<List<ServiceRow>> = combine(
    combine(services, cycles, allUsage) { s, c, u -> Triple(s, c, u) },
    surveys, outcomes,
) { (services, cycles, usage), surveys, outcomes ->
    val today = LocalDate.now()
    val answered = surveys.map { it.cycleId }.toSet()
    val followed = outcomes.map { it.cycleId }.toSet()
    val usageByCycle = usage.groupBy { it.cycleId }
    services.map { s ->
        val c = cycles.filter { it.serviceId == s.id }.maxByOrNull { it.cycleIndex }
        val u = c?.let { usageByCycle[it.id] }.orEmpty()
        val total = c?.let { ChronoUnit.DAYS.between(it.startDate, it.renewalDate).toFloat() } ?: 1f
        ServiceRow(
            service = s,
            cycle = c,
            surveyDue = c != null && s.billingCycle == BillingPeriod.MONTHLY && c.id !in answered && Schedule.isSurveyOpen(today, c.renewalDate),
            followUpDue = c != null && c.id !in followed && Schedule.isFollowUpOpen(today, c.renewalDate),
            surveyAnswered = c != null && c.id in answered,
            score = c?.let { evaluate(s, it, u, today) },
            hoursSoFar = c?.let {
                UsageAggregation.summarize(u.map { r -> r.slice() }, it.startDate, minOf(today, it.endDate).plusDays(1)).hours
            } ?: 0.0,
            daysToRenewal = c?.let { ChronoUnit.DAYS.between(today, it.renewalDate) },
            cycleProgress = c?.let { ChronoUnit.DAYS.between(it.startDate, today).toFloat() / total } ?: 0f,
        )
    }.sortedBy { it.daysToRenewal?.takeIf { d -> d >= 0 } ?: Long.MAX_VALUE } // ใกล้ครบกำหนดก่อน
}

/** จำนวนรายการที่ต้องทำ (แสดงบนกระดิ่ง) */
fun reminderCount(rows: List<ServiceRow>): Int =
    rows.count { it.surveyDue || it.followUpDue || (it.daysToRenewal ?: -1) in 0..7 }

/** คีย์สำหรับเลือกสีตัวอักษรย่อ: id ในแคตตาล็อก ถ้าไม่พบใช้ชื่อบริการ */
fun catalogKey(name: String): String = ServiceCatalog.all.firstOrNull { it.displayName == name }?.id ?: name
