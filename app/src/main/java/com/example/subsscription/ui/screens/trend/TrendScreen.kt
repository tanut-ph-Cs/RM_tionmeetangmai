package com.example.subsscription.ui.screens.trend

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.subsscription.R
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.AreaChart
import com.example.subsscription.ui.components.FloatingBarSpace
import com.example.subsscription.ui.components.NoteBox
import com.example.subsscription.ui.components.PageTitle
import com.example.subsscription.ui.components.Pill
import com.example.subsscription.ui.components.PillKind
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.SectionLabel
import com.example.subsscription.ui.components.Sparkline
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.hours
import com.example.subsscription.ui.money
import com.example.subsscription.ui.theme.Ws
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val monthFmt = DateTimeFormatter.ofPattern("MMM", Locale.forLanguageTag("th-TH"))

/**
 * แนวโน้มจากข้อมูลจริงในเครื่อง: ค่าใช้จ่ายรวมรายเดือน และชั่วโมงใช้งานต่อรอบบิล
 * ไม่แสดงคะแนนย้อนหลัง (คะแนนถูกซ่อนในโหมดวิจัย และคำนวณได้เฉพาะ ณ จุดประเมิน)
 * สีเส้นเป็นน้ำเงินสีเดียว ไม่ใช้แดงสื่อว่า "แย่ลง"
 */
@Composable
fun TrendScreen(onOpen: (Long) -> Unit, vm: TrendViewModel = viewModel(factory = AppViewModelFactory)) {
    val t by vm.trend.collectAsStateWithLifecycle()
    val c = Ws.colors
    ScreenColumn(bottomSpace = FloatingBarSpace) {
        PageTitle(stringResource(R.string.trend_title6))
        WsBox(spacing = 10.dp) {
            TinyLabel(stringResource(R.string.trend_hero_label))
            val now = t.monthTotals.lastOrNull() ?: 0.0
            val prev = t.monthTotals.getOrNull(t.monthTotals.size - 2)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.baht_format, now.money()), fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = c.fg, lineHeight = 50.sp)
                Spacer(Modifier.weight(1f))
                if (prev != null && t.months.size >= 2) {
                    val prevName = t.months[t.months.size - 2].format(monthFmt)
                    val d = now - prev
                    Pill(
                        when {
                            d > 0 -> stringResource(R.string.trend_delta_up, abs(d).money(), prevName)
                            d < 0 -> stringResource(R.string.trend_delta_down, abs(d).money(), prevName)
                            else -> stringResource(R.string.trend_delta_same, prevName)
                        },
                        PillKind.ACCENT,
                    )
                }
            }
            val mx = (t.monthTotals.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
            AreaChart(
                t.monthTotals, t.months.map { it.format(monthFmt) }, stringResource(R.string.trend_spend),
                topLabel = "฿" + mx.money(), midLabel = "฿" + (mx / 2).money(),
            )
        }
        SectionLabel(stringResource(R.string.trend_section))
        if (t.services.isEmpty()) TinyLabel(stringResource(R.string.trend_empty))
        t.services.forEach { r ->
            WsBox(onClick = { onOpen(r.service.id) }, padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.service.name, fontWeight = FontWeight.Bold, color = c.fg, fontSize = 16.sp)
                        Text(
                            stringResource(R.string.trend_row_sub2, (r.hours.firstOrNull() ?: 0.0).hours(), (r.hours.lastOrNull() ?: 0.0).hours()),
                            color = c.muted, fontSize = 13.sp,
                        )
                    }
                    Sparkline(r.hours, Modifier.width(90.dp).padding(horizontal = 10.dp))
                    val d = (r.hours.lastOrNull() ?: 0.0) - (r.hours.firstOrNull() ?: 0.0)
                    Text((if (d > 0) "+" else "") + d.hours(), fontWeight = FontWeight.Bold, color = c.accent, fontSize = 17.sp)
                }
            }
        }
        NoteBox(stringResource(R.string.home_note))
    }
}
