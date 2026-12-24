package com.example.subsscription.domain

import java.security.MessageDigest

/**
 * ชื่อชุดข้อมูลในเครื่องของผู้ใช้แต่ละคน — 1 บัญชี = 1 ฐานข้อมูล ไม่ปนกัน
 * ใช้ hash ของ uid จาก Firebase ไม่ใช้อีเมล (อีเมลไม่เก็บร่วมกับข้อมูลวิจัย ข้อ 6.5)
 */
object ProfileKey {
    /** โหมดไม่ล็อกอิน — ใช้ไฟล์และคีย์ชื่อเดิม ข้อมูลก่อนแยกบัญชีจึงยังอยู่ที่นี่ */
    const val GUEST = "guest"

    /** ล็อกอินอยู่ → ชุดของบัญชี, ไม่ล็อกอินแต่เลือกโหมดทดลอง → GUEST, นอกนั้น null */
    fun of(uid: String?, guest: Boolean): String? = when {
        uid != null -> hash(uid)
        guest -> GUEST
        else -> null
    }

    fun databaseName(key: String) = if (key == GUEST) "worth_score.db" else "worth_score_$key.db"
    fun settingName(base: String, key: String) = if (key == GUEST) base else "${base}_$key"

    private fun hash(uid: String) = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray())
        .take(12).joinToString("") { "%02x".format(it) }
}
