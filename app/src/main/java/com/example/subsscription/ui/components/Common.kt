package com.example.subsscription.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.subsscription.R
import com.example.subsscription.ui.pretty
import com.example.subsscription.ui.theme.Spacing
import com.example.subsscription.ui.theme.Ws
import com.example.subsscription.usage.AppIcons
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

val CardShape = RoundedCornerShape(26.dp)
val FieldShape = RoundedCornerShape(18.dp)
val PillShape = RoundedCornerShape(50)

// ---------------------------------------------------------------- โครงหน้า

/** โลโก้ WORTH (วงกลมขอบน้ำเงิน ไส้เหลือง) */
@Composable
fun WorthLogo() {
    val c = Ws.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(c.accent), contentAlignment = Alignment.Center) {
            Box(Modifier.size(13.dp).clip(CircleShape).background(c.lime))
        }
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.brand), color = c.accent, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
    }
}

@Composable
fun CircleIconButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Ws.colors
    Box(
        modifier
            .size(44.dp)
            .shadow(6.dp, CircleShape, ambientColor = c.accent.copy(alpha = .2f), spotColor = c.accent.copy(alpha = .2f))
            .clip(CircleShape)
            .background(c.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = c.fg) }
}

/** หัวหน้าแบบมีปุ่มย้อนกลับวงกลม + ชื่อหน้า + บรรทัดรอง */
@Composable
fun HeaderBack(title: String, subtitle: String? = null, onBack: () -> Unit) {
    val c = Ws.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircleIconButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.action_back), onBack)
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = c.fg)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.muted)
        }
    }
}

@Composable
fun PageTitle(title: String, subtitle: String? = null) {
    val c = Ws.colors
    Column(Modifier.padding(top = Spacing.s)) {
        Text(title, style = MaterialTheme.typography.headlineLarge, color = c.fg)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.muted)
    }
}

/** คงชื่อเดิมไว้ให้หน้าที่ยังเรียกใช้ */
@Composable
fun ScreenTitle(title: String, subtitle: String? = null) = PageTitle(title, subtitle)

// ---------------------------------------------------------------- การ์ด

/** การ์ดขาวมุมโค้งมากพร้อมเงาจาง */
@Composable
fun WsBox(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    background: Color = Ws.colors.surface,
    padding: Dp = 18.dp,
    spacing: Dp = Spacing.s,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Ws.colors
    Column(
        modifier
            .fillMaxWidth()
            .shadow(8.dp, CardShape, ambientColor = c.accent.copy(alpha = .12f), spotColor = c.accent.copy(alpha = .12f))
            .clip(CardShape)
            .background(background)
            .border(1.dp, if (c.dark) c.line else Color.White.copy(alpha = .8f), CardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/** การ์ดสีน้ำเงินพร้อมวงกลมตกแต่ง (hero) */
@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = Ws.colors
    val ring = Color.White.copy(alpha = .18f)
    Column(
        modifier
            .fillMaxWidth()
            .shadow(16.dp, CardShape, ambientColor = c.accent.copy(alpha = .35f), spotColor = c.accent.copy(alpha = .35f))
            .clip(CardShape)
            .background(Brush.linearGradient(listOf(c.accent, c.accent.copy(alpha = .92f))))
            .drawBehind {
                val r1 = size.width * .32f
                drawCircle(ring, r1, center = androidx.compose.ui.geometry.Offset(size.width * .92f, size.height * .22f), style = Stroke(1.dp.toPx()))
                drawCircle(ring, r1 * .75f, center = androidx.compose.ui.geometry.Offset(size.width * .95f, size.height * .18f), style = Stroke(1.dp.toPx()))
            }
            .padding(horizontal = 22.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

/** การ์ดสีเหลืองมะนาว (แถบเตือน/ทางลัด) */
@Composable
fun LimeCard(onClick: (() -> Unit)?, title: String, subtitle: String? = null, trailing: ImageVector? = Icons.AutoMirrored.Filled.KeyboardArrowRight) {
    val c = Ws.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(c.lime)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = c.onLime, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) Text(subtitle, color = c.onLime.copy(alpha = .85f), style = MaterialTheme.typography.bodyMedium)
        }
        if (trailing != null) Icon(trailing, null, tint = c.onLime)
    }
}

@Composable
fun StatBox(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = Ws.colors.fg) {
    WsBox(modifier, padding = 14.dp, spacing = 2.dp) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Ws.colors.muted, maxLines = 1)
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = valueColor, maxLines = 1)
    }
}

