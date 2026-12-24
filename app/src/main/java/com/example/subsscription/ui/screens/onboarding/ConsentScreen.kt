package com.example.subsscription.ui.screens.onboarding

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.R
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.CheckRow
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.theme.Ws

/** ชี้แจงและขอความยินยอมเข้าร่วมวิจัย — แยกจากหน้าสิทธิ์ Usage Access */
@Composable
fun ConsentScreen(
    participantId: String,
    onBack: () -> Unit,
    onNext: () -> Unit,
    vm: OnboardingViewModel = viewModel(factory = AppViewModelFactory),
) {
    var agreed by rememberSaveable { mutableStateOf(false) }
    ScreenColumn {
        HeaderBack(stringResource(R.string.consent_title), stringResource(R.string.consent_sub), onBack)
        WsBox(padding = 22.dp, spacing = 14.dp) {
            Text(stringResource(R.string.consent_body), style = MaterialTheme.typography.bodyMedium, color = Ws.colors.fg)
            WsTextField(participantId, {}, stringResource(R.string.welcome_pid_label), leading = Icons.Filled.Person)
            CheckRow(stringResource(R.string.consent_checkbox), agreed, { agreed = it })
            CtaButton(stringResource(R.string.consent_accept), { vm.giveConsent(participantId); onNext() }, enabled = agreed && participantId.isNotBlank())
        }
    }
}
