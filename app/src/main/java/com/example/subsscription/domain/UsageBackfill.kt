package com.example.subsscription.domain

import java.time.LocalDate

/** กฎของการดึงเวลาย้อนหลังและการกรอกวันที่ขาดของมือถือเครื่องนี้ */
object UsageBackfill {
    /** ไม่มองย้อนเกินหนึ่งรอบบิลรายเดือน (ระบบเก็บเหตุการณ์จริงสั้นกว่านี้มาก) */
    const val MAX_LOOKBACK_DAYS = 31L

    /** ใช้เมื่อหาไม่ได้ว่าระบบเก็บเหตุการณ์ไว้ถึงวันไหน: เฉพาะหลังได้สิทธิ์ และไม่เกินเท่านี้ */
    const val FALLBACK_DAYS = 5L

    /**
     * วันแรกที่ดึงอัตโนมัติได้โดยเชื่อถือได้
     * [earliestEventDay] คือวันของเหตุการณ์เก่าสุดที่ระบบยังเก็บ วันนั้นอาจถูกตัดกลางวันจึงเริ่มวันถัดไป
     * วันก่อนหน้านั้นต้องถือว่า "ไม่มีข้อมูล" ห้ามบันทึกเป็นศูนย์
     * [notBefore] ใช้กับผู้ที่ถอนตัวแล้วกลับมายินยอมใหม่ — ห้ามดึงช่วงที่ถอนตัว
     */
    fun firstDay(
        cycleStart: LocalDate, today: LocalDate, grantedDay: LocalDate,
        earliestEventDay: LocalDate?, notBefore: LocalDate?,
    ): LocalDate {
        val afterGrant = maxOf(grantedDay, today.minusDays(FALLBACK_DAYS))
        val first = earliestEventDay?.let { minOf(it.plusDays(1), afterGrant) } ?: afterGrant
        return listOfNotNull(first, cycleStart, today.minusDays(MAX_LOOKBACK_DAYS), notBefore).max()
    }

    /** วันที่จบไปแล้วในรอบบิลแต่ไม่มีข้อมูลอัตโนมัติ — ผู้ใช้กรอกเองได้ (ไม่รวมวันนี้ เพราะยังใช้ไม่จบวัน) */
    fun missingDays(cycleStart: LocalDate, cycleEnd: LocalDate, today: LocalDate, autoDays: Set<LocalDate>): List<LocalDate> {
        val last = minOf(cycleEnd, today.minusDays(1))
        return generateSequence(cycleStart) { it.plusDays(1) }.takeWhile { !it.isAfter(last) }.filter { it !in autoDays }.toList()
    }

    sealed interface Entry {
        /** เว้นว่างทั้งสองช่อง = ไม่มีข้อมูล */
        data object Blank : Entry
        data object Invalid : Entry
        /** 0 = ยืนยันว่าวันนั้นไม่ได้เปิดแอป */
        data class Hours(val value: Double) : Entry
    }

    fun parse(hours: String, minutes: String): Entry {
        val hs = hours.trim()
        val ms = minutes.trim()
        if (hs.isEmpty() && ms.isEmpty()) return Entry.Blank
        val h = if (hs.isEmpty()) 0 else hs.toIntOrNull() ?: return Entry.Invalid
        val m = if (ms.isEmpty()) 0 else ms.toIntOrNull() ?: return Entry.Invalid
        if (h !in 0..24 || m !in 0..59 || h * 60 + m > 24 * 60) return Entry.Invalid
        return Entry.Hours((h * 60 + m) / 60.0)
    }
}
