package com.example.subsscription.ui.screens.detail

import com.example.subsscription.ui.components.ChoiceChips
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.subsscription.R
import com.example.subsscription.domain.FeatureFit
import com.example.subsscription.domain.FeatureItem
import com.example.subsscription.domain.FeatureValue
import com.example.subsscription.ui.components.CardTitle
import com.example.subsscription.ui.components.GhostButton
import com.example.subsscription.ui.components.KeyValueRow
import com.example.subsscription.ui.components.Pill
import com.example.subsscription.ui.components.PillKind
import com.example.subsscription.ui.components.TextLink
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.money
import com.example.subsscription.ui.plain
import com.example.subsscription.ui.theme.Ws

/** รายการฟีเจอร์ที่จ่ายเงินซื้อ และมูลค่าต่อเดือนที่ผู้ใช้ให้แต่ละอย่าง */
@Composable
internal fun FeatureValueCard(items: List<FeatureItem>, costPerMonth: Double, onEdit: () -> Unit) {
    WsBox(spacing = 12.dp) {
        CardTitle(stringResource(R.string.feat_title))
        if (items.isEmpty()) TinyLabel(stringResource(R.string.feat_empty))
        else {
            val total = items.sumOf { it.bahtPerMonth }
            Column {
                items.forEach {
                    if (it.uses != null) {
                        KeyValueRow(it.name, stringResource(R.string.feat_times, it.uses))
                        KeyValueRow(stringResource(R.string.feat_cost_per_use), if (it.uses > 0) stringResource(R.string.baht_format, (costPerMonth / it.uses).money()) else "—")
                        KeyValueRow(stringResource(R.string.feat_worth_per_use), it.bahtPerUse?.let { b -> stringResource(R.string.baht_format, b.money()) } ?: "—")
                    } else KeyValueRow(it.name, if (it.bahtPerMonth > 0) stringResource(R.string.baht_format, it.bahtPerMonth.money()) else stringResource(R.string.feat_unused))
                }
                KeyValueRow(stringResource(R.string.feat_total), stringResource(R.string.baht_format, total.money()), bold = true)
                KeyValueRow(stringResource(R.string.feat_cost), stringResource(R.string.baht_format, costPerMonth.money()))
                val net = total - costPerMonth
                KeyValueRow(stringResource(R.string.feat_net), (if (net > 0) "+" else "") + stringResource(R.string.baht_format, net.money()), bold = true, last = true)
            }
        }
        GhostButton(stringResource(R.string.feat_edit), onEdit)
    }
}

@Composable
internal fun FeatureValueDialog(saved: List<FeatureItem>, onDismiss: () -> Unit, onSave: (List<FeatureItem>) -> Unit) {
    val suggested = listOf(R.string.feat_sug_category, R.string.feat_sug_storage, R.string.feat_sug_theme).map { stringResource(it) }
    // เก็บเป็นชื่อสลับกับจำนวนเงิน เพื่อให้จำค่าได้ตอนหมุนจอ
    var flat by rememberSaveable {
        mutableStateOf(ArrayList(if (saved.isEmpty() || saved.any { it.uses != null }) suggested.flatMap { listOf(it, "") } else saved.flatMap { listOf(it.name, it.bahtPerMonth.plain()) }))
    }
    val counted = saved.singleOrNull()?.takeIf { it.uses != null }
    // ค่าเริ่มต้นคือนับรายการ เว้นแต่เคยให้ราคาฟีเจอร์ไว้
    var byCount by rememberSaveable { mutableStateOf(saved.isEmpty() || counted != null) }
    var count by rememberSaveable { mutableStateOf(counted?.uses?.toString().orEmpty()) }
    var perUse by rememberSaveable { mutableStateOf(counted?.bahtPerUse?.plain().orEmpty()) }
    val countName = stringResource(R.string.feat_count_name)
    val rows = flat.chunked(2).map { it[0] to it[1] }
    fun set(i: Int, v: String) { flat = ArrayList(flat).also { it[i] = v } }
    val value = if (byCount) FeatureValue.parseCount(countName, count, perUse)?.let { listOf(it) } else FeatureValue.parse(rows)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ws.colors.surface,
        title = { Text(stringResource(R.string.feat_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoiceChips(listOf(true, false), byCount, { stringResource(if (it) R.string.feat_mode_count else R.string.feat_mode_price) }, { byCount = it })
                TinyLabel(stringResource(if (byCount) R.string.feat_count_help else R.string.feat_help))
                if (byCount) {
                    WsTextField(count, { count = it }, stringResource(R.string.feat_count_label), number = true)
                    WsTextField(perUse, { perUse = it }, stringResource(R.string.feat_per_use_label), number = true)
                } else rows.forEachIndexed { i, (name, baht) ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WsTextField(name, { set(i * 2, it) }, stringResource(R.string.feat_name, i + 1))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WsTextField(baht, { set(i * 2 + 1, it) }, null, Modifier.weight(1f), hint = stringResource(R.string.feat_baht_hint), number = true)
                            IconButton(onClick = { flat = ArrayList(flat.filterIndexed { n, _ -> n / 2 != i }) }) {
                                Icon(Icons.Filled.Delete, stringResource(R.string.feat_remove, name), tint = Ws.colors.muted)
                            }
                        }
                    }
                }
                if (!byCount) TextLink(stringResource(R.string.feat_add), { flat = ArrayList(flat + listOf("", "")) })
                if (value == null && !byCount) Text(stringResource(R.string.feat_incomplete), color = Ws.colors.muted, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = { value?.let(onSave) }, enabled = value != null) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
internal fun FeatureFitPill(fit: FeatureFit) = when (fit) {
    FeatureFit.WORTH -> Pill(stringResource(R.string.feat_fit_worth), PillKind.GOOD)
    FeatureFit.ALMOST -> Pill(stringResource(R.string.feat_fit_almost), PillKind.WARN)
    FeatureFit.NOT_WORTH -> Pill(stringResource(R.string.feat_fit_not), PillKind.BAD)
}

@Composable
internal fun FeatureFitReason(v: FeatureValue) = Text(
    if (v.fit() == FeatureFit.WORTH) stringResource(R.string.feat_fit_worth_why, v.net.money())
    else stringResource(R.string.feat_fit_short_why, (-v.net).money()),
    color = Ws.colors.fg, style = MaterialTheme.typography.bodyMedium,
)
