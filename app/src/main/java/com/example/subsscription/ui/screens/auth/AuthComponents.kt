package com.example.subsscription.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.subsscription.R
import com.example.subsscription.data.AuthError
import com.example.subsscription.ui.theme.Ws

private fun AuthError.message() = when (this) {
    AuthError.NOT_CONFIGURED -> R.string.auth_err_not_configured
    AuthError.INVALID_EMAIL -> R.string.auth_err_invalid_email
    AuthError.WEAK_PASSWORD -> R.string.auth_err_weak
    AuthError.PASSWORD_MISMATCH -> R.string.auth_err_mismatch
    AuthError.WRONG_CREDENTIALS -> R.string.auth_err_wrong
    AuthError.EMAIL_IN_USE -> R.string.auth_err_in_use
    AuthError.NETWORK -> R.string.auth_err_network
    AuthError.TOO_MANY_REQUESTS -> R.string.auth_err_too_many
    AuthError.RECENT_LOGIN -> R.string.auth_err_recent
    AuthError.UNKNOWN -> R.string.auth_err_unknown
}

/** ข้อความภาษาไทยของข้อผิดพลาดจากระบบบัญชี (ใช้ในหน้าโปรไฟล์ด้วย) */
@Composable
fun authErrorText(e: AuthError) = stringResource(e.message())

/** แถบความแข็งแรงรหัสผ่าน 4 ช่อง: ความยาว ≥8, มีตัวเลข, มีตัวพิมพ์ใหญ่/เล็กผสม, มีสัญลักษณ์ */
@Composable
internal fun StrengthBar(pw: String) {
    val c = Ws.colors
    val score = listOf(
        pw.length >= 8,
        pw.any { it.isDigit() },
        pw.any { it.isUpperCase() } && pw.any { it.isLowerCase() },
        pw.any { !it.isLetterOrDigit() },
    ).count { it }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(4) { i ->
            Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(if (i < score) c.accent else c.line))
        }
    }
}
