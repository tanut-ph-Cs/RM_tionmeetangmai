package com.example.subsscription.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.subsscription.BuildConfig
import com.example.subsscription.domain.ProfileKey
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

/** การตั้งค่าใน DataStore — โหมดวิจัยเป็น config ไม่ฝังตายในโค้ด (ข้อ 10) */
class SettingsStore(private val context: Context) {
    private val keyResearchMode = stringPreferencesKey("research_mode")
    private val keyTheme = stringPreferencesKey("theme")
    private val keyGuest = booleanPreferencesKey("guest")

    // ค่าที่แยกตามผู้ใช้ (profile = ProfileKey) — ธีมและโหมดวิจัยเป็นค่าของเครื่อง ใช้ร่วมกัน
    private fun keyOnboarded(profile: String) = booleanPreferencesKey(ProfileKey.settingName("onboarded", profile))
    private fun keyNotified(profile: String) = stringSetPreferencesKey(ProfileKey.settingName("notified", profile))
    private fun keyPicks(profile: String) = stringSetPreferencesKey(ProfileKey.settingName("pending_picks", profile))

    private fun keyReadAlerts(profile: String) = stringSetPreferencesKey(ProfileKey.settingName("read_alerts", profile))
    private fun keyNickname(profile: String) = stringPreferencesKey(ProfileKey.settingName("nickname", profile))
    private fun keyPhotoAt(profile: String) = longPreferencesKey(ProfileKey.settingName("photo_at", profile))
    private fun keyTrackFrom(profile: String) = longPreferencesKey(ProfileKey.settingName("track_from", profile))

    private fun defaultMode() =
        runCatching { ResearchMode.valueOf(BuildConfig.DEFAULT_RESEARCH_MODE) }.getOrDefault(ResearchMode.HIDE_SCORE)

    val researchMode: Flow<ResearchMode> = context.dataStore.data.map { p ->
        p[keyResearchMode]?.let { runCatching { ResearchMode.valueOf(it) }.getOrNull() } ?: defaultMode()
    }

    val theme: Flow<ThemeMode> = context.dataStore.data.map { p ->
        p[keyTheme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM
    }

    suspend fun setTheme(mode: ThemeMode) {
        context.dataStore.edit { it[keyTheme] = mode.name }
    }

    /** บริการที่เลือกตอนเริ่มต้น แต่ยังไม่ได้กรอกค่าใช้จ่าย (id ใน ServiceCatalog) */
    fun pendingPicks(profile: String): Flow<Set<String>> = context.dataStore.data.map { it[keyPicks(profile)].orEmpty() }

    suspend fun setPendingPicks(profile: String, ids: Set<String>) {
        context.dataStore.edit { it[keyPicks(profile)] = ids }
    }

    /** ลบใน edit เดียว — กดเอาออกหลายอันติดกันเร็ว ๆ ต้องไม่เขียนทับกัน */
    suspend fun removePendingPick(profile: String, id: String) {
        context.dataStore.edit { it[keyPicks(profile)] = it[keyPicks(profile)].orEmpty() - id }
    }

    fun nickname(profile: String): Flow<String> = context.dataStore.data.map { it[keyNickname(profile)].orEmpty() }

    suspend fun setNickname(profile: String, name: String) {
        context.dataStore.edit { if (name.isEmpty()) it.remove(keyNickname(profile)) else it[keyNickname(profile)] = name }
    }

    /** เวลาที่ตั้งรูปล่าสุด (null = ไม่มีรูป) เปลี่ยนค่านี้เพื่อให้ทุกหน้าโหลดรูปใหม่ */
    fun photoAt(profile: String): Flow<Long?> = context.dataStore.data.map { it[keyPhotoAt(profile)] }

    suspend fun setPhotoAt(profile: String, millis: Long?) {
        context.dataStore.edit { if (millis == null) it.remove(keyPhotoAt(profile)) else it[keyPhotoAt(profile)] = millis }
    }

    /** แจ้งเตือนในแอปที่เปิดอ่านแล้ว — เก็บเฉพาะรายการที่ยังแสดงอยู่ จึงไม่โตไปเรื่อย ๆ */
    fun readAlerts(profile: String): Flow<Set<String>> = context.dataStore.data.map { it[keyReadAlerts(profile)].orEmpty() }

    suspend fun setReadAlerts(profile: String, keys: Set<String>) {
        context.dataStore.edit { it[keyReadAlerts(profile)] = keys }
    }

    /** เวลาที่กลับมายินยอมหลังถอนตัว — ห้ามดึงเวลาใช้งานย้อนไปก่อนหน้านี้ (null = ไม่เคยถอนตัว) */
    suspend fun trackFrom(profile: String): Long? = context.dataStore.data.first()[keyTrackFrom(profile)]

    suspend fun setTrackFrom(profile: String, millis: Long) {
        context.dataStore.edit { it[keyTrackFrom(profile)] = millis }
    }

    /** เลือก "ลองใช้ก่อนโดยไม่ล็อกอิน" */
    val guest: Flow<Boolean> = context.dataStore.data.map { it[keyGuest] ?: false }

    suspend fun setGuest(v: Boolean) {
        context.dataStore.edit { it[keyGuest] = v }
    }

    fun onboarded(profile: String): Flow<Boolean> = context.dataStore.data.map { it[keyOnboarded(profile)] ?: false }

    suspend fun setResearchMode(mode: ResearchMode) {
        context.dataStore.edit { it[keyResearchMode] = mode.name }
    }

    suspend fun setOnboarded(profile: String, done: Boolean) {
        context.dataStore.edit { it[keyOnboarded(profile)] = done }
    }

    /** กันแจ้งเตือนซ้ำ: คืน true ถ้ายังไม่เคยแจ้ง key นี้ แล้วบันทึกว่าแจ้งแล้ว */
    suspend fun markNotifiedIfNew(profile: String, key: String): Boolean {
        var isNew = false
        // เช็กและบันทึกใน edit เดียว — งาน 9 โมงกับงานตอนเปิดแอปอาจรันพร้อมกัน
        context.dataStore.edit {
            val already = it[keyNotified(profile)].orEmpty()
            isNew = key !in already
            it[keyNotified(profile)] = already + key
        }
        return isNew
    }

    /** ล้างค่าของผู้ใช้คนเดียว ไม่กระทบบัญชีอื่นในเครื่อง */
    suspend fun clearProfile(profile: String) {
        context.dataStore.edit {
            it.remove(keyOnboarded(profile)); it.remove(keyNotified(profile)); it.remove(keyPicks(profile))
            it.remove(keyTrackFrom(profile)); it.remove(keyReadAlerts(profile))
            it.remove(keyNickname(profile)); it.remove(keyPhotoAt(profile))
            if (profile == ProfileKey.GUEST) it.remove(keyGuest)
        }
    }
}
