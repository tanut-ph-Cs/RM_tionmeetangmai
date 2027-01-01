package com.example.subsscription.ui.screens.detail

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.subsscription.R
import com.example.subsscription.domain.StorageFit
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.ui.components.BigRingGauge
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.components.Pill
import com.example.subsscription.ui.components.PillKind
import com.example.subsscription.ui.components.SegmentDots
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.hours
import com.example.subsscription.ui.theme.Ws

/** ข้อความของมาตรวัดแต่ละชนิด */
internal class PlanGaugeText(
    @StringRes val label: Int, @StringRes val desc: Int, @StringRes val emptyPill: Int,
    @StringRes val emptyHelp: Int, @StringRes val action: Int, @StringRes val note: Int,
)

internal val StorageGaugeText = PlanGaugeText(
    R.string.storage_gauge_label, R.string.storage_gauge_desc, R.string.storage_gauge_empty,
    R.string.storage_empty_yearly, R.string.storage_manual, R.string.storage_gauge_note,
)
internal val AiGaugeText = PlanGaugeText(
    R.string.ai_gauge_label, R.string.ai_gauge_desc, R.string.ai_gauge_empty,
    R.string.ai_empty_yearly, R.string.ai_manual, R.string.ai_gauge_note,
)

internal val FeatureGaugeText = PlanGaugeText(
    R.string.feat_gauge_label, R.string.feat_gauge_desc, R.string.feat_gauge_empty,
    R.string.feat_empty, R.string.feat_edit, R.string.feat_gauge_note,
)

/**
 * มาตรวัดความคุ้มค่าของแพ็กที่ไม่อยู่ในการศึกษา (รายปี หรือหมวดการเงิน) จึงไม่มี Worth Score
 * หน้าตาเดียวกับ GaugeCard แต่วงแหวนคือ % ของแพ็กหรือโควตาที่ใช้ ไม่ใช่คะแนน 1–7
 */
@Composable
internal fun PlanGaugeCard(
    text: PlanGaugeText, percent: Double?, level: Int?, onEdit: () -> Unit,
    pill: @Composable () -> Unit, reason: @Composable () -> Unit,
) {
    WsBox(padding = 22.dp, spacing = 14.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val label = stringResource(text.label)
            if (percent == null) {
                BigRingGauge(null, stringResource(R.string.gauge_none), label, label)
                SegmentDots(null)
                Pill(stringResource(text.emptyPill), PillKind.OFF)
            } else {
                val whole = percent.toInt().coerceAtMost(999).toString() // ตัวเลขใหญ่กว่านี้ล้นวงแหวน
                BigRingGauge(percent, whole, label, stringResource(text.desc, whole), min = 0.0, max = 100.0, unit = "%")
                SegmentDots(level)
                pill()
            }
        }
        if (percent == null) {
            Text(stringResource(text.emptyHelp), style = MaterialTheme.typography.bodyMedium, color = Ws.colors.muted)
            CtaButton(stringResource(text.action), onEdit)
        } else {
            reason()
            TinyLabel(stringResource(text.note))
        }
    }
}

/** บริการที่อยู่ในการศึกษา: ไม่บอกผลสรุปก่อนตอบแบบประเมิน เพื่อไม่ชี้นำคำตอบ (กติกาเดียวกับคะแนน) */
internal fun showsVerdict(s: DetailState, mode: ResearchMode) =
    !s.service.inScope || (mode == ResearchMode.SHOW_SCORE && s.survey != null)

@Composable
internal fun VerdictHidden(mode: ResearchMode) =
    TinyLabel(stringResource(if (mode == ResearchMode.HIDE_SCORE) R.string.storage_fit_hidden else R.string.storage_fit_after_survey))

@Composable
internal fun FitPill(fit: StorageFit) = Pill(
    stringResource(fit.label()),
    when (fit) {
        StorageFit.FREE_IS_ENOUGH -> PillKind.BAD
        StorageFit.TOO_BIG, StorageFit.ALMOST_FULL -> PillKind.WARN
        StorageFit.GOOD -> PillKind.GOOD
    },
)

@StringRes private fun StorageFit.label() = when (this) {
    StorageFit.FREE_IS_ENOUGH -> R.string.storage_fit_free
    StorageFit.TOO_BIG -> R.string.storage_fit_big
    StorageFit.GOOD -> R.string.storage_fit_good
    StorageFit.ALMOST_FULL -> R.string.storage_fit_full
}

@Composable
internal fun FitReason(fit: StorageFit, freeGb: Double?) = Text(
    when (fit) {
        StorageFit.FREE_IS_ENOUGH -> stringResource(R.string.storage_fit_free_why, (freeGb ?: 0.0).hours())
        StorageFit.TOO_BIG -> stringResource(R.string.storage_fit_big_why)
        StorageFit.GOOD -> stringResource(R.string.storage_fit_good_why)
        StorageFit.ALMOST_FULL -> stringResource(R.string.storage_fit_full_why)
    },
    color = Ws.colors.fg, style = MaterialTheme.typography.bodyMedium,
)
