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
import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.domain.Completeness
import com.example.subsscription.domain.CostSource
import com.example.subsscription.domain.RenewalStatus
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.domain.Schedule
import com.example.subsscription.domain.ServiceCatalog
import com.example.subsscription.domain.ScoreOutcome
import com.example.subsscription.domain.ScoreReason
import com.example.subsscription.domain.ScoreStatus
import com.example.subsscription.domain.StudyConfig
import com.example.subsscription.domain.UsageBackfill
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
import com.example.subsscription.ui.components.NoteBox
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


/** การ์ดมาตรวัด: ซ่อนในโหมดวิจัย / ต้องตอบแบบประเมินก่อน / ไม่มีคะแนนแสดงสถานะ+เหตุผลแทนศูนย์ */
@Composable
internal fun GaugeCard(o: ScoreOutcome, mode: ResearchMode, surveyAnswered: Boolean) {
    val c = Ws.colors
    val visible = mode == ResearchMode.SHOW_SCORE && o.status == ScoreStatus.OK && surveyAnswered && o.worthScore != null
    WsBox(padding = 22.dp, spacing = 14.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (visible) {
                val v = o.worthScore!!
                BigRingGauge(v, v.score(), stringResource(R.string.gauge_label), stringResource(R.string.gauge_desc, v.score()))
                SegmentDots(v.roundToInt().coerceIn(1, 7))
                Pill(stringResource(scoreLevelLabel(v)), PillKind.ACCENT)
            } else {
                BigRingGauge(null, stringResource(R.string.gauge_none),
                    stringResource(if (mode == ResearchMode.HIDE_SCORE) R.string.gauge_label_hidden else R.string.gauge_label),
                    stringResource(R.string.score_header))
                SegmentDots(null)
                Pill(
                    when {
                        mode == ResearchMode.HIDE_SCORE -> stringResource(R.string.score_header)
                        o.status == ScoreStatus.OK -> stringResource(R.string.badge_survey)
                        else -> stringResource(o.status.label())
                    },
                    PillKind.OFF,
                )
            }
        }
        Text(
            when {
                mode == ResearchMode.HIDE_SCORE -> stringResource(R.string.score_hidden)
                o.status == ScoreStatus.OK && !surveyAnswered -> stringResource(R.string.score_answer_survey_first)
                visible -> stringResource(R.string.score_disclaimer)
                else -> reasonText(o)
            },
            style = MaterialTheme.typography.bodyMedium, color = c.muted,
        )
    }
}

@Composable
internal fun reasonText(o: ScoreOutcome): String = when (o.reason) {
    ScoreReason.BEFORE_EVALUATION_POINT -> stringResource(R.string.reason_before_eval, o.evaluationEndExclusive?.pretty().orEmpty())
    ScoreReason.USAGE_NOT_COVERED -> stringResource(R.string.reason_not_covered, o.usage?.coveredDays ?: 0, o.usage?.totalDays ?: 0)
    else -> o.reason.simpleLabel()?.let { stringResource(it) }.orEmpty()
}

