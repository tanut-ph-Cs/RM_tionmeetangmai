package com.example.subsscription.ui.screens.onboarding

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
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
import com.example.subsscription.R
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.components.PageTitle
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.TextLink
import com.example.subsscription.ui.components.WorthLogo
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.theme.Ws

/** หน้าต้อนรับ — ใส่รหัสผู้เข้าร่วม (ใช้แทนชื่อจริง ข้อ 6.5) หรือข้ามการเข้าร่วมวิจัย */
@Composable
fun WelcomeScreen(onNext: (String) -> Unit, onSkipResearch: () -> Unit) {
    var pid by rememberSaveable { mutableStateOf("") }
    val c = Ws.colors
    ScreenColumn {
        Spacer(Modifier.height(12.dp))
        WorthLogo()
        Spacer(Modifier.height(8.dp))
        PageTitle(stringResource(R.string.welcome_title), stringResource(R.string.welcome_sub))
        WsBox(padding = 22.dp, spacing = 16.dp) {
            WsTextField(pid, { pid = it.take(20).trim() }, stringResource(R.string.welcome_pid_label),
                hint = stringResource(R.string.welcome_pid_hint), leading = Icons.Filled.Person)
            CtaButton(stringResource(R.string.welcome_next), { onNext(pid) }, enabled = pid.isNotBlank())
        }
        TextLink(stringResource(R.string.welcome_no_research), onSkipResearch, Modifier.align(Alignment.CenterHorizontally))
        Text(stringResource(R.string.welcome_note), Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
            color = c.muted, style = MaterialTheme.typography.bodySmall)
    }
}
