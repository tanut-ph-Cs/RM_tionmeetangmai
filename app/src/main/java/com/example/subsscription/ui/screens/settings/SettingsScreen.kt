package com.example.subsscription.ui.screens.settings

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
import com.example.subsscription.domain.ReminderType
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.domain.StudyConfig
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.UserAvatar
import com.example.subsscription.ui.components.asDate
import com.example.subsscription.ui.components.isResearch
import com.example.subsscription.ui.common.rememberEnableNotifications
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


@Composable
fun SettingsScreen(onBack: () -> Unit, onProfile: () -> Unit, vm: SettingsViewModel = viewModel(factory = AppViewModelFactory)) {
    val context = LocalContext.current
    val c = Ws.colors
    val card by vm.userCard.collectAsStateWithLifecycle()
    val participant by vm.participant.collectAsStateWithLifecycle()
    val mode by vm.researchMode.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    var usageAccess by remember { mutableStateOf(vm.hasUsageAccess()) }
    var notifAllowed by remember { mutableStateOf(Notifications.canPost(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        usageAccess = vm.hasUsageAccess()
        notifAllowed = Notifications.canPost(context)
        vm.onResume()
    }
    val enableNotifications = rememberEnableNotifications { notifAllowed = Notifications.canPost(context) }

    ScreenColumn(bottomSpace = FloatingBarSpace) {
        HeaderBack(stringResource(R.string.settings_title), null, onBack)

        // แถวโปรไฟล์ → ข้อมูลผู้เข้าร่วม
        WsBox(onClick = onProfile, padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(card, participant, 56.dp)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    val p = participant
                    if (p.isResearch()) {
                        Text(card.nickname.ifEmpty { p!!.id }, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = c.fg)
                        TinyLabel(stringResource(R.string.settings_consent_at, p!!.consentResearchAt!!.asDate()))
                    } else {
                        Text(card.nickname.ifEmpty { stringResource(R.string.settings_not_participant) }, fontWeight = FontWeight.Bold, color = c.fg)
                        TinyLabel(stringResource(R.string.settings_profile_none))
                    }
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.muted)
            }
        }

        WsBox(spacing = 12.dp) {
            CardTitle(stringResource(R.string.settings_theme))
            Segmented(
                listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM), theme,
                { stringResource(when (it) { ThemeMode.LIGHT -> R.string.theme_light; ThemeMode.DARK -> R.string.theme_dark; ThemeMode.SYSTEM -> R.string.theme_system }) },
                { vm.setTheme(it) },
            )
            TinyLabel(stringResource(R.string.settings_theme_note))
        }

        WsBox(spacing = 10.dp) {
            CardTitle(stringResource(R.string.settings_permissions))
            Column {
                KeyValueRow(stringResource(R.string.settings_usage_access), stringResource(if (usageAccess) R.string.usage_granted else R.string.usage_not_granted))
                KeyValueRow(stringResource(R.string.settings_notifications), stringResource(if (notifAllowed) R.string.settings_allowed else R.string.usage_not_granted), last = true)
            }
            GhostButton(stringResource(R.string.usage_open_settings), { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) })
            if (notifAllowed) {
                GhostButton(stringResource(R.string.settings_notifications_test_soon), { Notifications.showTest(context, ReminderType.PAY_SOON) })
                GhostButton(stringResource(R.string.settings_notifications_test), { Notifications.showTest(context, ReminderType.PAY_DAY) })
            } else GhostButton(stringResource(R.string.settings_notifications_allow), enableNotifications)
            TinyLabel(stringResource(R.string.settings_notifications_note))
        }

        WsBox {
            SwitchRow(
                stringResource(R.string.settings_research_mode), mode == ResearchMode.HIDE_SCORE,
                { vm.setResearchMode(if (it) ResearchMode.HIDE_SCORE else ResearchMode.SHOW_SCORE) },
                sub = stringResource(R.string.settings_researcher) + " · " + stringResource(R.string.settings_research_mode_desc),
            )
        }

        WsBox(spacing = 10.dp) {
            CardTitle(stringResource(R.string.settings_about))
            Column {
                KeyValueRow(stringResource(R.string.lbl_version), BuildConfig.VERSION_NAME)
                KeyValueRow(stringResource(R.string.why_model), vm.modelVersion ?: stringResource(R.string.score_status_no_model))
                KeyValueRow(stringResource(R.string.lbl_scope), StudyConfig.ENABLED_CATEGORIES.map { stringResource(it.label()) }.joinToString(", "), last = true)
            }
        }
    }
}