/** การ์ดเหลือง: งานตามโปรโตคอล (แทนการ์ด "ถ้ายกเลิกจะประหยัด") */
@Composable
internal fun ProtocolCards(
    s: DetailState,
    cy: BillingCycleEntity,
    onSurvey: (Long) -> Unit,
    onFollowUp: (Long) -> Unit,
    onNextCycle: (Double) -> Unit,
) {
    val today = s.today
    val yearly = s.service.billingCycle == BillingPeriod.YEARLY
    when {
        !s.service.takesSurvey -> {} // นอกขอบเขตการศึกษา ไม่มีแบบประเมิน
        s.survey != null -> Pill(stringResource(R.string.detail_survey_done), PillKind.GOOD)
        Schedule.isSurveyOpen(today, cy.renewalDate) ->
            LimeCard({ onSurvey(cy.id) }, stringResource(R.string.detail_open_survey), stringResource(R.string.lime_sub_survey))
        today.isBefore(Schedule.evaluationPoint(cy.renewalDate)) ->
            // ยังกดไม่ได้ จึงไม่ใช้การ์ดเหลืองที่ดูเหมือนปุ่ม
            NoteBox(stringResource(R.string.detail_survey_not_yet, Schedule.evaluationPoint(cy.renewalDate).pretty(), cy.renewalDate.pretty()))
    }
    if (Schedule.isFollowUpOpen(today, cy.renewalDate)) {
        if (s.outcome != null) {
            Pill(stringResource(R.string.detail_followup_done, stringResource(s.outcome.status.label())), PillKind.GOOD)
        } else {
            LimeCard(
                { onFollowUp(cy.id) }, stringResource(R.string.lime_followup),
                if (Schedule.isFollowUpLate(today, cy.renewalDate)) stringResource(R.string.detail_followup_late)
                else stringResource(R.string.lime_followup_sub),
            )
        }
    }
    val continued = s.outcome?.status in setOf(RenewalStatus.RENEWED, RenewalStatus.CHANGED_PLAN)
    if (continued && (yearly || cy.cycleIndex < StudyConfig.CYCLES_PER_SERVICE)) {
        var amount by rememberSaveable(cy.id) { mutableStateOf(cy.amountPaidByUser.money().replace(",", "")) }
        WsBox {
            WsTextField(amount, { amount = it }, stringResource(R.string.detail_next_cycle_amount), number = true)
            CtaButton(stringResource(R.string.detail_next_cycle), { amount.toDoubleOrNull()?.let(onNextCycle) }, enabled = amount.toDoubleOrNull() != null)
        }
    } else if (s.outcome != null && cy.cycleIndex >= StudyConfig.CYCLES_PER_SERVICE) {
        TinyLabel(stringResource(R.string.detail_all_cycles_done))
    }
}

@Composable
internal fun UsageCard(
    s: DetailState,
    cy: BillingCycleEntity,
    onSync: () -> Unit,
    onAddManual: () -> Unit,
    onFillPhone: () -> Unit,
    onToggleNoUsage: (Boolean) -> Unit,
    onDeleteRecord: (Long) -> Unit,
) {
    val summary = s.score?.usage
    val last = minOf(s.today, cy.endDate)
    val auto = s.usage.filter { it.source == UsageSource.AUTO_ANDROID }.associateBy { it.coverageStart }
    val phone = s.usage.filter { it.source == UsageSource.MANUAL_THIS_PHONE }.associateBy { it.coverageStart }
    val fillable = UsageBackfill.missingDays(cy.startDate, cy.endDate, s.today, auto.keys)
    val missing = fillable.count { it !in phone }
    // บริการที่ไม่มีแอป Android (เช่น iCloud+) ไม่มีเวลาของมือถือนี้ให้ดึงหรือกรอก
    val noAndroidApp = ServiceCatalog.find(s.service.name, s.service.packageName)?.let { it.packageName == null } == true
    WsBox(spacing = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { CardTitle(stringResource(R.string.chart_title)) }
            Text(stringResource(R.string.hours_format, (summary?.hours ?: 0.0).hours()), color = Ws.colors.accent,
                style = MaterialTheme.typography.titleMedium)
        }
        if (!last.isBefore(cy.startDate)) {
            val days = generateSequence(cy.startDate) { it.plusDays(1) }.takeWhile { !it.isAfter(last) }.toList()
            DailyBars(days.map { (auto[it] ?: phone[it])?.hours }, stringResource(R.string.chart_title), stringResource(R.string.chart_start), stringResource(R.string.chart_today))
            TinyLabel(stringResource(R.string.chart_note))
        }
        if (summary != null) {
            Column {
                KeyValueRow(stringResource(R.string.lbl_usage_auto), stringResource(R.string.hours_format, summary.autoHours.hours()))
                if (summary.phoneManualHours > 0) KeyValueRow(stringResource(R.string.lbl_usage_phone_manual), stringResource(R.string.hours_format, summary.phoneManualHours.hours()))
                KeyValueRow(stringResource(R.string.lbl_usage_manual), stringResource(R.string.hours_format, summary.manualHours.hours()), last = true)
            }
        }
        TinyLabel(stringResource(R.string.detail_usage_note))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!noAndroidApp) GhostButton(stringResource(R.string.detail_sync), onSync, Modifier.weight(1f))
            GhostButton(stringResource(R.string.lbl_add_manual), onAddManual, Modifier.weight(1f))
        }
        if (noAndroidApp) TinyLabel(stringResource(R.string.detail_no_android_app))
        else if (fillable.isNotEmpty()) GhostButton(
            if (missing > 0) stringResource(R.string.phone_days_fill, missing) else stringResource(R.string.phone_days_edit), onFillPhone,
        )
        CheckRow(stringResource(R.string.detail_confirm_no_usage), cy.confirmedNoUsage, onToggleNoUsage)
        val manual = s.usage.filter { it.source == UsageSource.MANUAL_OTHER_DEVICE }
        if (manual.isNotEmpty()) {
            FieldLabel(stringResource(R.string.detail_records))
            manual.forEach { r -> ManualRecordRow(r, onDeleteRecord) }
        }
    }
}

