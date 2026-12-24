package com.example.subsscription.ui.screens.onboarding

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.R
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.components.FeatureRow
import com.example.subsscription.ui.components.GradientBackground
import com.example.subsscription.ui.components.TextLink
import com.example.subsscription.ui.theme.Ws

/** ขอสิทธิ์ Usage Access — ไม่มี popup ปกติ ต้องพาไปหน้า Settings (ข้อ 7) */
@Composable
fun UsageAccessScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    vm: OnboardingViewModel = viewModel(factory = AppViewModelFactory),
) {
    val context = LocalContext.current
    val c = Ws.colors
    var granted by remember { mutableStateOf(vm.hasUsageAccess()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted = vm.hasUsageAccess() }
    GradientBackground {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().statusBarsPadding().height(300.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(290.dp)) {
                    drawCircle(c.accent.copy(alpha = .18f), size.minDimension / 2, style = Stroke(1.5.dp.toPx()))
                    drawCircle(c.accent.copy(alpha = .28f), size.minDimension / 2.8f, style = Stroke(1.5.dp.toPx()))
                }
                Box(
                    Modifier.size(130.dp).shadow(24.dp, CircleShape, ambientColor = c.accent, spotColor = c.accent).clip(CircleShape).background(c.accent),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.CheckCircle, null, tint = c.lime, modifier = Modifier.size(62.dp)) }
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)).background(c.surface)
                    .navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(44.dp).height(5.dp).clip(CircleShape).background(c.line))
                Text(stringResource(R.string.perm_title), style = MaterialTheme.typography.headlineMedium, color = c.fg)
                Text(stringResource(R.string.perm_sub), color = c.muted, style = MaterialTheme.typography.bodyMedium)
                FeatureRow(Icons.Filled.Phone, stringResource(R.string.perm_f1), stringResource(R.string.perm_f1_sub))
                FeatureRow(Icons.Filled.Info, stringResource(R.string.perm_f2), stringResource(R.string.perm_f2_sub))
                FeatureRow(Icons.Filled.Delete, stringResource(R.string.perm_f3), stringResource(R.string.perm_f3_sub))
                FeatureRow(Icons.Filled.Add, stringResource(R.string.perm_f4), stringResource(R.string.perm_f4_sub))
                CtaButton(
                    stringResource(if (granted) R.string.perm_next else R.string.perm_open),
                    { if (granted) { vm.finishOnboarding(); onDone() } else context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TextLink(stringResource(R.string.action_back), onBack)
                    if (!granted) TextLink(stringResource(R.string.action_skip), { vm.finishOnboarding(); onDone() })
                }
            }
        }
    }
}
