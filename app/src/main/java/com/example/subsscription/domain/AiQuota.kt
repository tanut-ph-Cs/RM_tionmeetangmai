package com.example.subsscription.domain

import kotlin.math.ceil

/** สรุปว่าแพ็ก AI เหมาะกับที่ใช้ไหม — เป็นกติกาง่าย ๆ ไม่ใช่ Worth Score จากโมเดลวิจัย */
enum class AiFit { LIGHT, GOOD, NEAR_LIMIT }

/**
 * การใช้โควตาของบริการ AI ที่ผู้ใช้กรอกเอง (ผู้ให้บริการไม่เปิดให้แอปอื่นดึง)
 * เป็นข้อมูลประกอบ ยังไม่เข้าสูตรคะแนน และ % เทียบข้ามผู้ให้บริการตรง ๆ ไม่ได้ เพราะโควตาไม่เท่ากัน
 * @param activeDays จำนวนวันที่ใช้ต่อเดือน รวมทุกเครื่อง, null = ไม่ได้กรอก
 */
data class AiQuota(val percent: Double, val activeDays: Int?) {

    fun fit(): AiFit = when {
        percent < LIGHT_PERCENT -> AiFit.LIGHT
        percent >= NEAR_LIMIT_PERCENT -> AiFit.NEAR_LIMIT
        else -> AiFit.GOOD
    }

    /** ระดับ 1–7 ช่อง (ใช้ไป 0 = 0 ช่อง) */
    fun level(): Int = ceil(percent / 100 * 7).toInt().coerceIn(0, 7)

    /** null = ไม่ได้กรอกวัน ไม่ได้ใช้ หรือไม่ได้จ่ายเงิน */
    fun bahtPerDay(monthlyCost: Double): Double? =
        if (activeDays != null && activeDays > 0 && monthlyCost > 0) monthlyCost / activeDays else null

    companion object {
        private const val LIGHT_PERCENT = 30.0
        private const val NEAR_LIMIT_PERCENT = 90.0
        private const val MAX_DAYS = 31

        /** null = กรอกไม่ถูกต้อง (% ต้องอยู่ 0–100, วันเว้นว่างได้) */
        fun parse(percent: String, days: String): AiQuota? {
            val p = percent.trim().removeSuffix("%").trim().toDoubleOrNull()?.takeIf { it in 0.0..100.0 } ?: return null
            if (days.isBlank()) return AiQuota(p, null)
            val d = days.trim().toIntOrNull()?.takeIf { it in 0..MAX_DAYS } ?: return null
            return AiQuota(p, d)
        }
    }
}
