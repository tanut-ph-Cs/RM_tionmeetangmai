package com.example.subsscription.ui.screens.detail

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
import com.example.subsscription.R
import com.example.subsscription.data.db.AiQuotaEntity
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.domain.AiFit
import com.example.subsscription.domain.AiQuota
import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.domain.UsageSource
import com.example.subsscription.ui.components.CardTitle
import com.example.subsscription.ui.components.GhostButton
import com.example.subsscription.ui.components.KeyValueRow
import com.example.subsscription.ui.components.Pill
import com.example.subsscription.ui.components.PillKind
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.components.asDate
import com.example.subsscription.ui.hours
import com.example.subsscription.ui.money
import com.example.subsscription.ui.plain
import com.example.subsscription.ui.theme.Ws

/** โควตาและจำนวนวันที่ใช้บริการ AI ของรอบบิลนี้ — ผู้ใช้กรอกเองเท่านั้น */
@Composable
internal fun AiQuotaCard(s: DetailState, cy: BillingCycleEntity, mode: ResearchMode, onEdit: () -> Unit) {
    val saved = s.aiQuota
    val yearly = s.service.billingCycle == BillingPeriod.YEARLY
    WsBox(spacing = 12.dp) {
        CardTitle(stringResource(R.string.ai_title))
        if (saved == null) {
            TinyLabel(stringResource(if (yearly) R.string.ai_empty_yearly else R.string.ai_empty))
        } else {
            val q = saved.quota()
            // รายปีแสดงผลสรุปในมาตรวัดด้านบนแล้ว
            if (!yearly) {
                if (showsVerdict(s, mode)) {
                    AiFitPill(q.fit())
                    AiFitReason(q.fit())
                } else VerdictHidden(mode)
            }
            Column {
                KeyValueRow(stringResource(R.string.ai_used), stringResource(R.string.ai_percent, q.percent.hours()))
                // วันที่เปิดแอปบนมือถือนี้ ช่วยให้เทียบกับจำนวนวันที่กรอก
                if (!yearly) KeyValueRow(
                    stringResource(R.string.ai_phone_days),
                    stringResource(R.string.ai_days, s.usage.count { it.source == UsageSource.AUTO_ANDROID && it.hours > 0 }),
                )
                KeyValueRow(stringResource(R.string.ai_active_days), q.activeDays?.let { stringResource(R.string.ai_days, it) } ?: "—")
                KeyValueRow(
                    stringResource(R.string.ai_per_day),
                    q.bahtPerDay(cy.amountPaidByUser / s.service.billingCycle.months)?.let { stringResource(R.string.baht_format, it.money()) } ?: "—",
                    last = true,
                )
            }
            TinyLabel(stringResource(R.string.storage_from_user, saved.recordedAt.asDate()))
        }
        GhostButton(stringResource(R.string.ai_manual), onEdit)
    }
}

@Composable
internal fun AiQuotaDialog(saved: AiQuotaEntity?, onDismiss: () -> Unit, onSave: (AiQuota) -> Unit) {
    var percent by rememberSaveable { mutableStateOf(saved?.percent?.plain().orEmpty()) }
    var days by rememberSaveable { mutableStateOf(saved?.activeDays?.toString().orEmpty()) }
    val value = AiQuota.parse(percent, days)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ws.colors.surface,
        title = { Text(stringResource(R.string.ai_manual)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TinyLabel(stringResource(R.string.ai_manual_help))
                WsTextField(percent, { percent = it }, stringResource(R.string.ai_percent_label), number = true)
                WsTextField(days, { days = it }, stringResource(R.string.ai_days_label), number = true)
                if (value == null && percent.isNotBlank())
                    Text(stringResource(R.string.ai_error), color = Ws.colors.bad, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = { value?.let(onSave) }, enabled = value != null) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
internal fun AiFitPill(fit: AiFit) = when (fit) {
    AiFit.LIGHT -> Pill(stringResource(R.string.ai_fit_light), PillKind.WARN)
    AiFit.GOOD -> Pill(stringResource(R.string.ai_fit_good), PillKind.GOOD)
    AiFit.NEAR_LIMIT -> Pill(stringResource(R.string.ai_fit_near), PillKind.WARN)
}

@Composable
internal fun AiFitReason(fit: AiFit) = Text(
    stringResource(when (fit) {
        AiFit.LIGHT -> R.string.ai_fit_light_why
        AiFit.GOOD -> R.string.ai_fit_good_why
        AiFit.NEAR_LIMIT -> R.string.ai_fit_near_why
    }),
    color = Ws.colors.fg, style = MaterialTheme.typography.bodyMedium,
)
