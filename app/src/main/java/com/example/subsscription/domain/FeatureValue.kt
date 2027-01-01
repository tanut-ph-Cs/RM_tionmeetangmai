package com.example.subsscription.domain

import kotlin.math.ceil

/**
 * ประโยชน์ 1 อย่างของแพ็ก และมูลค่าต่อเดือนที่ผู้ใช้ให้ (0 = ไม่ได้ใช้)
 * @param uses จำนวนครั้งต่อเดือน เมื่อคิดจาก จำนวนครั้ง × ราคาต่อครั้ง, null = ผู้ใช้ให้ราคาต่อเดือนเอง
 */
data class FeatureItem(val name: String, val bahtPerMonth: Double, val uses: Int? = null) {
    /** null = ไม่ได้คิดเป็นครั้ง หรือไม่ได้ใช้เลย */
    val bahtPerUse: Double? get() = if (uses != null && uses > 0) bahtPerMonth / uses else null
}

enum class FeatureFit { NOT_WORTH, ALMOST, WORTH }

/**
 * ความคุ้มค่าของแพ็กที่จ่ายเพื่อฟีเจอร์ (เช่น แอปการเงิน) = มูลค่ารวมที่ผู้ใช้ให้ ÷ ค่าใช้จ่ายต่อเดือน
 * เป็นความเห็นของผู้ใช้เอง ไม่ใช่ Worth Score จากโมเดลวิจัย
 */
data class FeatureValue(val totalPerMonth: Double, val costPerMonth: Double) {
    val net: Double get() = totalPerMonth - costPerMonth

    /** 100 = คุ้มทุนพอดี */
    val percent: Double get() = totalPerMonth / costPerMonth * 100

    fun level(): Int = ceil(percent / 100 * 7).toInt().coerceIn(0, 7)

    fun fit(): FeatureFit = when {
        totalPerMonth >= costPerMonth -> FeatureFit.WORTH
        percent >= ALMOST_PERCENT -> FeatureFit.ALMOST
        else -> FeatureFit.NOT_WORTH
    }

    companion object {
        private const val ALMOST_PERCENT = 70.0

        /** null = ยังไม่มีรายการ หรือไม่ได้จ่ายเงิน จึงไม่มีอะไรให้เทียบ */
        fun of(items: List<FeatureItem>, costPerMonth: Double): FeatureValue? =
            if (items.isEmpty() || costPerMonth <= 0) null else FeatureValue(items.sumOf { it.bahtPerMonth }, costPerMonth)

        /** คิดจากจำนวนรายการใช้จ่ายที่บันทึกต่อเดือน, null = กรอกไม่ครบหรือไม่ถูกต้อง */
        fun parseCount(name: String, count: String, bahtPerUse: String): FeatureItem? {
            val n = count.trim().replace(",", "").toIntOrNull()?.takeIf { it >= 0 } ?: return null
            val baht = number(bahtPerUse) ?: return null
            return FeatureItem(name, n * baht, n)
        }

        private fun number(s: String): Double? =
            s.trim().replace(",", "").toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }

        /** แถวที่ว่างทั้งคู่ถูกข้าม, null = มีแถวที่กรอกไม่ครบหรือไม่ถูกต้อง หรือไม่มีรายการเลย */
        fun parse(rows: List<Pair<String, String>>): List<FeatureItem>? {
            val filled = rows.filter { (n, v) -> n.isNotBlank() || v.isNotBlank() }
            if (filled.isEmpty()) return null
            return filled.map { (n, v) ->
                val baht = number(v)
                if (n.isBlank() || baht == null) return null
                FeatureItem(n.trim(), baht)
            }
        }
    }
}
