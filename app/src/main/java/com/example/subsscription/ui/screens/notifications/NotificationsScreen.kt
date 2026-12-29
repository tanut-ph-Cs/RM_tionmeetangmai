package com.example.subsscription.ui.screens.notifications

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.R
import com.example.subsscription.domain.StudyConfig
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.common.ServiceRow
import com.example.subsscription.ui.common.alertKeys
import com.example.subsscription.ui.common.catalogKey
import com.example.subsscription.ui.components.FloatingBarSpace
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.Pill
import com.example.subsscription.ui.components.PillKind
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.SectionLabel
import com.example.subsscription.ui.components.ServiceRowCard
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.money
import com.example.subsscription.ui.pretty

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    onSurvey: (Long) -> Unit,
    onFollowUp: (Long) -> Unit,
    vm: NotificationsViewModel = viewModel(factory = AppViewModelFactory),
) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    // ที่รอตอบแบบประเมินแสดงในหมวดของตัวเองที่เดียว ไม่ซ้ำกับใกล้ครบกำหนด
    val soon = rows.filter { it.isDueSoon && !it.surveyDue }.sortedBy { it.daysToRenewal }
    val survey = rows.filter { it.surveyDue }
    val follow = rows.filter { it.followUpDue }
    val total = (soon + survey + follow).distinctBy { it.service.id }.size

    val keys = rows.flatMap { it.alertKeys() }.toSet()
    LaunchedEffect(keys) { if (keys.isNotEmpty()) vm.markRead(keys) }

    ScreenColumn(bottomSpace = FloatingBarSpace) {
        HeaderBack(stringResource(R.string.notif_title), stringResource(R.string.notif_sub, total), onBack)
        if (total == 0) TinyLabel(stringResource(R.string.notif_empty))
        if (soon.isNotEmpty()) {
            SectionLabel(stringResource(R.string.notif_sec_soon))
            soon.forEach { r -> NotifRow(r) { onOpen(r.service.id) } }
        }
        if (survey.isNotEmpty()) {
            SectionLabel(stringResource(R.string.notif_sec_survey))
            survey.forEach { r -> NotifRow(r) { r.cycle?.let { onSurvey(it.id) } } }
        }
        if (follow.isNotEmpty()) {
            SectionLabel(stringResource(R.string.notif_sec_follow))
            follow.forEach { r ->
                ServiceRowCard(
                    r.service.name, catalogKey(r.service.name),
                    stringResource(R.string.notif_follow_sub, r.cycle?.renewalDate?.pretty().orEmpty()),
                    onClick = { r.cycle?.let { onFollowUp(it.id) } },
                ) { Pill(stringResource(R.string.badge_followup), PillKind.WARN) }
            }
        }
    }
}

@Composable
private fun NotifRow(r: ServiceRow, onClick: () -> Unit) {
    val cy = r.cycle ?: return
    Column {
        ServiceRowCard(
            stringResource(R.string.notif_item_title, r.service.name, cy.amountPaidByUser.money()), catalogKey(r.service.name),
            if (r.isYearly) stringResource(R.string.notif_item_sub_year, (r.daysToRenewal ?: 0).toInt())
            else stringResource(R.string.notif_item_sub, (r.daysToRenewal ?: 0).toInt(), cy.cycleIndex, StudyConfig.CYCLES_PER_SERVICE),
            onClick = onClick,
        ) { if (r.surveyDue) Pill(stringResource(R.string.badge_survey), PillKind.WARN) }
    }
}
