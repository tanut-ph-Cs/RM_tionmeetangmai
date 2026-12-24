package com.example.subsscription.domain

/** เหตุการณ์ที่แปลงจาก UsageEvents แล้ว (ไม่มีชื่อเรื่อง/เนื้อหา มีเพียง package และเวลา) */
data class ForegroundEvent(val packageName: String, val resumed: Boolean, val timeMillis: Long)

object ForegroundTime {
    /**
     * รวมเวลาที่แอปอยู่ foreground ในช่วง [rangeStart, rangeEnd) เฉพาะ package ใน whitelist
     * เหตุการณ์ของแอปนอก whitelist ถูกทิ้งทันที ไม่ถูกเก็บหรือคำนวณ
     */
    fun compute(
        events: List<ForegroundEvent>,
        whitelist: Set<String>,
        rangeStart: Long,
        rangeEnd: Long,
    ): Map<String, Long> {
        val total = HashMap<String, Long>()
        val openSince = HashMap<String, Long>()
        val seen = HashSet<String>()
        val relevant = events.filter { it.packageName in whitelist }.sortedBy { it.timeMillis }
        for (e in relevant) {
            val pkg = e.packageName
            if (e.resumed) {
                if (pkg !in openSince) openSince[pkg] = maxOf(e.timeMillis, rangeStart)
            } else {
                // PAUSED โดยไม่เคยเห็น RESUMED ในช่วง = เปิดค้างมาตั้งแต่ก่อนเริ่มช่วง
                val start = openSince.remove(pkg) ?: (if (pkg !in seen) rangeStart else null)
                if (start != null) {
                    val delta = (minOf(e.timeMillis, rangeEnd) - start).coerceAtLeast(0)
                    total[pkg] = (total[pkg] ?: 0L) + delta
                }
            }
            seen += pkg
        }
        for ((pkg, start) in openSince) {
            total[pkg] = (total[pkg] ?: 0L) + (rangeEnd - start).coerceAtLeast(0)
        }
        return total
    }
}
