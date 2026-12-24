package com.example.subsscription.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.R
import com.example.subsscription.domain.ServiceCatalog
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.CardShape
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.components.LetterAvatar
import com.example.subsscription.ui.components.PageTitle
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WorthLogo
import com.example.subsscription.ui.label
import com.example.subsscription.ui.theme.Ws

/** เลือกบริการที่ต้องการติดตาม (เฉพาะประเภทที่อยู่ในขอบเขต) — กรอกค่าใช้จ่ายภายหลังในหน้าแรก */
@Composable
fun SelectServicesScreen(onNext: () -> Unit, vm: OnboardingViewModel = viewModel(factory = AppViewModelFactory)) {
    val c = Ws.colors
    val catalog = ServiceCatalog.enabled()
    // ติ๊กให้ล่วงหน้าจากแอปในรายการที่ติดตั้งอยู่ในเครื่อง (ผู้ใช้เอาออกได้)
    val found = remember { vm.installedCatalogIds() }
    var picks by rememberSaveable { mutableStateOf(found) }
    ScreenColumn {
        Spacer(Modifier.height(12.dp))
        WorthLogo()
        PageTitle(stringResource(R.string.pick_title), stringResource(R.string.pick_sub))
        if (found.isNotEmpty()) {
            Text(stringResource(R.string.pick_found_note), color = c.accent, style = MaterialTheme.typography.bodySmall)
        }
        (catalog.map { it.id } + "__other").chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                pair.forEach { id ->
                    if (id == "__other") {
                        Column(
                            Modifier.weight(1f).height(150.dp).clip(CardShape)
                                .drawBehind {
                                    drawRoundRect(c.muted.copy(alpha = .6f), cornerRadius = CornerRadius(26.dp.toPx()),
                                        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))))
                                }
                                .clickable { vm.setPendingPicks(picks); onNext() },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Filled.Add, null, tint = c.accent, modifier = Modifier.size(32.dp))
                            Text(stringResource(R.string.pick_other), color = c.accent, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        val cat = catalog.first { it.id == id }
                        val on = id in picks
                        Column(
                            Modifier.weight(1f).height(150.dp)
                                .shadow(if (on) 8.dp else 0.dp, CardShape, ambientColor = c.accent.copy(alpha = .2f), spotColor = c.accent.copy(alpha = .2f))
                                .clip(CardShape)
                                .background(if (on) c.surface else c.surface.copy(alpha = .6f))
                                .border(2.dp, if (on) c.accent else Color.White.copy(alpha = .7f), CardShape)
                                .clickable { picks = if (on) picks - id else picks + id }
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row {
                                LetterAvatar(cat.displayName, cat.id, 46.dp, dimmed = !on)
                                Spacer(Modifier.weight(1f))
                                Box(
                                    Modifier.size(30.dp).clip(CircleShape).background(if (on) c.lime else Color.Transparent)
                                        .border(2.dp, if (on) c.lime else c.line, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) { if (on) Icon(Icons.Filled.Check, null, tint = c.onLime, modifier = Modifier.size(18.dp)) }
                            }
                            Spacer(Modifier.weight(1f))
                            Text(cat.displayName, fontWeight = FontWeight.Bold, color = c.fg, maxLines = 1)
                            TinyLabel(
                                if (id in found) stringResource(R.string.pick_found)
                                else stringResource(R.string.pick_card_sub) + " · " + stringResource(cat.category.label()),
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text(stringResource(R.string.pick_count, picks.size), color = c.muted, fontWeight = FontWeight.Bold)
        CtaButton(stringResource(R.string.welcome_next), { vm.setPendingPicks(picks); onNext() }, icon = Icons.AutoMirrored.Filled.ArrowForward)
    }
}
