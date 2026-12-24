package com.example.subsscription.ui.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.subsscription.R
import com.example.subsscription.ui.theme.Ws

/** แท็บในเมนูลอยด้านล่าง (ตั้งค่าเปิดเป็นหน้าแยก ไม่ใช่แท็บ) */
internal enum class Tab { HOME, CALENDAR, ADD, TREND }

/** แถบเมนูลอย: ภาพรวม · ปฏิทิน · [+] · แนวโน้ม · ตั้งค่า (ตั้งค่าเปิดเป็นหน้าแยกที่ไม่มีแถบ) */
@Composable
internal fun FloatingTabBar(current: Tab, onSettings: () -> Unit, onSelect: (Tab) -> Unit) {
    val c = Ws.colors
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(18.dp, RoundedCornerShape(34.dp), ambientColor = c.accent.copy(alpha = .3f), spotColor = c.accent.copy(alpha = .3f))
                .clip(RoundedCornerShape(34.dp))
                .background(c.surface)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TabItem(current == Tab.HOME, stringResource(R.string.nav_dashboard), Modifier.weight(1f), { onSelect(Tab.HOME) }) {
                Icon(Icons.Filled.Home, null, tint = it)
            }
            TabItem(current == Tab.CALENDAR, stringResource(R.string.nav_calendar), Modifier.weight(1f), { onSelect(Tab.CALENDAR) }) {
                Icon(Icons.Filled.DateRange, null, tint = it)
            }
            Box(Modifier.weight(1f))
            TabItem(current == Tab.TREND, stringResource(R.string.nav_trend), Modifier.weight(1f), { onSelect(Tab.TREND) }) { tint ->
                // ไอคอนกราฟแท่งแบบวาดเอง (ไม่มีใน material-icons-core)
                Canvas(Modifier.size(22.dp)) {
                    val w = 2.6.dp.toPx()
                    listOf(.55f, .2f, .4f).forEachIndexed { i, top ->
                        val px = size.width * (.22f + i * .28f)
                        drawLine(tint, Offset(px, size.height * .85f), Offset(px, size.height * top), w, StrokeCap.Round)
                    }
                    drawLine(tint, Offset(0f, size.height * .95f), Offset(size.width, size.height * .95f), 2.dp.toPx(), StrokeCap.Round)
                }
            }
            TabItem(false, stringResource(R.string.nav_settings), Modifier.weight(1f), onSettings) {
                Icon(Icons.Filled.Settings, null, tint = it)
            }
        }
        val on = current == Tab.ADD
        Box(
            Modifier
                .offset(y = (-22).dp)
                .size(64.dp)
                .shadow(14.dp, CircleShape, ambientColor = c.accent, spotColor = c.accent)
                .clip(CircleShape)
                .background(c.accent)
                .border(4.dp, if (on) c.lime else c.surface, CircleShape)
                .selectable(on, role = Role.Tab, onClick = { onSelect(Tab.ADD) }),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Add, stringResource(R.string.nav_add), tint = Color.White, modifier = Modifier.size(32.dp)) }
    }
}

@Composable
private fun TabItem(on: Boolean, label: String, modifier: Modifier, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val c = Ws.colors
    val tint = if (on) c.accent else c.muted
    Column(
        modifier
            .clip(RoundedCornerShape(26.dp))
            .background(if (on) c.accentSoft else Color.Transparent)
            .selectable(on, role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        icon(tint)
        Text(label, color = tint, fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
    }
}