@Composable
fun QuickTile(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Ws.colors
    WsBox(modifier, onClick = onClick, padding = 14.dp, spacing = 6.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, null, tint = c.accent)
            Text(label, fontWeight = FontWeight.Bold, color = c.fg, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

// ---------------------------------------------------------------- ป้ายและตัวอักษร

private val avatarPalette = listOf(
    Color(0xFF0F1D45) to Color.White, Color(0xFF2747C8) to Color.White, Color(0xFFD9452E) to Color.White,
    Color(0xFFD9F26A) to Color(0xFF26330A), Color(0xFF9DB0DE) to Color.White,
)

/** สีไอคอนตามบริการ (ตามแบบ) — บริการอื่นเลือกจาก hash ของชื่อ */
private fun avatarColors(key: String): Pair<Color, Color> = when (key.lowercase()) {
    "netflix" -> Color(0xFF0F1D45) to Color(0xFFD9F26A)
    "disney", "disney+" -> Color(0xFF0F1D45) to Color.White
    "youtube", "youtube premium" -> Color(0xFFD9452E) to Color.White
    "prime", "prime video" -> Color(0xFF2747C8) to Color.White
    "viu" -> Color(0xFFD9F26A) to Color(0xFF26330A)
    else -> avatarPalette[(key.hashCode() and 0x7fffffff) % avatarPalette.size]
}

@Composable
fun LetterAvatar(name: String, key: String = name, size: Dp = 44.dp, dimmed: Boolean = false) {
    val context = LocalContext.current
    val icon by produceState(AppIcons.cached(key), key) { value = AppIcons.load(context, key) }
    icon?.let {
        // ชื่อบริการอยู่ข้าง ๆ เสมอ ไม่ต้องให้โปรแกรมอ่านหน้าจออ่านไอคอนซ้ำ
        Image(it.asImageBitmap(), null, Modifier.size(size).clip(RoundedCornerShape(size * .3f)), alpha = if (dimmed) .5f else 1f)
        return
    }
    val (bg, fg) = avatarColors(key)
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size * .3f))
            .background(if (dimmed) Color(0xFF9DB0DE) else bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(name.trim().take(1).uppercase(), color = fg, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * .42f).sp)
    }
}

enum class PillKind { GOOD, WARN, BAD, OFF, ACCENT, LIME }

@Composable
fun Pill(text: String, kind: PillKind, modifier: Modifier = Modifier) {
    val c = Ws.colors
    val (bg, fg) = when (kind) {
        PillKind.GOOD -> c.goodBg to c.good
        PillKind.WARN -> c.warnBg to c.warn
        PillKind.BAD -> c.badBg to c.bad
        PillKind.OFF -> c.surface2 to c.muted
        PillKind.ACCENT -> c.accentSoft to c.accent
        PillKind.LIME -> c.lime to c.onLime
    }
    Text(
        text,
        modifier.clip(PillShape).background(bg).padding(horizontal = 14.dp, vertical = 5.dp),
        color = fg, style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelLarge, color = Ws.colors.muted)
}

@Composable
fun TinyLabel(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = Ws.colors.muted)
}

@Composable
fun CardTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = Ws.colors.fg)
}

// ---------------------------------------------------------------- ปุ่ม

@Composable
fun CtaButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    val c = Ws.colors
    Row(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .then(if (enabled) Modifier.shadow(12.dp, PillShape, ambientColor = c.accent.copy(alpha = .4f), spotColor = c.accent.copy(alpha = .4f)) else Modifier)
            .clip(PillShape)
            .background(if (enabled) c.accent else c.accent.copy(alpha = .35f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = c.accentFg); Spacer(Modifier.width(8.dp)) }
        Text(text, color = c.accentFg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

/** ปุ่มขอบน้ำเงินพื้นขาว */
@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = Ws.colors.accent) {
    val c = Ws.colors
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(PillShape)
            .background(c.surface)
            .border(1.5.dp, if (enabled) color else c.line, PillShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (enabled) color else c.muted, fontWeight = FontWeight.Bold) }
}

/** ปุ่มพื้นชมพูอ่อน (ลบ) */
@Composable
fun PeachButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Ws.colors
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(PillShape)
            .background(c.badBg)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = c.bad, fontWeight = FontWeight.Bold) }
}

