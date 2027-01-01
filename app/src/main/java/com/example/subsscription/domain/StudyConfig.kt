package com.example.subsscription.domain

/**
 * ค่าคงที่ของโปรโตคอลวิจัย (ข้อ 11) — เป็นข้อตกลงกับอาจารย์ที่ปรึกษา ห้ามเปลี่ยนโดยไม่แจ้ง
 *
 * ENABLED_CATEGORIES: แบบ (ข) วิดีโอ + พื้นที่จัดเก็บ + AI — ผู้ใช้ตัดสินใจ 24 ธ.ค. 2569 (สรุปเค้าโครง ข้อ 2)
 * FINANCE ใช้ดูความคุ้มค่าส่วนตัวเท่านั้น ไม่อยู่ในการศึกษา
 * ถ้าต้องกลับไปแบบ (ก) ให้เหลือ VIDEO ที่นี่ที่เดียว
 */
object StudyConfig {
    val ENABLED_CATEGORIES: Set<ServiceCategory> =
        setOf(ServiceCategory.VIDEO, ServiceCategory.STORAGE, ServiceCategory.AI)
    const val SURVEY_DAYS_BEFORE_RENEWAL = 3L
    const val FOLLOW_UP_DAYS_AFTER_RENEWAL = 7L
    const val CYCLES_PER_SERVICE = 3
    const val SCORE_MIN = 1.0
    const val SCORE_MAX = 7.0
}
