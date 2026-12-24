package com.example.subsscription.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** ชิ้นข้อมูลการใช้งาน 1 รายการ (ช่วงครอบคลุมแบบรวมวันสิ้นสุด) */
data class UsageSlice(
    val hours: Double,
    val source: UsageSource,
    val coverageStart: LocalDate,
    val coverageEnd: LocalDate,
    val completeness: Completeness,
    val dedupeKey: String,
)

data class UsageSummary(
    val hours: Double,
    val autoHours: Double,
    val manualHours: Double,
    val coveredDays: Int,
    val totalDays: Int,
    val hasPartial: Boolean,
    val hasEstimated: Boolean,
) {
    val fullyCovered: Boolean get() = totalDays > 0 && coveredDays >= totalDays
}

object UsageAggregation {

    /** กันนับซ้ำ: รายการที่ dedupeKey ซ้ำกันนับเพียงรายการหลังสุดในลิสต์ */
    fun dedupe(slices: List<UsageSlice>): List<UsageSlice> =
        slices.associateBy { it.dedupeKey }.values.toList()

    /**
     * รวมชั่วโมงในช่วง [from, toExclusive)
     * รายการที่คร่อมช่วงจะถูกเฉลี่ยตามสัดส่วนวันที่ทับกัน
     * "ไม่มีข้อมูล" ไม่ถูกนับเป็น "ไม่ได้ใช้งาน" — วันที่ไม่มีข้อมูลสะท้อนใน coveredDays
     */
    fun summarize(slices: List<UsageSlice>, from: LocalDate, toExclusive: LocalDate): UsageSummary {
        val totalDays = ChronoUnit.DAYS.between(from, toExclusive).toInt().coerceAtLeast(0)
        val covered = HashSet<LocalDate>()
        var auto = 0.0
        var manual = 0.0
        var partial = false
        var estimated = false

        for (s in dedupe(slices)) {
            val endExclusive = s.coverageEnd.plusDays(1)
            val overlapStart = maxOf(s.coverageStart, from)
            val overlapEnd = minOf(endExclusive, toExclusive)
            val overlapDays = ChronoUnit.DAYS.between(overlapStart, overlapEnd)
            if (overlapDays <= 0) continue
            val spanDays = ChronoUnit.DAYS.between(s.coverageStart, endExclusive).coerceAtLeast(1)
            val share = s.hours * overlapDays / spanDays
            if (s.source == UsageSource.AUTO_ANDROID) auto += share else manual += share
            if (s.completeness == Completeness.PARTIAL) partial = true
            if (s.completeness == Completeness.ESTIMATED) estimated = true
            var d = overlapStart
            while (d.isBefore(overlapEnd)) {
                covered += d
                d = d.plusDays(1)
            }
        }
        return UsageSummary(
            hours = auto + manual,
            autoHours = auto,
            manualHours = manual,
            coveredDays = covered.size,
            totalDays = totalDays,
            hasPartial = partial,
            hasEstimated = estimated,
        )
    }

    fun autoKey(cycleId: Long, day: LocalDate) = "AUTO|$cycleId|$day"

    fun manualKey(cycleId: Long, device: String, start: LocalDate, end: LocalDate) =
        "MANUAL|$cycleId|${device.trim().lowercase()}|$start|$end"
}
