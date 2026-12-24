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
import com.example.subsscription.domain.ServiceCategory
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


/**
 * แบบประเมินก่อนต่ออายุ (ข้อ 12) — เก็บคำตอบรายข้อ ไม่รวมคะแนน Vi ในแอป
 * (วิธีรวมคะแนนและจัดการคำตอบขาดหายต้องกำหนดก่อนเริ่มศึกษาหลัก)
 */
@Composable
fun SurveyScreen(cycleId: Long, onDone: () -> Unit, vm: SurveyViewModel = viewModel(factory = AppViewModelFactory)) {
    val data = rememberCycle(vm, cycleId)
    var q11 by rememberSaveable { mutableStateOf<Int?>(null) }
    var q12 by rememberSaveable { mutableStateOf<Int?>(null) }
    var q13 by rememberSaveable { mutableStateOf<Int?>(null) }
    var q14 by rememberSaveable { mutableStateOf<Int?>(null) }
    var wtp by rememberSaveable { mutableStateOf("") }
    var q21 by rememberSaveable { mutableStateOf<Int?>(null) }
    var q22 by rememberSaveable { mutableStateOf<Int?>(null) }
    var q23 by rememberSaveable { mutableStateOf<Int?>(null) }
    var intention by rememberSaveable { mutableStateOf<Intention?>(null) }
    var confidence by rememberSaveable { mutableStateOf<Int?>(null) }
    var reason by rememberSaveable { mutableStateOf("") }

    val low = stringResource(R.string.survey_scale_low)
    val high = stringResource(R.string.survey_scale_high)
    val missing = listOf(q11, q12, q13, q14, q21, q22, q23, intention, confidence).count { it == null } +
        (if (wtp.toDoubleOrNull() == null) 1 else 0)

    FormScaffold(stringResource(R.string.survey_title), onDone) {
        Text(stringResource(R.string.survey_intro, data?.first?.name.orEmpty()))
        WsBox {
            Text(stringResource(R.string.survey_section_value), style = MaterialTheme.typography.titleMedium)
            Likert(stringResource(R.string.survey_q1_1), q11, { q11 = it }, lowLabel = low, highLabel = high)
            Likert(stringResource(R.string.survey_q1_2), q12, { q12 = it }, lowLabel = low, highLabel = high)
            Likert(stringResource(R.string.survey_q1_3), q13, { q13 = it }, lowLabel = low, highLabel = high)
            Likert(stringResource(R.string.survey_q1_4), q14, { q14 = it }, lowLabel = low, highLabel = high)
            OutlinedTextField(
                wtp, { wtp = it }, label = { Text(stringResource(R.string.survey_q1_5)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
        }
        WsBox {
            Text(stringResource(R.string.survey_section_other), style = MaterialTheme.typography.titleMedium)
            Likert(stringResource(if ((data?.first?.category ?: ServiceCategory.VIDEO) == ServiceCategory.VIDEO) R.string.survey_q2_1 else R.string.survey_q2_1_other), q21, { q21 = it }, lowLabel = low, highLabel = high)
            Likert(stringResource(R.string.survey_q2_2), q22, { q22 = it }, lowLabel = low, highLabel = high)
            Likert(stringResource(R.string.survey_q2_3), q23, { q23 = it }, lowLabel = low, highLabel = high)
        }
        WsBox {
            Text(stringResource(R.string.survey_section_intention), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.survey_intention))
            RadioGroup(Intention.entries, intention, { stringResource(it.label()) }, { intention = it })
            Likert(stringResource(R.string.survey_confidence), confidence, { confidence = it })
            OutlinedTextField(
                reason, { reason = it }, label = { Text(stringResource(R.string.survey_reason)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (missing > 0) {
            Text(stringResource(R.string.survey_incomplete, missing), color = Ws.colors.warn)
        }
        CtaButton(
            stringResource(R.string.action_save),
            onClick = {
                vm.saveSurvey(
                    ValueSurveyEntity(
                        cycleId = cycleId, v1_1 = q11, v1_2 = q12, v1_3 = q13, v1_4 = q14,
                        wtpMax = wtp.toDoubleOrNull(), saturation = q21, satisfaction = q22,
                        alternativeAttractive = q23, intention = intention, intentionConfidence = confidence,
                        intentionReason = reason.ifBlank { null }, answeredAt = System.currentTimeMillis(),
                    ),
                    onDone,
                )
            },
        )
    }
}
