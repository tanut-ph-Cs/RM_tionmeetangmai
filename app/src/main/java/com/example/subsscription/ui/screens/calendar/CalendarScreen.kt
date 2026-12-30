package com.example.subsscription.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.R
import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.domain.Schedule
import com.example.subsscription.domain.StudyConfig
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.common.catalogKey
import com.example.subsscription.ui.components.FloatingBarSpace
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.PageTitle
import com.example.subsscription.ui.components.Pill
import com.example.subsscription.ui.components.PillKind
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.SectionLabel
import com.example.subsscription.ui.components.ServiceRowCard
import com.example.subsscription.ui.components.StatBox
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.money
import com.example.subsscription.ui.theme.Ws
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val th = Locale.forLanguageTag("th-TH")

/** ปฏิทินตัดเงิน — onBack = null เมื่อเปิดเป็นแท็บหลัก (ไม่มีปุ่มย้อนกลับ) */
@Composable
fun CalendarScreen(
    onBack: (() -> Unit)?,
    onOpen: (Long) -> Unit,
    vm: CalendarViewModel = viewModel(factory = AppViewModelFactory),
) {
    val c = Ws.colors
    val services by vm.services.collectAsStateWithLifecycle()
    val cycles by vm.cycles.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    var month by rememberSaveable { mutableStateOf(YearMonth.now()) }
    var selected by rememberSaveable { mutableStateOf(today) }
    val byId = services.associateBy { it.id }

    // วันครบกำหนดของทุกรอบบิลที่บันทึก และวันเปิดแบบประเมิน (3 วันก่อน)
    val renewals = cycles.groupBy { it.renewalDate }
    val surveys = cycles.filter { byId[it.serviceId]?.billingCycle == BillingPeriod.MONTHLY }.groupBy { Schedule.evaluationPoint(it.renewalDate) }
    val next7 = cycles.filter { !it.renewalDate.isBefore(today) && !it.renewalDate.isAfter(today.plusDays(7)) }.sumOf { it.amountPaidByUser }
    val monthTotal = cycles.filter { YearMonth.from(it.renewalDate) == month }.sumOf { it.amountPaidByUser }

    ScreenColumn(bottomSpace = FloatingBarSpace) {
        val monthName = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", th))
        if (onBack != null) HeaderBack(stringResource(R.string.cal_title), monthName, onBack)
        else PageTitle(stringResource(R.string.cal_title), monthName)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatBox(stringResource(R.string.cal_next7), stringResource(R.string.baht_format, next7.money()), Modifier.weight(1f))
            StatBox(stringResource(R.string.cal_month_total), stringResource(R.string.baht_format, monthTotal.money()), Modifier.weight(1f))
        }
        WsBox(spacing = 6.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = month.minusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.cal_prev), tint = c.muted)
                }
                Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", th)), Modifier.weight(1f), textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold, color = c.fg)
                IconButton(onClick = { month = month.plusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.cal_next), tint = c.muted)
                }
            }
            // หัวสัปดาห์ (อา–ส)
            val week = listOf(DayOfWeek.SUNDAY) + DayOfWeek.entries.filter { it != DayOfWeek.SUNDAY }
            Row(Modifier.fillMaxWidth()) {
                week.forEach {
                    Text(it.getDisplayName(TextStyle.SHORT, th).trimEnd('.'), Modifier.weight(1f), textAlign = TextAlign.Center,
                        color = c.muted, style = MaterialTheme.typography.bodySmall)
                }
            }
            val first = month.atDay(1)
            val lead = first.dayOfWeek.value % 7 // อาทิตย์ = 0
            val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
            cells.chunked(7).forEach { weekCells ->
                Row(Modifier.fillMaxWidth()) {
                    weekCells.forEach { d -> DayCell(d, d == selected, d == today, d != null && renewals.containsKey(d), d != null && surveys.containsKey(d), Modifier.weight(1f)) { if (d != null) selected = d } }
                    repeat(7 - weekCells.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(c.accent))
                Text(" " + stringResource(R.string.cal_legend_renew) + "    ", color = c.muted, style = MaterialTheme.typography.bodySmall)
                Box(Modifier.size(9.dp).clip(CircleShape).background(c.warn))
                Text(" " + stringResource(R.string.cal_legend_survey), color = c.muted, style = MaterialTheme.typography.bodySmall)
            }
        }

        SectionLabel(stringResource(R.string.cal_day_header, selected.format(DateTimeFormatter.ofPattern("d MMMM", th))))
        val dayRenew = renewals[selected].orEmpty()
        val daySurvey = surveys[selected].orEmpty()
        if (dayRenew.isEmpty() && daySurvey.isEmpty()) TinyLabel(stringResource(R.string.cal_empty_day))
        dayRenew.forEach { cy ->
            val s = byId[cy.serviceId] ?: return@forEach
            ServiceRowCard(s.name, catalogKey(s.name),
                if (s.billingCycle == BillingPeriod.YEARLY) stringResource(R.string.cal_item_renew_year, cy.amountPaidByUser.money())
                else stringResource(R.string.cal_item_renew, cy.amountPaidByUser.money(), cy.cycleIndex, StudyConfig.CYCLES_PER_SERVICE),
                onClick = { onOpen(s.id) }) { Pill(stringResource(R.string.cal_legend_renew), PillKind.ACCENT) }
        }
        daySurvey.forEach { cy ->
            val s = byId[cy.serviceId] ?: return@forEach
            ServiceRowCard(s.name, catalogKey(s.name), stringResource(R.string.cal_item_survey), onClick = { onOpen(s.id) }) {
                Pill(stringResource(R.string.cal_legend_survey), PillKind.WARN)
            }
        }
    }
}
