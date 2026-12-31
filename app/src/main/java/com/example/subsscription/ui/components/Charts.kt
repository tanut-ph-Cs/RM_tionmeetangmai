package com.example.subsscription.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.subsscription.ui.theme.NumberFont
import com.example.subsscription.ui.theme.Ws

/**
 * วงแหวนเล็กท้ายรายการ: fraction 0..1, ข้อความกลางวง
 * ใช้สีน้ำเงินสีเดียว ไม่ใช้แดง/เขียวสื่อว่า "ควรยกเลิก/คุ้มค่า"
 */
@Composable
fun RingBadge(fraction: Float, text: String, description: String, size: Dp = 52.dp, sub: String? = null) {
    val c = Ws.colors
    Box(Modifier.size(size).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 5.dp.toPx()
            val inset = sw / 2
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            drawArc(c.surface2, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(sw))
            drawArc(c.accent, -90f, 360f * fraction.coerceIn(0f, 1f), false, Offset(inset, inset), arcSize,
                style = Stroke(sw, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, fontFamily = NumberFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.fg, lineHeight = 15.sp)
            if (sub != null) Text(sub, fontSize = 9.sp, color = c.muted, lineHeight = 10.sp)
        }
    }
}

/** มาตรวัดวงแหวนใหญ่ (ค่าเริ่มต้นเป็นสเกล 1–7) value = null → วาดเฉพาะราง */
@Composable
fun BigRingGauge(value: Double?, centerText: String, label: String, description: String, min: Double = 1.0, max: Double = 7.0, unit: String = "/7") {
    val c = Ws.colors
    Box(
        Modifier.widthIn(max = 230.dp).fillMaxWidth().aspectRatio(1f).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val outer = size.minDimension / 2
            drawCircle(c.accent.copy(alpha = .45f), outer - 2.dp.toPx(),
                style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 9f))))
            val sw = outer * .17f
            val r = outer * .82f
            val tl = Offset(center.x - r, center.y - r)
            drawCircle(c.surface2, r, style = Stroke(sw))
            if (value != null) {
                val frac = ((value - min) / (max - min)).coerceIn(0.0, 1.0).toFloat()
                drawArc(c.accent, -90f, 360f * frac.coerceAtLeast(.02f), false, tl, Size(r * 2, r * 2),
                    style = Stroke(sw, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(centerText, fontFamily = NumberFont, fontSize = 60.sp, fontWeight = FontWeight.ExtraBold, color = c.fg, lineHeight = 62.sp)
                if (value != null) Text(unit, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.muted, modifier = Modifier.padding(bottom = 10.dp))
            }
            Text(label, style = MaterialTheme.typography.bodySmall, color = c.muted, textAlign = TextAlign.Center)
        }
    }
}

/** ตัวบอกระดับ 7 ช่อง (ช่องที่ตรงกับคะแนนเป็นสีทึบ) */
@Composable
fun SegmentDots(filled: Int?, total: Int = 7) {
    val c = Ws.colors
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { i ->
            Box(
                Modifier.width(26.dp).height(7.dp).clip(RoundedCornerShape(4.dp))
                    .background(if (filled != null && i < filled) c.accent else c.surface2),
            )
        }
    }
}

