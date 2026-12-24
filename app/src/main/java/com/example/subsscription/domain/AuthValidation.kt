package com.example.subsscription.domain

/**
 * ตรวจข้อมูลสมัครสมาชิก/เข้าสู่ระบบในเครื่องก่อนส่งไป Firebase
 * (ลดการเรียกเซิร์ฟเวอร์ที่รู้อยู่แล้วว่าจะล้มเหลว และให้ข้อความผิดพลาดที่ตรงจุด)
 */
object AuthValidation {

    const val MIN_PASSWORD_LENGTH = 8

    enum class Issue { INVALID_EMAIL, SHORT_PASSWORD, MISMATCH }

    // รูปแบบอีเมลแบบพื้นฐาน: ส่วนหน้า @ ไม่มีช่องว่าง, โดเมนมีจุดอย่างน้อย 1 จุด, TLD อย่างน้อย 2 ตัว
    private val emailRegex = Regex("^[A-Za-z0-9._%+'-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")

    fun normalizeEmail(email: String): String = email.trim()

    fun isValidEmail(email: String): Boolean {
        val e = normalizeEmail(email)
        return e.length <= 254 && emailRegex.matches(e) && !e.contains("..")
    }

    /** ข้อผิดพลาดแรกที่พบ เรียงตามลำดับช่องบนหน้าจอ หรือ null ถ้าผ่าน */
    fun checkSignUp(email: String, password: String, confirm: String): Issue? = when {
        !isValidEmail(email) -> Issue.INVALID_EMAIL
        password.length < MIN_PASSWORD_LENGTH -> Issue.SHORT_PASSWORD
        password != confirm -> Issue.MISMATCH
        else -> null
    }

    fun checkSignIn(email: String): Issue? = if (isValidEmail(email)) null else Issue.INVALID_EMAIL
}
