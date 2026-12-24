package com.example.subsscription.ui.screens.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.R
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.common.catalogKey
import com.example.subsscription.ui.components.FloatingBarSpace
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.HeroCard
import com.example.subsscription.ui.components.Pill
import com.example.subsscription.ui.components.PillKind
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.SectionLabel
import com.example.subsscription.ui.components.ServiceRowCard
import com.example.subsscription.ui.label
import com.example.subsscription.ui.money
import com.example.subsscription.ui.pretty
import com.example.subsscription.ui.theme.Ws

@Composable
fun SummaryScreen(
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    vm: SummaryViewModel = viewModel(factory = AppViewModelFactory),
) {
    val services by vm.services.collectAsStateWithLifecycle()
    val cycles by vm.cycles.collectAsStateWithLifecycle()
    val outcomes by vm.outcomes.collectAsStateWithLifecycle()
    val byId = services.associateBy { it.id }
    val outcomeBy = outcomes.associateBy { it.cycleId }
    val total = cycles.sumOf { it.amountPaidByUser }
    ScreenColumn(bottomSpace = FloatingBarSpace) {
        HeaderBack(stringResource(R.string.sum_title), stringResource(R.string.sum_sub), onBack)
        HeroCard {
            Text(stringResource(R.string.sum_hero_label), color = Color.White.copy(alpha = .85f))
            Text(stringResource(R.string.baht_format, total.money()), color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 58.sp)
            Text(stringResource(R.string.sum_hero_sub, cycles.size, services.size), color = Color.White.copy(alpha = .85f))
        }
        SectionLabel(stringResource(R.string.sum_sec_history))
        cycles.sortedByDescending { it.startDate }.forEach { cy ->
            val s = byId[cy.serviceId] ?: return@forEach
            ServiceRowCard(
                s.name, catalogKey(s.name),
                stringResource(R.string.sum_item_sub, cy.cycleIndex, cy.startDate.pretty(), cy.endDate.pretty()),
                onClick = { onOpen(s.id) },
            ) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.baht_format, cy.amountPaidByUser.money()), fontWeight = FontWeight.Bold, color = Ws.colors.accent)
                    outcomeBy[cy.id]?.let { Pill(stringResource(it.status.label()), PillKind.OFF) }
                }
            }
        }
    }
}
