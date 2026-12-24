package com.example.subsscription.ui.screens.allservices

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.R
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.common.catalogKey
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.components.FloatingBarSpace
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.ServiceRowCard
import com.example.subsscription.ui.label
import com.example.subsscription.ui.money
import com.example.subsscription.ui.pretty
import com.example.subsscription.ui.theme.Ws

@Composable
fun AllServicesScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onAdd: () -> Unit,
    vm: AllServicesViewModel = viewModel(factory = AppViewModelFactory),
) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    val c = Ws.colors
    val total = rows.sumOf { it.monthlyCost }
    ScreenColumn(bottomSpace = FloatingBarSpace) {
        HeaderBack(stringResource(R.string.all_title), stringResource(R.string.all_sub, rows.size, total.money()), onBack)
        rows.sortedBy { it.service.createdAt }.forEach { r ->
            ServiceRowCard(
                r.service.name, catalogKey(r.service.name),
                stringResource(
                    if (r.isYearly) R.string.all_item_sub_year else R.string.all_item_sub, (r.cycle?.amountPaidByUser ?: 0.0).money(),
                    r.cycle?.renewalDate?.pretty().orEmpty(), stringResource(r.service.category.label()),
                ),
                onClick = { onEdit(r.service.id) }, dimmed = !r.service.inScope,
            ) { Icon(Icons.Filled.Edit, stringResource(R.string.action_edit), tint = c.muted) }
        }
        CtaButton(stringResource(R.string.dashboard_add), onAdd, icon = Icons.Filled.Add)
    }
}
