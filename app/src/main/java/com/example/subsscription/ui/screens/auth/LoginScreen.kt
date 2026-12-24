package com.example.subsscription.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.R
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.components.PageTitle
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.TextLink
import com.example.subsscription.ui.components.WorthLogo
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.theme.Ws

/** 01: เข้าสู่ระบบด้วยอีเมล + รหัสผ่าน */
@Composable
fun LoginScreen(onSignUp: () -> Unit, vm: AuthViewModel = viewModel(factory = AppViewModelFactory)) {
    val c = Ws.colors
    var email by rememberSaveable { mutableStateOf("") }
    var pw by rememberSaveable { mutableStateOf("") }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    ScreenColumn {
        Spacer(Modifier.height(12.dp))
        WorthLogo()
        Spacer(Modifier.height(8.dp))
        PageTitle(stringResource(R.string.auth_login_title), stringResource(R.string.auth_login_sub))
        WsBox(padding = 22.dp, spacing = 14.dp) {
            WsTextField(email, { email = it.trim(); vm.clearMessage() }, stringResource(R.string.auth_email), hint = "you@example.com",
                leading = Icons.Filled.Email, email = true)
            WsTextField(pw, { pw = it; vm.clearMessage() }, stringResource(R.string.auth_password), hint = stringResource(R.string.auth_password),
                leading = Icons.Filled.Lock, password = true)
            when (val m = message) {
                is AuthMessage.Error -> Text(authErrorText(m.error), color = c.bad, style = MaterialTheme.typography.bodySmall)
                AuthMessage.ResetSent -> Text(stringResource(R.string.auth_reset_sent), color = c.good, style = MaterialTheme.typography.bodySmall)
                null -> {}
            }
            CtaButton(
                stringResource(if (busy) R.string.auth_busy else R.string.auth_login),
                { vm.signIn(email, pw) },
                enabled = vm.available && !busy && email.isNotBlank() && pw.isNotEmpty(),
            )
            TextLink(stringResource(R.string.auth_forgot), { if (vm.available && !busy) vm.resetPassword(email) },
                Modifier.align(Alignment.CenterHorizontally))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.auth_no_account), color = c.muted)
            TextLink(stringResource(R.string.auth_signup), onSignUp)
        }
        TextLink(stringResource(R.string.auth_guest), { vm.continueAsGuest() }, Modifier.align(Alignment.CenterHorizontally))
        Text(
            stringResource(if (vm.available) R.string.auth_note else R.string.auth_err_not_configured),
            Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = c.muted, style = MaterialTheme.typography.bodySmall,
        )
    }
}