@Composable
fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Ws.colors.accent) {
    Text(
        text,
        modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        color = color, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
    )
}

// ---------------------------------------------------------------- ช่องกรอก

@Composable
fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = Ws.colors.muted)
}

/** ช่องกรอกมุมโค้ง ป้ายอยู่ด้านบน (ตามแบบ) */
@Composable
fun WsTextField(
    value: String,
    onChange: (String) -> Unit,
    label: String?,
    modifier: Modifier = Modifier,
    hint: String? = null,
    supporting: String? = null,
    number: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    leading: ImageVector? = null,
    dashed: Boolean = false,
    password: Boolean = false,
    email: Boolean = false,
    readOnly: Boolean = false,
) {
    val c = Ws.colors
    var show by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) FieldLabel(label)
        BasicTextField(
            value = value, onValueChange = onChange,
            singleLine = singleLine, minLines = minLines, readOnly = readOnly,
            visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.fg),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = when {
                number -> KeyboardOptions(keyboardType = KeyboardType.Decimal)
                password -> KeyboardOptions(keyboardType = KeyboardType.Password)
                email -> KeyboardOptions(keyboardType = KeyboardType.Email)
                else -> KeyboardOptions.Default
            },
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(FieldShape)
                        .background(if (dashed) Color.Transparent else if (c.dark) c.surface2 else Color.White)
                        .then(
                            if (dashed) Modifier.drawBehind {
                                drawRoundRect(
                                    c.muted.copy(alpha = .6f), cornerRadius = CornerRadius(18.dp.toPx()),
                                    style = Stroke(1.3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                                )
                            } else Modifier.border(1.dp, c.line, FieldShape),
                        )
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                ) {
                    if (leading != null) { Icon(leading, null, tint = c.muted); Spacer(Modifier.width(12.dp)) }
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty() && hint != null) Text(hint, color = c.muted, style = MaterialTheme.typography.bodyLarge)
                        inner()
                    }
                    if (password) {
                        Text(
                            stringResource(if (show) R.string.auth_hide else R.string.auth_show),
                            Modifier.clip(RoundedCornerShape(8.dp)).clickable { show = !show }.padding(start = 8.dp),
                            color = c.accent, fontWeight = FontWeight.Bold,
                        )
                    }
                }
            },
        )
        if (supporting != null) TinyLabel(supporting)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, date: LocalDate, onChange: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val c = Ws.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label)
        Text(
            date.pretty(),
            Modifier
                .fillMaxWidth()
                .clip(FieldShape)
                .background(if (c.dark) c.surface2 else Color.White)
                .border(1.dp, c.line, FieldShape)
                .clickable { open = true }
                .padding(horizontal = 18.dp, vertical = 16.dp),
            color = c.fg, style = MaterialTheme.typography.bodyLarge,
        )
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    open = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.action_cancel)) } },
        ) { DatePicker(state = state) }
    }
}

/** ชิปบอกว่าสกัดช่องไหนจากใบเสร็จได้ (เส้นประ = ยังไม่ได้, ทึบ = ได้แล้ว) */
@Composable
fun ExtractChip(text: String, found: Boolean) {
    val c = Ws.colors
    Text(
        text,
        Modifier
            .clip(PillShape)
            .background(if (found) c.lime else Color.Transparent)
            .then(
                if (found) Modifier else Modifier.drawBehind {
                    drawRoundRect(
                        c.muted.copy(alpha = .6f), cornerRadius = CornerRadius(size.height / 2),
                        style = Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))),
                    )
                },
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        color = if (found) c.onLime else c.muted, style = MaterialTheme.typography.labelMedium,
    )
}

// ---------------------------------------------------------------- ตัวเลือก

@Composable
fun CheckRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit, sub: String? = null, enabled: Boolean = true) {
    val c = Ws.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (checked) c.accent else Color.Transparent)
                .border(1.5.dp, if (checked) c.accent else c.muted, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) { if (checked) Icon(Icons.Filled.Check, null, tint = c.accentFg, modifier = Modifier.size(18.dp)) }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = c.fg)
            if (sub != null) TinyLabel(sub)
        }
    }
}

/** สวิตช์แบบรางน้ำเงิน ปุ่มเหลือง (ตามแบบ) */
@Composable
fun SwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit, sub: String? = null) {
    val c = Ws.colors
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.titleMedium, color = c.fg)
            if (sub != null) TinyLabel(sub)
        }
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier.width(56.dp).height(32.dp).clip(PillShape).background(if (checked) c.accent else c.line).padding(4.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) { Box(Modifier.size(24.dp).clip(CircleShape).background(if (checked) c.lime else Color.White)) }
    }
}

