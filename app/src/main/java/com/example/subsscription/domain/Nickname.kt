package com.example.subsscription.domain

/** ชื่อเล่นที่แสดงในแอป — ไม่เก็บรวมกับข้อมูลวิจัย (งานวิจัยใช้รหัสผู้เข้าร่วมแทนชื่อ) */
object Nickname {
    const val MAX = 20

    fun clean(raw: String): String = raw.trim().replace(Regex("\\s+"), " ").take(MAX).trim()

    /** ตัวอักษรในวงกลมเมื่อไม่มีรูป ข้ามสระหน้าของไทย เช่น "เอ" → "อ" */
    fun initial(name: String): String? {
        val t = name.trim()
        if (t.isEmpty()) return null
        val i = t.indexOfFirst { it !in "เแโใไ" }.coerceAtLeast(0)
        return String(Character.toChars(t.codePointAt(i))).uppercase()
    }
}
