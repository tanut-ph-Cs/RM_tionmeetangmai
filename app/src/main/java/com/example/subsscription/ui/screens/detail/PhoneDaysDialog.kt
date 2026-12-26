package com.example.subsscription.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.subsscription.R
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.UsageRecordEntity
import com.example.subsscription.domain.UsageBackfill
import com.example.subsscription.domain.UsageSource
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.pretty
import com.example.subsscription.ui.theme.Ws
import java.time.LocalDate
import kotlin.math.roundToInt

/** กรอกเวลาใช้งานของมือถือเครื่องนี้รายวัน เฉพาะวันที่ไม่มีข้อมูลอัตโนมัติ */
@Composable
internal fun PhoneDaysDialog(
    cy: BillingCycleEntity,
    usage: List<UsageRecordEntity>,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Map<LocalDate, Double?>) -> Unit,
) {
    // ตรึงรายการวันไว้ตอนเปิด — ถ้าดึงอัตโนมัติเสร็จระหว่างกรอก ช่องจะได้ไม่หายไปกลางคัน (ไม่นับซ้ำอยู่แล้ว)
    val days = remember(cy.id) {
        UsageBackfill.missingDays(
            cy.startDate, cy.endDate, today,
            usage.filter { it.source == UsageSource.AUTO_ANDROID }.map { it.coverageStart }.toSet(),
        )
    }
    val inputs = remember(cy.id) {
        mutableStateMapOf<LocalDate, Pair<String, String>>().apply {
            usage.filter { it.source == UsageSource.MANUAL_THIS_PHONE }.forEach {
                val total = (it.hours * 60).roundToInt()
                put(it.coverageStart, "${total / 60}" to "${total % 60}")
            }
        }
    }
    var badDay by remember { mutableStateOf<LocalDate?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ws.colors.surface,
        title = { Text(stringResource(R.string.phone_days_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                badDay?.let { Text(stringResource(R.string.phone_days_error, it.pretty()), color = Ws.colors.bad) }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TinyLabel(stringResource(R.string.phone_days_help))
                    // หัวคอลัมน์ค้างไว้ให้รู้ว่าช่องไหนชั่วโมง/นาที
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Spacer(Modifier.weight(1.2f))
                        Text(stringResource(R.string.phone_days_hours), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Ws.colors.muted)
                        Text(stringResource(R.string.phone_days_minutes), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Ws.colors.muted)
                    }
                    days.forEach { day ->
                        val (h, m) = inputs[day] ?: ("" to "")
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(day.pretty(), Modifier.weight(1.2f), style = MaterialTheme.typography.bodyMedium, color = Ws.colors.fg)
                            WsTextField(h, { inputs[day] = it to m }, null, Modifier.weight(1f), number = true)
                            WsTextField(m, { inputs[day] = h to it }, null, Modifier.weight(1f), number = true)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = days.associateWith { d -> (inputs[d] ?: ("" to "")).let { (h, m) -> UsageBackfill.parse(h, m) } }
                badDay = parsed.entries.firstOrNull { it.value == UsageBackfill.Entry.Invalid }?.key
                if (badDay == null) onSave(parsed.mapValues { (it.value as? UsageBackfill.Entry.Hours)?.value })
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