/** ปุ่มแบ่งส่วนในรางสีฟ้าอ่อน */
@Composable
fun <T> Segmented(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    val c = Ws.colors
    Row(Modifier.fillMaxWidth().clip(PillShape).background(c.surface2).padding(6.dp)) {
        options.forEach { o ->
            val on = o == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(PillShape)
                    .background(if (on) c.accent else Color.Transparent)
                    .selectable(on, role = Role.RadioButton, onClick = { onSelect(o) })
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label(o), color = if (on) c.accentFg else c.muted, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
fun <T> ChoiceChips(options: List<T>, selected: T?, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    val c = Ws.colors
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            val on = o == selected
            Text(
                label(o),
                Modifier
                    .clip(PillShape)
                    .background(if (on) c.accent else if (c.dark) c.surface2 else Color.White)
                    .border(1.dp, if (on) c.accent else c.line, PillShape)
                    .selectable(on, role = Role.RadioButton, onClick = { onSelect(o) })
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                color = if (on) c.accentFg else c.fg, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
fun <T> RadioGroup(options: List<T>, selected: T?, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    val c = Ws.colors
    Column {
        options.forEach { opt ->
            val on = opt == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .selectable(on, role = Role.RadioButton, onClick = { onSelect(opt) })
                    .padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(22.dp).clip(CircleShape).border(2.dp, if (on) c.accent else c.muted, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { if (on) Box(Modifier.size(11.dp).clip(CircleShape).background(c.accent)) }
                Text(label(opt), Modifier.padding(start = 12.dp), color = c.fg)
            }
        }
    }
}

/** สเกล 1–n แบบปุ่มวงกลม (ไม่มีค่าเริ่มต้นที่ชี้นำคำตอบ) */
@Composable
fun Likert(question: String, value: Int?, onChange: (Int) -> Unit, max: Int = 7, lowLabel: String? = null, highLabel: String? = null) {
    val c = Ws.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(question, style = MaterialTheme.typography.bodyLarge, color = c.fg)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..max).forEach { n ->
                val on = value == n
                Box(
                    Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(PillShape)
                        .background(if (on) c.accent else if (c.dark) c.surface2 else Color.White)
                        .border(1.dp, if (on) c.accent else c.line, PillShape)
                        .selectable(on, role = Role.RadioButton, onClick = { onChange(n) }),
                    contentAlignment = Alignment.Center,
                ) { Text("$n", color = if (on) c.accentFg else c.fg, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal) }
            }
        }
        if (lowLabel != null && highLabel != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("1 = $lowLabel", style = MaterialTheme.typography.labelSmall, color = c.muted)
                Text("$max = $highLabel", style = MaterialTheme.typography.labelSmall, color = c.muted)
            }
        }
    }
}

@Composable
fun KeyValueRow(key: String, value: String, bold: Boolean = false, last: Boolean = false) {
    val c = Ws.colors
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(key, Modifier.weight(1f), color = if (bold) c.fg else c.muted, style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
            Text(value, color = c.fg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
        }
        if (!last) Box(Modifier.fillMaxWidth().height(1.dp).background(c.line.copy(alpha = .7f)))
    }
}

/** แถวรายการบริการ: ไอคอนตัวอักษร + ชื่อ + บรรทัดรอง + ส่วนท้าย */
@Composable
fun ServiceRowCard(
    name: String,
    key: String,
    subtitle: String,
    onClick: (() -> Unit)?,
    dimmed: Boolean = false,
    trailing: @Composable () -> Unit = {},
) {
    val c = Ws.colors
    WsBox(onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LetterAvatar(name, key, 48.dp, dimmed)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium, color = c.fg, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = 2)
            }
            trailing()
        }
    }
}

/** แถวคุณสมบัติ: กล่องไอคอนฟ้าอ่อน + หัวเรื่อง + คำอธิบาย */
@Composable
fun FeatureRow(icon: ImageVector, title: String, sub: String) {
    val c = Ws.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(c.accentSoft), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c.accent)
        }
        Column(Modifier.padding(start = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.fg)
            TinyLabel(sub)
        }
    }
}

@Composable
fun NoteBox(text: String) {
    Text(text, Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, color = Ws.colors.muted)
}
