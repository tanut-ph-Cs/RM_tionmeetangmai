package com.example.subsscription.ui.navigation

/** เส้นทางของทุกหน้าในแอป */
internal object Routes {
    const val LOGIN = "login"
    const val SIGNUP = "signup"
    const val WELCOME = "welcome"
    const val CONSENT = "consent/{pid}"
    const val PICK = "pick"
    const val USAGE = "usage_access"
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val TREND = "trend"
    const val ADD = "add?catalog={catalog}"
    const val SETTINGS = "settings"
    const val SHARED = "shared"
    const val EDIT = "edit/{id}"
    const val DETAIL = "detail/{id}"
    const val SURVEY = "survey/{cycleId}"
    const val FOLLOWUP = "followup/{cycleId}"
    const val NOTIFS = "notifications"
    const val CALENDAR_SUB = "calendar_page"
    const val ALL = "all"
    const val SUMMARY = "summary"
    const val PROFILE = "profile"
    const val EMAIL_IMPORT = "email_import"

    fun consent(pid: String) = "consent/${android.net.Uri.encode(pid)}"
    fun add(catalog: String? = null) = if (catalog == null) "add" else "add?catalog=$catalog"
    fun edit(id: Long) = "edit/$id"
    fun detail(id: Long) = "detail/$id"
    fun survey(cycleId: Long) = "survey/$cycleId"
    fun followUp(cycleId: Long) = "followup/$cycleId"

    /** หน้าที่ไม่แสดงเมนูล่าง: เริ่มต้น/บัญชี, ตั้งค่า, โปรไฟล์, ฟอร์มแก้ไข, แบบประเมิน */
    val noBar = setOf(LOGIN, SIGNUP, WELCOME, CONSENT, PICK, USAGE, SETTINGS, PROFILE, EDIT, SHARED, SURVEY, FOLLOWUP, EMAIL_IMPORT)
}