/** แถบสองสี (สัดส่วน a : b) */
@Composable
fun SplitBar(a: Double, b: Double, colorA: Color, colorB: Color) {
    val total = (a + b).takeIf { it > 0 } ?: 1.0
    val fa = (a / total).toFloat()
    Row(Modifier.fillMaxWidth().height(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (fa > 0f) Box(Modifier.weight(fa).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(colorA))
        if (fa < 1f) Box(Modifier.weight(1f - fa).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(colorB))
    }
}

/** แท่งเวลาใช้งานรายวัน — null = ไม่มีข้อมูลวันนั้น (จุดจาง ไม่ใช่ศูนย์) */
@Composable
fun DailyBars(values: List<Double?>, description: String, startLabel: String, endLabel: String) {
    val c = Ws.colors
    Column(Modifier.semantics { contentDescription = description }) {
        Canvas(Modifier.fillMaxWidth().height(80.dp)) {
            if (values.isEmpty()) return@Canvas
            val mx = (values.filterNotNull().maxOrNull() ?: 0.0).coerceAtLeast(0.5)
            val bw = size.width / values.size
            values.forEachIndexed { i, v ->
                val x = i * bw + 1.5.dp.toPx()
                val w = (bw - 3.dp.toPx()).coerceAtLeast(1f)
                if (v == null) {
                    drawCircle(c.line, radius = 1.8.dp.toPx(), center = Offset(x + w / 2, size.height - 3.dp.toPx()))
                } else {
                    val h = if (v > 0) (v / mx * size.height).toFloat().coerceAtLeast(3.dp.toPx()) else 0f
                    drawRoundRect(c.accent, Offset(x, size.height - h), Size(w, h), CornerRadius(3.dp.toPx()))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text(startLabel, Modifier.weight(1f), fontSize = 11.sp, color = c.muted)
            Text(endLabel, fontSize = 11.sp, color = c.muted)
        }
    }
}

@Composable
fun Sparkline(values: List<Double>, modifier: Modifier = Modifier, color: Color = Ws.colors.accent) {
    Canvas(modifier.height(34.dp)) {
        if (values.isEmpty()) return@Canvas
        val mx = values.max().coerceAtLeast(0.0001)
        val pad = 4.dp.toPx()
        val pts = values.mapIndexed { i, v ->
            val x = if (values.size == 1) size.width / 2 else pad + i * (size.width - 2 * pad) / (values.size - 1)
            Offset(x, (size.height - pad - (v / mx) * (size.height - 2 * pad)).toFloat())
        }
        val path = Path().apply { pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        drawPath(path, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** กราฟเส้นพื้นที่ (หน้าแนวโน้ม) จุดสุดท้ายมีวงเหลือง */
@Composable
fun AreaChart(values: List<Double>, labels: List<String>, description: String, topLabel: String, midLabel: String) {
    val c = Ws.colors
    Column(Modifier.semantics { contentDescription = description }) {
        Box(Modifier.fillMaxWidth().height(170.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val top = 12.dp.toPx(); val bottom = 4.dp.toPx(); val padX = 14.dp.toPx()
                val h = size.height - top - bottom
                drawLine(c.line, Offset(0f, top), Offset(size.width, top), 1.dp.toPx())
                drawLine(c.line, Offset(0f, top + h / 2), Offset(size.width, top + h / 2), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
                drawLine(c.line, Offset(0f, top + h), Offset(size.width, top + h), 1.dp.toPx())
                if (values.isEmpty()) return@Canvas
                val mx = values.max().coerceAtLeast(1.0)
                val pts = values.mapIndexed { i, v ->
                    val x = if (values.size == 1) size.width / 2 else padX + i * (size.width - 2 * padX) / (values.size - 1)
                    Offset(x, top + h * (1 - (v / mx)).toFloat())
                }
                val area = Path().apply {
                    moveTo(pts.first().x, top + h)
                    pts.forEach { lineTo(it.x, it.y) }
                    lineTo(pts.last().x, top + h); close()
                }
                drawPath(area, c.accent.copy(alpha = .12f))
                val line = Path().apply { pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
                drawPath(line, c.accent, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(c.surface, 6.dp.toPx(), pts.first()); drawCircle(c.accent, 6.dp.toPx(), pts.first(), style = Stroke(3.dp.toPx()))
                drawCircle(c.lime, 13.dp.toPx(), pts.last()); drawCircle(c.accent, 7.dp.toPx(), pts.last())
            }
            Text(topLabel, Modifier.align(Alignment.TopStart).padding(top = 0.dp), fontSize = 12.sp, color = c.muted)
            Text(midLabel, Modifier.align(Alignment.CenterStart), fontSize = 12.sp, color = c.muted)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            labels.forEachIndexed { i, l ->
                Text(l, Modifier.weight(1f), fontSize = 13.sp, textAlign = TextAlign.Center,
                    color = if (i == labels.lastIndex) c.fg else c.muted,
                    fontWeight = if (i == labels.lastIndex) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}