@Composable
internal fun ManualRecordRow(r: UsageRecordEntity, onDelete: (Long) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(
                R.string.detail_record_line, r.deviceLabel.orEmpty(), stringResource(R.string.hours_format, r.hours.hours()),
                r.coverageStart.pretty(), r.coverageEnd.pretty(), stringResource(r.completeness.label()),
            ),
            Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Ws.colors.fg,
        )
        IconButton(onClick = { onDelete(r.id) }) { Icon(Icons.Filled.Delete, stringResource(R.string.action_delete), tint = Ws.colors.muted) }
    }
}

/** "ที่มาของคะแนน" — แสดงที่มาเสมอ ค่าโมเดลแสดงเฉพาะเมื่อเปิดดูคะแนนได้ */
@Composable
internal fun WhyCard(o: ScoreOutcome, cy: BillingCycleEntity, showModel: Boolean) {
    val evalEnd = Schedule.evaluationPoint(cy.renewalDate).minusDays(1)
    val modelRows = showModel && o.status == ScoreStatus.OK
    WsBox {
        CardTitle(stringResource(R.string.why_title))
        Column {
            KeyValueRow(stringResource(R.string.why_cost), stringResource(R.string.baht_format, cy.amountPaidByUser.money()))
            KeyValueRow(stringResource(R.string.why_hours), stringResource(R.string.hours_format, (o.hours ?: o.usage?.hours ?: 0.0).hours()))
            KeyValueRow(stringResource(R.string.why_window), "${cy.startDate.pretty()} – ${evalEnd.pretty()}")
            KeyValueRow(stringResource(R.string.lbl_renewal), cy.renewalDate.pretty())
            KeyValueRow(
                stringResource(R.string.why_coverage),
                o.usage?.let { stringResource(R.string.why_coverage_val, it.coveredDays, it.totalDays) }.orEmpty(),
                last = !modelRows && cy.source != CostSource.RECEIPT_PARSED,
            )
            if (cy.source == CostSource.RECEIPT_PARSED) KeyValueRow(stringResource(R.string.detail_cost), stringResource(R.string.detail_source_receipt), last = !modelRows)
            if (modelRows) {
                KeyValueRow(stringResource(R.string.why_raw), "%.3f".format(o.rawPrediction ?: 0.0))
                KeyValueRow(stringResource(R.string.why_model), o.modelVersion.orEmpty())
                KeyValueRow(stringResource(R.string.why_score), o.worthScore?.score().orEmpty(), bold = true, last = true)
            }
        }
        if (o.usage?.hasEstimated == true) TinyLabel(stringResource(R.string.score_estimated_note))
    }
}
