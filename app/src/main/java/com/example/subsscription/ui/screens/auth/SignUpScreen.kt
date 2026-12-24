package com.example.subsscription.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.R
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.CheckRow
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.TextLink
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.theme.Ws

/** 02: สมัครสมาชิก — ไม่ขอชื่อจริง (ใช้รหัสผู้เข้าร่วมในขั้นถัดไป) */
@Composable
fun SignUpScreen(onBack: () -> Unit, vm: AuthViewModel = viewModel(factory = AppViewModelFactory)) {
    val c = Ws.colors
    var email by rememberSaveable { mutableStateOf("") }
    var pw by rememberSaveable { mutableStateOf("") }
    var pw2 by rememberSaveable { mutableStateOf("") }
    var agree by rememberSaveable { mutableStateOf(false) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    ScreenColumn {
        HeaderBack(stringResource(R.string.auth_signup_title), stringResource(R.string.auth_signup_sub), onBack)
        WsBox(padding = 22.dp, spacing = 14.dp) {
            WsTextField(email, { email = it.trim(); vm.clearMessage() }, stringResource(R.string.auth_email), hint = "you@example.com",
                leading = Icons.Filled.Email, email = true)
            WsTextField(pw, { pw = it; vm.clearMessage() }, stringResource(R.string.auth_password_min), leading = Icons.Filled.Lock, password = true)
            StrengthBar(pw)
            WsTextField(pw2, { pw2 = it; vm.clearMessage() }, stringResource(R.string.auth_password_confirm), leading = Icons.Filled.Lock, password = true)
            CheckRow(stringResource(R.string.auth_agree), agree, { agree = it })
            (message as? AuthMessage.Error)?.let { Text(authErrorText(it.error), color = c.bad, style = MaterialTheme.typography.bodySmall) }
            CtaButton(
                stringResource(if (busy) R.string.auth_busy else R.string.auth_create),
                { vm.signUp(email, pw, pw2) },
                enabled = vm.available && !busy && agree && email.isNotBlank() && pw.isNotEmpty() && pw2.isNotEmpty(),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.auth_have_account), color = c.muted)
            TextLink(stringResource(R.string.auth_login), onBack)
        }
    }
}
