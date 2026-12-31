package com.example.subsscription.domain

import kotlin.math.ceil
import kotlin.math.max

/** สรุปว่าขนาดแพ็กเหมาะกับที่ใช้ไหม — เป็นกติกาง่าย ๆ ไม่ใช่ Worth Score จากโมเดลวิจัย */
enum class StorageFit { FREE_IS_ENOUGH, TOO_BIG, GOOD, ALMOST_FULL }

/**
 * การใช้พื้นที่ของบริการจัดเก็บไฟล์ ณ เวลาที่บันทึก (GB แบบ 1024³ ไบต์ ตามที่ผู้ให้บริการใช้นับโควตา)
 * เป็นข้อมูลประกอบ ยังไม่เข้าสูตรคะแนน — Worth Score ใช้เฉพาะค่าใช้จ่ายกับชั่วโมงเหมือนเดิม
 */
data class StorageUsage(val planGb: Double, val usedGb: Double) {
    val percent: Double get() = usedGb / planGb * 100

    /** ระดับการใช้พื้นที่ 1–7 ช่อง (ใช้ไป 0 = 0 ช่อง) */
    fun level(): Int = ceil(percent / 100 * 7).toInt().coerceIn(0, 7)

    /** ส่วนที่เกินโควตาฟรี (0 = ใช้แบบฟรีก็พอ) */
    fun aboveFree(freeGb: Double): Double = max(0.0, usedGb - freeGb)

    /** null = ยังไม่ได้ใช้พื้นที่ หรือไม่ได้จ่ายเงิน จึงไม่มีความหมาย */
    fun bahtPerGb(monthlyCost: Double): Double? = if (usedGb > 0 && monthlyCost > 0) monthlyCost / usedGb else null

    /** @param freeGb null = ไม่รู้โควตาฟรี จึงดูเฉพาะสัดส่วนที่ใช้ของแพ็ก */
    fun fit(freeGb: Double?): StorageFit = when {
        freeGb != null && usedGb <= freeGb -> StorageFit.FREE_IS_ENOUGH
        percent >= ALMOST_FULL_PERCENT -> StorageFit.ALMOST_FULL
        percent < TOO_BIG_PERCENT -> StorageFit.TOO_BIG
        else -> StorageFit.GOOD
    }

    companion object {
        private const val TOO_BIG_PERCENT = 50.0
        private const val ALMOST_FULL_PERCENT = 90.0
        private const val BYTES_PER_GB = 1024.0 * 1024 * 1024

        /** โควตาฟรีของผู้ให้บริการ (GB) ต้องตรวจกับหน้าเว็บของผู้ให้บริการก่อนเก็บข้อมูลจริง */
        private val FREE_GB = mapOf("gdrive" to 15.0, "onedrive" to 5.0, "m365" to 5.0)

        fun freeGb(packageName: String?): Double? =
            ServiceCatalog.all.firstOrNull { it.packageName == packageName }?.let { FREE_GB[it.id] }

        /** บริการที่ดึงตัวเลขอัตโนมัติได้ */
        fun canFetch(packageName: String?): Boolean =
            ServiceCatalog.all.firstOrNull { it.packageName == packageName }?.id == "gdrive"

        fun fromBytes(limit: Long, usage: Long): StorageUsage? =
            if (limit > 0 && usage >= 0) StorageUsage(limit / BYTES_PER_GB, usage / BYTES_PER_GB) else null

        /** null = กรอกไม่ครบหรือไม่ถูกต้อง (ใช้เกินขนาดแพ็กได้ เพราะผู้ให้บริการยอมให้เกินชั่วคราว) */
        fun parse(plan: String, used: String): StorageUsage? {
            val p = number(plan)?.takeIf { it > 0 } ?: return null
            val u = number(used) ?: return null
            return StorageUsage(p, u)
        }

        private fun number(s: String): Double? =
            s.trim().replace(",", "").toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
    }
}
