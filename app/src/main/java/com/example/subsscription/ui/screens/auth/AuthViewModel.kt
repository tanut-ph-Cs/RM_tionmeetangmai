package com.example.subsscription.ui.screens.auth

import com.example.subsscription.data.AuthError
import com.example.subsscription.data.AuthResult
import com.example.subsscription.data.AuthService
import com.example.subsscription.data.SettingsStore
import com.example.subsscription.domain.AuthValidation
import com.example.subsscription.ui.common.BaseViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** ข้อความใต้ฟอร์ม: ข้อผิดพลาด หรือแจ้งว่าส่งลิงก์ตั้งรหัสใหม่แล้ว */
sealed interface AuthMessage {
    data class Error(val error: AuthError) : AuthMessage
    data object ResetSent : AuthMessage
}

/**
 * หน้าเข้าสู่ระบบ / สมัครสมาชิก (Firebase Auth อีเมล + รหัสผ่าน หรือใช้แบบไม่ล็อกอิน)
 * - ตรวจรูปแบบในเครื่องก่อนส่งเซิร์ฟเวอร์
 * - ทำได้ครั้งละ 1 คำขอ (กันกดซ้ำ) และสถานะอยู่ใน ViewModel จึงไม่หายตอนหมุนจอ
 * - ล็อกอิน/สมัครสำเร็จ: AppNav เห็นอีเมลจาก Firebase แล้วพาไปหน้าถัดไปเอง
 */
class AuthViewModel(
    private val auth: AuthService,
    private val settings: SettingsStore,
    appScope: CoroutineScope,
) : BaseViewModel(appScope) {

    /** false = ยังไม่ได้ตั้งค่า firebase.properties */
    val available: Boolean get() = auth.available

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<AuthMessage?>(null)
    val message: StateFlow<AuthMessage?> = _message.asStateFlow()

    /** ล้างข้อความเมื่อผู้ใช้แก้ช่องกรอก */
    fun clearMessage() { _message.value = null }

    fun signIn(email: String, pw: String) {
        AuthValidation.checkSignIn(email)?.let { return fail(it) }
        submit { auth.signIn(email, pw).also { if (it is AuthResult.Ok) settings.setGuest(false) } }
    }

    fun signUp(email: String, pw: String, confirm: String) {
        AuthValidation.checkSignUp(email, pw, confirm)?.let { return fail(it) }
        submit { auth.signUp(email, pw).also { if (it is AuthResult.Ok) settings.setGuest(false) } }
    }

    fun resetPassword(email: String) {
        AuthValidation.checkSignIn(email)?.let { return fail(it) }
        submit(onOk = AuthMessage.ResetSent) { auth.sendPasswordReset(email) }
    }

    fun continueAsGuest() = write { settings.setGuest(true) }

    private fun fail(issue: AuthValidation.Issue) {
        _message.value = AuthMessage.Error(
            when (issue) {
                AuthValidation.Issue.INVALID_EMAIL -> AuthError.INVALID_EMAIL
                AuthValidation.Issue.SHORT_PASSWORD -> AuthError.WEAK_PASSWORD
                AuthValidation.Issue.MISMATCH -> AuthError.PASSWORD_MISMATCH
            },
        )
    }

    private fun submit(onOk: AuthMessage? = null, call: suspend () -> AuthResult) {
        if (_busy.value) return // มีคำขอค้างอยู่ ไม่ส่งซ้ำ
        _busy.value = true
        _message.value = null
        write {
            try {
                _message.value = when (val r = call()) {
                    is AuthResult.Error -> AuthMessage.Error(r.error)
                    AuthResult.Ok -> onOk
                }
            } finally {
                _busy.value = false
            }
        }
    }
}
