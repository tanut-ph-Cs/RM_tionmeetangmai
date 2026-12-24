package com.example.subsscription.ui.screens.survey

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.subsscription.R
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.RenewalOutcomeEntity
import com.example.subsscription.data.db.ServiceEntity
import com.example.subsscription.data.db.ValueSurveyEntity
import com.example.subsscription.domain.Intention
import com.example.subsscription.domain.RenewalStatus
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.Likert
import com.example.subsscription.ui.components.RadioGroup
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.ScreenTitle
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.theme.Ws
import com.example.subsscription.ui.label
import com.example.subsscription.ui.pretty
import com.example.subsscription.ui.theme.Spacing


/** แบบติดตามผลหลังครบกำหนด (ข้อ 11) — ไม่ทราบผล = UNKNOWN ไม่ตีความเป็น 0/1 */
@Composable
fun FollowUpScreen(cycleId: Long, onDone: () -> Unit, vm: SurveyViewModel = viewModel(factory = AppViewModelFactory)) {
    val data = rememberCycle(vm, cycleId)
    var status by rememberSaveable { mutableStateOf<RenewalStatus?>(null) }
    var returned by rememberSaveable { mutableStateOf<Int?>(null) } // 0 ไม่, 1 ใช่, 2 ไม่ทราบ
    var evidence by rememberSaveable { mutableStateOf("") }

    FormScaffold(stringResource(R.string.followup_title), onDone) {
        Text(stringResource(R.string.followup_intro, data?.first?.name.orEmpty(), data?.second?.renewalDate?.pretty().orEmpty()))
        WsBox {
            Text(stringResource(R.string.followup_status), style = MaterialTheme.typography.titleMedium)
            RadioGroup(RenewalStatus.entries, status, { stringResource(it.label()) }, { status = it })
            Text(stringResource(R.string.followup_unknown_note), style = MaterialTheme.typography.bodySmall)
        }
        if (status == RenewalStatus.CHURNED) {
            WsBox {
                Text(stringResource(R.string.followup_returned))
                RadioGroup(
                    listOf(1, 0, 2), returned,
                    { stringResource(when (it) { 1 -> R.string.yes; 0 -> R.string.no; else -> R.string.unknown }) },
                    { returned = it },
                )
            }
        }
        WsBox {
            OutlinedTextField(
                evidence, { evidence = it }, label = { Text(stringResource(R.string.followup_evidence)) },
                placeholder = { Text(stringResource(R.string.followup_evidence_hint)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(stringResource(R.string.followup_privacy), style = MaterialTheme.typography.bodySmall)
        }
        CtaButton(
            stringResource(R.string.action_save),
            onClick = {
                val st = status ?: return@CtaButton
                vm.saveOutcome(
                    RenewalOutcomeEntity(
                        cycleId = cycleId, status = st,
                        returnedWithin7d = if (st == RenewalStatus.CHURNED) when (returned) { 1 -> true; 0 -> false; else -> null } else null,
                        evidenceSource = evidence.ifBlank { null }, followedUpAt = System.currentTimeMillis(),
                    ),
                    onDone,
                )
            },
            enabled = status != null,
        )
    }
}
