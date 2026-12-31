package com.example.subsscription.ui.screens.emailimport

import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.R
import com.example.subsscription.data.GoogleError
import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.CheckRow
import com.example.subsscription.ui.components.ChoiceChips
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.components.DateField
import com.example.subsscription.ui.components.FieldLabel
import com.example.subsscription.ui.components.GhostButton
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.label
import com.example.subsscription.ui.plain
import com.example.subsscription.ui.theme.Ws

/** ดึงใบเสร็จจาก Gmail: เลือกแอปที่จะค้น → เลือกรายการที่จะเพิ่ม */
@Composable
fun EmailImportScreen(onBack: () -> Unit, onSaved: () -> Unit, vm: EmailImportViewModel = viewModel(factory = AppViewModelFactory)) {
    val s by vm.state.collectAsStateWithLifecycle()
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) vm.consentResult(r.data)
    }
    val chooseAccount = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.let { name ->
            vm.start(name) { consent.launch(IntentSenderRequest.Builder(it.intent.intentSender).build()) }
        }
    }

    // หน้าเลือกกับหน้าผลลัพธ์เลื่อนแยกกัน — ผลลัพธ์จึงเริ่มจากบนสุดเสมอ
    key(s.results == null) { ScreenColumn {
        HeaderBack(stringResource(R.string.email_title), stringResource(if (s.results == null) R.string.email_sub_pick else R.string.email_sub_review), onBack)
        if (s.results == null) {
            PickServices(s, vm::toggle)
            ErrorText(s.error)
            CtaButton(
                s.searching?.let { stringResource(R.string.email_searching, it) } ?: stringResource(R.string.email_search, s.picked.size),
                { chooseAccount.launch(AccountManager.newChooseAccountIntent(null, null, arrayOf("com.google"), null, null, null, null)) },
                enabled = s.searching == null && s.picked.isNotEmpty(),
            )
            TinyLabel(stringResource(R.string.email_privacy))
        } else {
            Results(s, vm::edit)
            if (s.results.orEmpty().isNotEmpty()) {
                CtaButton(stringResource(R.string.email_add, s.toAdd.size), { vm.save(onSaved) }, enabled = s.canAdd)
            }
            GhostButton(stringResource(R.string.email_again), vm::searchAgain)
        }
    } }
}

@Composable
private fun PickServices(s: EmailImportState, onToggle: (String) -> Unit) {
    WsBox(spacing = 2.dp) {
        FieldLabel(stringResource(R.string.email_pick_label))
        s.choices.forEach { c ->
            val category = stringResource(c.category.label())
            CheckRow(c.displayName, c.id in s.picked, { onToggle(c.id) }, enabled = s.searching == null,
                sub = if (c.id in s.installed) category + " · " + stringResource(R.string.pick_found) else category)
        }
        if (s.choices.isEmpty()) TinyLabel(stringResource(R.string.email_all_added))
    }
}

@Composable
private fun Results(s: EmailImportState, onEdit: (FoundItem) -> Unit) {
    val items = s.results.orEmpty()
    if (items.isEmpty()) WsBox { Text(stringResource(R.string.email_none), color = Ws.colors.fg) }
    items.forEach { i ->
        WsBox(spacing = 10.dp) {
            CheckRow(i.service.displayName, i.selected, { onEdit(i.copy(selected = it)) }, sub = stringResource(i.service.category.label()))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WsTextField(i.amount, { onEdit(i.copy(amount = it, selected = true)) }, stringResource(R.string.stat_cost) + " (฿)", Modifier.weight(1f), number = true)
                DateField(stringResource(R.string.edit_start_date), i.date, { onEdit(i.copy(date = it)) }, Modifier.weight(1f))
            }
            if (i.credited) Text(stringResource(R.string.email_credited), color = Ws.colors.warn, style = MaterialTheme.typography.bodySmall)
            ChoiceChips(BillingPeriod.entries, i.period, { stringResource(it.label()) }, { onEdit(i.copy(period = it)) })
            if (i.period == BillingPeriod.YEARLY) TinyLabel(stringResource(R.string.edit_yearly_note))
            i.foreign?.let { f ->
                Text(
                    if (i.usesEstimate) stringResource(R.string.email_estimate, f.label(), i.rate!!.rate.plain()) else stringResource(R.string.email_foreign, f.label()),
                    color = Ws.colors.warn, style = MaterialTheme.typography.bodySmall,
                )
            }
            if (i.amountValue == null && i.foreign == null) Text(
                stringResource(R.string.email_need_amount), color = Ws.colors.warn, style = MaterialTheme.typography.bodySmall)
        }
    }
    if (items.isNotEmpty()) TinyLabel(stringResource(R.string.email_review_note))
    if (s.notFound.isNotEmpty()) TinyLabel(stringResource(R.string.email_not_found, s.notFound.joinToString(", ")))
}

@Composable
private fun ErrorText(e: GoogleError?) {
    e ?: return
    Text(
        stringResource(when (e) {
            GoogleError.NOT_SET_UP -> R.string.email_err_setup
            GoogleError.DENIED -> R.string.email_err_denied
            GoogleError.NETWORK, GoogleError.NO_LIMIT -> R.string.auth_err_network
        }),
        color = Ws.colors.bad, style = MaterialTheme.typography.bodySmall,
    )
}
