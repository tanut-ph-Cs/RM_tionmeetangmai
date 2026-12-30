package com.example.subsscription.ui.screens.profile

import androidx.compose.runtime.saveable.rememberSaveable
import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.subsscription.BuildConfig
import com.example.subsscription.R
import com.example.subsscription.data.Repository
import com.example.subsscription.data.db.ParticipantEntity
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.domain.StudyConfig
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.UserAvatar
import com.example.subsscription.ui.components.asDate
import com.example.subsscription.ui.screens.auth.authErrorText
import com.example.subsscription.ui.components.isResearch
import com.example.subsscription.ui.components.CardTitle
import com.example.subsscription.ui.components.FloatingBarSpace
import com.example.subsscription.ui.components.GhostButton
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.HeroCard
import com.example.subsscription.ui.components.KeyValueRow
import com.example.subsscription.ui.components.PageTitle
import com.example.subsscription.ui.components.PeachButton
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.Segmented
import com.example.subsscription.ui.components.StatBox
import com.example.subsscription.ui.components.SwitchRow
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.label
import com.example.subsscription.ui.money
import com.example.subsscription.ui.pretty
import com.example.subsscription.ui.theme.ThemeMode
import com.example.subsscription.ui.theme.Ws
import com.example.subsscription.work.Notifications
import java.time.Instant
import java.time.ZoneId


/** ข้อมูลผู้เข้าร่วม (แทนหน้าโปรไฟล์อีเมล/รหัสผ่าน) — ถอนตัว ลบข้อมูล เข้าร่วมวิจัย */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onJoinResearch: () -> Unit,
    onDeleted: () -> Unit,
    onSignIn: () -> Unit,
    vm: ProfileViewModel = viewModel(factory = AppViewModelFactory),
) {
    val c = Ws.colors
    val participant by vm.participant.collectAsStateWithLifecycle()
    val rows by vm.rows.collectAsStateWithLifecycle()
    val cycles by vm.cycles.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmWithdraw by remember { mutableStateOf(false) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }
    var accountError by remember { mutableStateOf<com.example.subsscription.data.AuthError?>(null) }
    val email by vm.email.collectAsStateWithLifecycle()
    val card by vm.userCard.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    val p = participant

    ScreenColumn(bottomSpace = FloatingBarSpace) {
        HeaderBack(stringResource(R.string.prof_title), null, onBack)
        HeroCard {
            UserAvatar(card, p, 84.dp)
            Spacer(Modifier.size(6.dp))
            Text(
                card.nickname.ifEmpty { if (p.isResearch()) p!!.id else stringResource(R.string.settings_not_participant) },
                color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold,
            )
            if (p.isResearch()) Text(stringResource(R.string.prof_since, p!!.consentResearchAt!!.asDate()), color = Color.White.copy(alpha = .85f))
        }
        GhostButton(stringResource(R.string.prof_edit), { editing = true })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatBox(stringResource(R.string.stat_services), "${rows.size}", Modifier.weight(1f))
            StatBox(stringResource(R.string.stat_per_cycle), stringResource(R.string.baht_format, rows.sumOf { it.monthlyCost }.money()), Modifier.weight(1f))
            StatBox(stringResource(R.string.stat_cycles), "${cycles.size}", Modifier.weight(1f))
        }
        WsBox(spacing = 12.dp) {
            CardTitle(stringResource(R.string.prof_account))
            KeyValueRow(stringResource(R.string.auth_email), email ?: stringResource(R.string.prof_guest), last = true)
            if (email != null) {
                GhostButton(stringResource(R.string.prof_signout), { vm.signOut() })
                PeachButton(stringResource(R.string.prof_delete_account), { confirmDeleteAccount = true })
            } else {
                GhostButton(stringResource(R.string.prof_signin), onSignIn)
            }
            accountError?.let { Text(authErrorText(it), color = c.bad, style = MaterialTheme.typography.bodySmall) }
        }
        WsBox(spacing = 12.dp) {
            CardTitle(stringResource(R.string.prof_research_card))
            Column {
                KeyValueRow(stringResource(R.string.welcome_pid_label), if (p.isResearch()) p!!.id else "—")
                KeyValueRow(stringResource(R.string.lbl_consent_at), p?.consentResearchAt?.asDate() ?: "—")
                KeyValueRow(stringResource(R.string.settings_usage_access), p?.usageAccessGrantedAt?.asDate() ?: stringResource(R.string.usage_not_granted),
                    last = p?.withdrawnAt == null)
                p?.withdrawnAt?.let { KeyValueRow(stringResource(R.string.settings_withdraw), it.asDate(), last = true) }
            }
            if (!p.isResearch()) GhostButton(stringResource(R.string.settings_join), onJoinResearch)
            if (p?.withdrawnAt == null) GhostButton(stringResource(R.string.settings_withdraw), { confirmWithdraw = true })
        }
        WsBox(spacing = 12.dp) {
            CardTitle(stringResource(R.string.settings_privacy))
            GhostButton(stringResource(R.string.settings_export), {}, enabled = false)
            TinyLabel(stringResource(R.string.settings_export_pending))
            PeachButton(stringResource(R.string.settings_delete_all), { confirmDelete = true })
        }
    }

    if (editing) ProfileEditDialog(card, p, vm) { editing = false }
    if (confirmDeleteAccount) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAccount = false },
            title = { Text(stringResource(R.string.prof_delete_account)) },
            text = { Text(stringResource(R.string.prof_delete_account_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteAccount = false
                    vm.deleteAccount { r -> accountError = (r as? com.example.subsscription.data.AuthResult.Error)?.error }
                }) { Text(stringResource(R.string.action_delete), color = c.bad) }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteAccount = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    if (confirmWithdraw) {
        AlertDialog(
            onDismissRequest = { confirmWithdraw = false },
            title = { Text(stringResource(R.string.settings_withdraw)) },
            text = { Text(stringResource(R.string.settings_withdraw_body)) },
            confirmButton = { TextButton(onClick = { confirmWithdraw = false; vm.withdraw() }) { Text(stringResource(R.string.action_confirm)) } },
            dismissButton = { TextButton(onClick = { confirmWithdraw = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.settings_delete_title)) },
            text = { Text(stringResource(R.string.settings_delete_body)) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; vm.deleteAll(onDeleted) }) { Text(stringResource(R.string.action_delete), color = c.bad) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
