package com.example.subsscription.ui

import com.example.subsscription.data.AuthService
import com.example.subsscription.data.ProfileSession
import com.example.subsscription.data.ProfileState
import com.example.subsscription.data.SettingsStore
import com.example.subsscription.ui.common.BaseViewModel
import com.example.subsscription.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** profileKey = null คือยังไม่ล็อกอิน */
data class Session(val profileKey: String?, val onboarded: Boolean)

/**
 * สถานะระดับแอป (ผูกกับ Activity): ธีม, ล็อกอินแล้วหรือยัง, ผ่านขั้นเริ่มต้นหรือยัง
 * สถานะของแต่ละหน้าอยู่ใน ViewModel ของหน้านั้นใน ui/screens/<หน้า>/
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(
    private val settings: SettingsStore,
    private val auth: AuthService,
    profile: ProfileSession,
    appScope: CoroutineScope,
) : BaseViewModel(appScope) {

    /** null = ยังโหลดไม่เสร็จ — ผู้ใช้กับสถานะขั้นเริ่มต้นมาคู่กันเสมอ จึงไม่มีจังหวะที่ใช้ค่าของคนก่อน */
    val session: StateFlow<Session?> = profile.state.flatMapLatest { s ->
        when (s) {
            ProfileState.Loading -> flowOf(null)
            ProfileState.SignedOut -> flowOf(Session(null, false))
            is ProfileState.Active -> profile.onboarded(s.key).map { Session(s.key, it) }
        }
    }.state(null)
    val theme: StateFlow<ThemeMode> = settings.theme.state(ThemeMode.SYSTEM)

    fun signOut() = write { auth.signOut(); settings.setGuest(false) }
}
