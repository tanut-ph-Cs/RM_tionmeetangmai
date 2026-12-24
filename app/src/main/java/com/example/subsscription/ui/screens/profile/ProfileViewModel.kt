package com.example.subsscription.ui.screens.profile

import com.example.subsscription.data.AuthResult
import com.example.subsscription.data.AuthService
import com.example.subsscription.data.ProfileSession
import com.example.subsscription.data.Repository
import com.example.subsscription.data.SettingsStore
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.ParticipantEntity
import com.example.subsscription.ui.common.BaseViewModel
import com.example.subsscription.ui.common.ServiceRow
import com.example.subsscription.ui.common.serviceRows
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** ข้อมูลผู้เข้าร่วม + บัญชี: ออกจากระบบ ลบบัญชี ถอนตัว ลบข้อมูลทั้งหมด (ข้อ 6.5) */
class ProfileViewModel(
    private val repo: Repository,
    private val settings: SettingsStore,
    private val auth: AuthService,
    private val profile: ProfileSession,
    appScope: CoroutineScope,
) : BaseViewModel(appScope) {

    val participant: StateFlow<ParticipantEntity?> = repo.participant.state(null)
    val rows: StateFlow<List<ServiceRow>> = repo.serviceRows().state(emptyList())
    val cycles: StateFlow<List<BillingCycleEntity>> = repo.cycles.state(emptyList())
    /** อีเมลของบัญชีที่ล็อกอินอยู่ (null = ยังไม่ล็อกอิน / ใช้แบบไม่ล็อกอิน) */
    val email: StateFlow<String?> = auth.email.state(null)

    fun signOut() = write { auth.signOut(); settings.setGuest(false) }
    fun deleteAccount(onResult: (AuthResult) -> Unit) = write {
        val key = profile.requireKey()
        val r = auth.deleteAccount()
        if (r is AuthResult.Ok) repo.deleteProfileData(key)
        onResult(r)
    }
    fun withdraw() = write { repo.withdraw() }
    fun deleteAll(onDone: () -> Unit) = write { repo.deleteAllData(); onDone() }
}
