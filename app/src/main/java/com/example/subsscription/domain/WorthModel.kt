package com.example.subsscription.domain

import kotlin.math.max
import kotlin.math.min

/** ตัวแปรต้นของโมเดล: C = ค่าใช้จ่ายที่ผู้ใช้จ่ายเอง (บาท), H = ชั่วโมงใช้งานในช่วงประเมินเดียวกัน */
data class WorthFeatures(val cost: Double, val hours: Double)

/** interface เพื่อสลับสูตรได้ถ้าเลือกแบบไม่เชิงเส้น (สรุปเค้าโครง ข้อ 2, 6) */
interface WorthModel {
    val version: String
    fun predict(features: WorthFeatures): Double
}

/** V̂ = β0 + β1·C + β2·H — ค่าสัมประสิทธิ์โหลดจากไฟล์ asset ไม่ฝังในโค้ด */
class LinearWorthModel(
    override val version: String,
    private val intercept: Double,
    private val coefCost: Double,
    private val coefHours: Double,
) : WorthModel {
    override fun predict(features: WorthFeatures): Double =
        intercept + coefCost * features.cost + coefHours * features.hours
}

/** จำกัดช่วง 1–7 เป็นกติกาการแสดงผล ไม่ใช่ส่วนของ OLS */
fun clampScore(raw: Double): Double = min(StudyConfig.SCORE_MAX, max(StudyConfig.SCORE_MIN, raw))
