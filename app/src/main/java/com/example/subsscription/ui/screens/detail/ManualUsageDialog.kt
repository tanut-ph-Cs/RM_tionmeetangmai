package com.example.subsscription.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.subsscription.R
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.UsageRecordEntity
import com.example.subsscription.domain.Completeness
import com.example.subsscription.domain.CostSource
import com.example.subsscription.domain.RenewalStatus
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.domain.Schedule
import com.example.subsscription.domain.ScoreOutcome
import com.example.subsscription.domain.ScoreReason
import com.example.subsscription.domain.ScoreStatus
import com.example.subsscription.domain.StudyConfig
import com.example.subsscription.domain.UsageSource
import com.example.subsscription.ui.components.BigRingGauge
import com.example.subsscription.ui.components.CardTitle
import com.example.subsscription.ui.components.CheckRow
import com.example.subsscription.ui.components.ChoiceChips
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.components.DailyBars
import com.example.subsscription.ui.components.DateField
import com.example.subsscription.ui.components.FieldLabel
import com.example.subsscription.ui.components.FloatingBarSpace
import com.example.subsscription.ui.components.GhostButton
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.KeyValueRow
import com.example.subsscription.ui.components.LimeCard
import com.example.subsscription.ui.components.Pill
import com.example.subsscription.ui.components.PillKind
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.SegmentDots
import com.example.subsscription.ui.components.StatBox
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.hours
import com.example.subsscription.ui.label
import com.example.subsscription.ui.money
import com.example.subsscription.ui.pretty
import com.example.subsscription.ui.score
import com.example.subsscription.ui.scoreLevelLabel
import com.example.subsscription.ui.simpleLabel
import com.example.subsscription.ui.theme.Ws
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt


@Composable
internal fun ManualUsageDialog(
    cy: BillingCycleEntity,
    onDismiss: () -> Unit,
    onSave: (Double, String, LocalDate, LocalDate, Completeness) -> Unit,
) {
    val devices = listOf(R.string.manual_device_tv, R.string.manual_device_pc, R.string.manual_device_tablet, R.string.manual_device_other)
    var hours by rememberSaveable { mutableStateOf("") }
    var device by rememberSaveable { mutableStateOf(devices.first()) }
    var from by rememberSaveable { mutableStateOf(cy.startDate) }
    var to by rememberSaveable { mutableStateOf(minOf(LocalDate.now(), cy.endDate)) }
    var comp by rememberSaveable { mutableStateOf(Completeness.ESTIMATED) }
    var error by remember { mutableStateOf(false) }
    val deviceText = stringResource(device)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ws.colors.surface,
        title = { Text(stringResource(R.string.manual_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                WsTextField(hours, { hours = it }, stringResource(R.string.manual_hours), number = true)
                FieldLabel(stringResource(R.string.manual_device))
                ChoiceChips(devices, device, { stringResource(it) }, { device = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateField(stringResource(R.string.manual_from), from, { from = it }, Modifier.weight(1f))
                    DateField(stringResource(R.string.manual_to), to, { to = it }, Modifier.weight(1f))
                }
                FieldLabel(stringResource(R.string.manual_completeness))
                ChoiceChips(Completeness.entries, comp, { stringResource(it.label()) }, { comp = it })
                TinyLabel(stringResource(R.string.manual_dedupe_note))
                if (error) Text(stringResource(R.string.manual_error), color = Ws.colors.bad)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val h = hours.toDoubleOrNull()
                if (h == null || h < 0 || from.isAfter(to)) error = true else onSave(h, deviceText, from, to, comp)
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
