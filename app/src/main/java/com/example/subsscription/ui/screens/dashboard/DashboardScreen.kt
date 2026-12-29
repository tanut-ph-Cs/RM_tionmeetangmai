package com.example.subsscription.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.R
import com.example.subsscription.data.Repository
import com.example.subsscription.domain.ServiceCatalog
import com.example.subsscription.domain.StudyConfig
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.common.homeCards
import com.example.subsscription.ui.common.rememberEnableNotifications
import com.example.subsscription.ui.components.FloatingBarSpace
import com.example.subsscription.ui.components.HeroCard
import com.example.subsscription.ui.components.LimeCard
import com.example.subsscription.ui.components.NoteBox
import com.example.subsscription.ui.components.QuickTile
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.SectionLabel
import com.example.subsscription.ui.components.ServiceRowCard
import com.example.subsscription.ui.components.SplitBar
import com.example.subsscription.ui.components.TextLink
import com.example.subsscription.ui.components.WorthLogo
import com.example.subsscription.ui.money
import com.example.subsscription.ui.theme.Ws
import com.example.subsscription.work.Notifications

@Composable
fun DashboardScreen(
    onOpen: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
    onCalendar: () -> Unit,
    onAll: () -> Unit,
    onSummary: () -> Unit,
    onAddPick: (String) -> Unit,
    onSurvey: (Long) -> Unit,
    onFollowUp: (Long) -> Unit,
    vm: DashboardViewModel = viewModel(factory = AppViewModelFactory),
) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    val unread by vm.unread.collectAsStateWithLifecycle()
    val mode by vm.researchMode.collectAsStateWithLifecycle()
    val participant by vm.participant.collectAsStateWithLifecycle()
    val picks by vm.pendingPicks.collectAsStateWithLifecycle()
    var hasAccess by remember { mutableStateOf(vm.hasUsageAccess()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasAccess = vm.hasUsageAccess()
        vm.onResume()
    }
    val c = Ws.colors
    val context = LocalContext.current
    var canNotify by remember { mutableStateOf(Notifications.canPost(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { canNotify = Notifications.canPost(context) }
    val enableNotifications = rememberEnableNotifications { canNotify = Notifications.canPost(context) }
    val total = rows.sumOf { it.monthlyCost }
    val dueTotal = rows.sumOf { it.cycle?.amountPaidByUser ?: 0.0 }
    val soonRows = rows.filter { it.isDueSoon }
    val soonTotal = soonRows.sumOf { it.cycle?.amountPaidByUser ?: 0.0 }
    val pendingCatalog = ServiceCatalog.all.filter { it.id in picks && rows.none { r -> r.service.name == it.displayName } }

    ScreenColumn(bottomSpace = FloatingBarSpace) {
        // หัว: โลโก้ + กระดิ่ง + วงกลมผู้เข้าร่วม
        Row(verticalAlignment = Alignment.CenterVertically) {
            WorthLogo()
            Spacer(Modifier.weight(1f))
            Box {
                Box(
                    Modifier.size(48.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(c.surface).clickable(onClick = onNotifications),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Notifications, stringResource(R.string.bell_desc), tint = c.fg) }
                if (unread > 0) {
                    Text(
                        "$unread", Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).clip(CircleShape).background(c.bad)
                            .padding(horizontal = 7.dp, vertical = 1.dp),
                        color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            val initial = participant?.id?.takeIf { it != Repository.LOCAL_ID }?.take(1)?.uppercase() ?: "?"
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(c.accent).border(3.dp, c.lime, CircleShape).clickable(onClick = onProfile),
                contentAlignment = Alignment.Center,
            ) { Text(initial, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp) }
        }

        // การ์ดสรุปสีน้ำเงิน
        HeroCard {
            Text(stringResource(R.string.hero_label), color = Color.White.copy(alpha = .85f))
            Text(stringResource(R.string.baht_format, total.money()), color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 58.sp)
            Text(stringResource(R.string.hero_sub, rows.size, (total * 12).money()), color = Color.White.copy(alpha = .85f))
            Spacer(Modifier.size(6.dp))
            SplitBar(soonTotal, dueTotal - soonTotal, c.peach, c.lime)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(c.peach))
                Text(" " + stringResource(R.string.legend_soon, soonTotal.money()), color = Color.White, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(10.dp).clip(CircleShape).background(c.lime))
                Text(" " + stringResource(R.string.legend_later, (dueTotal - soonTotal).money()), color = Color.White, style = MaterialTheme.typography.bodySmall)
            }
        }

        // แถบเหลือง: งานที่รอทำทุกบริการ หรือบริการที่ใกล้ครบกำหนดที่สุด (ไม่มีคำแนะนำให้ยกเลิก)
        homeCards(rows).forEach { r ->
            if (r.followUpDue && r.cycle != null) {
                LimeCard({ onFollowUp(r.cycle.id) }, stringResource(R.string.notif_followup_title, r.service.name), stringResource(R.string.notif_followup_body))
                return@forEach
            }
            val d = r.daysToRenewal ?: 0
            val amt = (r.cycle?.amountPaidByUser ?: 0.0).money()
            LimeCard(
                onClick = { if (r.surveyDue && r.cycle != null) onSurvey(r.cycle.id) else onOpen(r.service.id) },
                title = if (d == 0L) stringResource(R.string.lime_title_today, r.service.name, amt)
                else stringResource(R.string.lime_title, d.toInt(), r.service.name, amt),
                subtitle = if (r.surveyDue) stringResource(R.string.lime_sub_survey)
                else if (r.isYearly) stringResource(R.string.lime_sub_year)
                else stringResource(R.string.lime_sub_cycle, r.cycle?.cycleIndex ?: 1, StudyConfig.CYCLES_PER_SERVICE),
            )
        }
        if (!canNotify) {
            LimeCard(onClick = enableNotifications, title = stringResource(R.string.notif_banner_title), subtitle = stringResource(R.string.notif_banner_sub))
        }
        if (!hasAccess) {
            LimeCard(onClick = onOpenSettings, title = stringResource(R.string.usage_not_granted), subtitle = stringResource(R.string.usage_access_banner))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTile(Icons.Filled.DateRange, stringResource(R.string.tile_calendar), onCalendar, Modifier.weight(1f))
            QuickTile(Icons.Filled.List, stringResource(R.string.tile_all), onAll, Modifier.weight(1f))
            QuickTile(Icons.Filled.Star, stringResource(R.string.tile_summary), onSummary, Modifier.weight(1f))
        }

        if (pendingCatalog.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(stringResource(R.string.pending_title), Modifier.weight(1f))
                if (pendingCatalog.size > 1) TextLink(stringResource(R.string.pending_clear), { vm.clearPicks() })
            }
            pendingCatalog.forEach { cat ->
                ServiceRowCard(cat.displayName, cat.id, stringResource(R.string.pending_sub), onClick = { onAddPick(cat.id) }, dimmed = true) {
                    Icon(Icons.Filled.Add, null, tint = c.accent)
                    IconButton(onClick = { vm.removePick(cat.id) }) {
                        Icon(Icons.Filled.Close, stringResource(R.string.pending_remove, cat.displayName), tint = c.muted)
                    }
                }
            }
        }

        if (rows.isEmpty() && pendingCatalog.isEmpty()) {
            Text(stringResource(R.string.dashboard_empty), color = c.muted)
        }
        if (rows.isNotEmpty()) {
            SectionLabel(stringResource(R.string.home_subtitle))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { row -> HomeItem(row, mode) { onOpen(row.service.id) } }
            }
            NoteBox(stringResource(R.string.home_note))
        }
    }
}
