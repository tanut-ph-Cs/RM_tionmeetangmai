package com.example.subsscription.ui.screens.detail

import com.example.subsscription.ui.components.PillKind
import com.example.subsscription.ui.components.Pill
import com.example.subsscription.domain.StorageFit
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.domain.BillingPeriod
import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.subsscription.R
import com.example.subsscription.data.GoogleError
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.StorageUsageEntity
import com.example.subsscription.domain.StorageSource
import com.example.subsscription.domain.StorageUsage
import com.example.subsscription.ui.components.CardTitle
import com.example.subsscription.ui.components.GhostButton
import com.example.subsscription.ui.components.KeyValueRow
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.components.asDate
import com.example.subsscription.ui.hours
import com.example.subsscription.ui.money
import com.example.subsscription.ui.theme.Ws
import java.math.RoundingMode

/** พื้นที่จัดเก็บของรอบบิลนี้ — ดึงจากบัญชี Google (เฉพาะ Google One / Drive) หรือกรอกเอง */
@Composable
internal fun StorageCard(s: DetailState, cy: BillingCycleEntity, mode: ResearchMode, vm: DetailViewModel) {
    val fetch by vm.storageFetch.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) vm.storageConsentResult(cy.id, r.data)
    }
    val chooseAccount = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.let { name ->
            vm.fetchStorage(cy.id, name) { consent.launch(IntentSenderRequest.Builder(it.intent.intentSender).build()) }
        }
    }
    val saved = s.storage
    val yearly = s.service.billingCycle == BillingPeriod.YEARLY
    // บริการที่อยู่ในการศึกษา: ไม่บอกผลสรุปก่อนตอบแบบประเมิน เพื่อไม่ชี้นำคำตอบ (กติกาเดียวกับคะแนน)
    val showFit = !s.service.inScope || (mode == ResearchMode.SHOW_SCORE && s.survey != null)
    val canFetch = StorageUsage.canFetch(s.service.packageName)

    WsBox(spacing = 12.dp) {
        CardTitle(stringResource(R.string.storage_title))
        if (saved == null) {
            TinyLabel(stringResource(if (yearly) R.string.storage_empty_yearly else R.string.storage_empty))
        } else {
            val u = saved.usage()
            val free = StorageUsage.freeGb(s.service.packageName)
            val perGb = u.bahtPerGb(cy.amountPaidByUser / s.service.billingCycle.months)
            if (showFit) {
                val fit = u.fit(free)
                Pill(
                    stringResource(when (fit) {
                        StorageFit.FREE_IS_ENOUGH -> R.string.storage_fit_free
                        StorageFit.TOO_BIG -> R.string.storage_fit_big
                        StorageFit.GOOD -> R.string.storage_fit_good
                        StorageFit.ALMOST_FULL -> R.string.storage_fit_full
                    }),
                    when (fit) {
                        StorageFit.FREE_IS_ENOUGH -> PillKind.BAD
                        StorageFit.TOO_BIG, StorageFit.ALMOST_FULL -> PillKind.WARN
                        StorageFit.GOOD -> PillKind.GOOD
                    },
                )
                Text(
                    when (fit) {
                        StorageFit.FREE_IS_ENOUGH -> stringResource(R.string.storage_fit_free_why, (free ?: 0.0).hours())
                        StorageFit.TOO_BIG -> stringResource(R.string.storage_fit_big_why)
                        StorageFit.GOOD -> stringResource(R.string.storage_fit_good_why)
                        StorageFit.ALMOST_FULL -> stringResource(R.string.storage_fit_full_why)
                    },
                    color = Ws.colors.fg, style = MaterialTheme.typography.bodyMedium,
                )
            } else TinyLabel(stringResource(if (mode == ResearchMode.HIDE_SCORE) R.string.storage_fit_hidden else R.string.storage_fit_after_survey))
            Column {
                KeyValueRow(stringResource(R.string.storage_used), stringResource(R.string.storage_used_of, u.usedGb.hours(), u.planGb.hours(), u.percent.hours()))
                if (free != null) KeyValueRow(
                    stringResource(R.string.storage_above_free, free.hours()),
                    stringResource(R.string.storage_gb, u.aboveFree(free).hours()),
                )
                KeyValueRow(stringResource(R.string.storage_per_gb), perGb?.let { stringResource(R.string.baht_format, it.money()) } ?: "—", last = true)
            }
            TinyLabel(stringResource(if (saved.source == StorageSource.GOOGLE_API) R.string.storage_from_google else R.string.storage_from_user, saved.recordedAt.asDate()))
        }
        fetch.error?.let {
            Text(
                stringResource(when (it) {
                    GoogleError.NOT_SET_UP -> R.string.storage_err_setup
                    GoogleError.DENIED -> R.string.storage_err_denied
                    GoogleError.NETWORK -> R.string.auth_err_network
                    GoogleError.NO_LIMIT -> R.string.storage_err_no_limit
                }),
                color = Ws.colors.bad, style = MaterialTheme.typography.bodySmall,
            )
        }
        if (canFetch) {
            GhostButton(
                stringResource(if (fetch.busy) R.string.storage_fetching else R.string.storage_fetch),
                { chooseAccount.launch(AccountManager.newChooseAccountIntent(null, null, arrayOf("com.google"), null, null, null, null)) },
                enabled = !fetch.busy,
            )
        }
        GhostButton(stringResource(R.string.storage_manual), { editing = true }, enabled = !fetch.busy)
        if (canFetch) TinyLabel(stringResource(R.string.storage_privacy))
    }

    if (editing) StorageDialog(saved, onDismiss = { editing = false }) { vm.saveStorage(cy.id, it); editing = false }
}

@Composable
private fun StorageDialog(saved: StorageUsageEntity?, onDismiss: () -> Unit, onSave: (StorageUsage) -> Unit) {
    var plan by rememberSaveable { mutableStateOf(saved?.planGb?.field().orEmpty()) }
    var used by rememberSaveable { mutableStateOf(saved?.usedGb?.field().orEmpty()) }
    val value = StorageUsage.parse(plan, used)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ws.colors.surface,
        title = { Text(stringResource(R.string.storage_manual)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TinyLabel(stringResource(R.string.storage_manual_help))
                WsTextField(plan, { plan = it }, stringResource(R.string.storage_plan_label), number = true)
                WsTextField(used, { used = it }, stringResource(R.string.storage_used_label), number = true)
            }
        },
        confirmButton = { TextButton(onClick = { value?.let(onSave) }, enabled = value != null) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** ค่าที่ดึงจากไบต์มีทศนิยมยาว — ในช่องกรอกแสดงแค่ 2 ตำแหน่ง */
private fun Double.field(): String =
    toBigDecimal().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
