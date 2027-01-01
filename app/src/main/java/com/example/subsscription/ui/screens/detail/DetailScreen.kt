package com.example.subsscription.ui.screens.detail

import com.example.subsscription.domain.FeatureValue
import com.example.subsscription.domain.StorageUsage
import com.example.subsscription.domain.ServiceCategory
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.subsscription.R
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.UsageRecordEntity
import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.domain.Completeness
import com.example.subsscription.domain.ForeignAmount
import com.example.subsscription.domain.CostSource
import com.example.subsscription.domain.RenewalStatus
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.domain.Schedule
import com.example.subsscription.domain.ScoreOutcome
import com.example.subsscription.domain.ScoreReason
import com.example.subsscription.domain.ScoreStatus
import com.example.subsscription.domain.StudyConfig
import com.example.subsscription.domain.UsageSource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.BigRingGauge
import com.example.subsscription.ui.components.CardTitle
import com.example.subsscription.ui.components.CheckRow
import com.example.subsscription.ui.components.ChoiceChips
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.components.DailyBars
import com.example.subsscription.ui.components.DateField
import com.example.subsscription.ui.components.FieldLabel
import com.example.subsscription.ui.components.FloatingBarSpace
import com.example.subsscription.ui.components.GhostButton
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.KeyValueRow
import com.example.subsscription.ui.components.LimeCard
import com.example.subsscription.ui.components.Pill
import com.example.subsscription.ui.components.PillKind
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.SegmentDots
import com.example.subsscription.ui.components.StatBox
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.hours
import com.example.subsscription.ui.label
import com.example.subsscription.ui.money
import com.example.subsscription.ui.plain
import com.example.subsscription.ui.pretty
import com.example.subsscription.ui.score
import com.example.subsscription.ui.scoreLevelLabel
import com.example.subsscription.ui.simpleLabel
import com.example.subsscription.ui.theme.Ws
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt


@Composable
fun DetailScreen(
    serviceId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onSurvey: (Long) -> Unit,
    onFollowUp: (Long) -> Unit,
    vm: DetailViewModel = viewModel(factory = AppViewModelFactory),
) {
    val state by remember(serviceId) { vm.detail(serviceId) }.collectAsState(initial = null)
    val mode by vm.researchMode.collectAsStateWithLifecycle()
    var showManual by rememberSaveable { mutableStateOf(false) }
    var showPhoneDays by rememberSaveable { mutableStateOf(false) }
    var showFeatures by rememberSaveable { mutableStateOf(false) }
    var showAi by rememberSaveable { mutableStateOf(false) }
    var showStorage by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    ScreenColumn(snackbar, bottomSpace = FloatingBarSpace) {
        val s = state
        if (s == null) {
            HeaderBack("", null, onBack); return@ScreenColumn
        }
        val cycle = s.current
        val days = cycle?.let { ChronoUnit.DAYS.between(s.today, it.renewalDate) }
        HeaderBack(
            s.service.name,
            when {
                cycle == null -> stringResource(s.service.category.label())
                days!! >= 0 -> stringResource(R.string.detail_subtitle, stringResource(s.service.category.label()), cycle.renewalDate.pretty(), days.toInt())
                else -> stringResource(R.string.detail_subtitle_passed, stringResource(s.service.category.label()), cycle.renewalDate.pretty())
            },
            onBack,
        )
        if (cycle == null) return@ScreenColumn

        val yearly = s.service.billingCycle == BillingPeriod.YEARLY
        val yearlyStorage = yearly && s.service.category == ServiceCategory.STORAGE
        val yearlyAi = yearly && s.service.category == ServiceCategory.AI
        // หมวดการเงินไม่อยู่ในการศึกษา วัดจากมูลค่าฟีเจอร์ ไม่ใช่ชั่วโมงใช้งาน ทั้งรายเดือนและรายปี
        val finance = s.service.category == ServiceCategory.FINANCE
        val monthlyCost = cycle.amountPaidByUser / s.service.billingCycle.months
        if (finance) {
            val v = FeatureValue.of(s.features, monthlyCost)
            PlanGaugeCard(FeatureGaugeText, v?.percent, v?.level(), { showFeatures = true }, { v?.let { FeatureFitPill(it.fit()) } }) { v?.let { FeatureFitReason(it) } }
        } else if (yearlyStorage) {
            val u = s.storage?.usage()
            val free = StorageUsage.freeGb(s.service.name, s.service.packageName)
            PlanGaugeCard(StorageGaugeText, u?.percent, u?.level(), { showStorage = true }, { u?.let { FitPill(it.fit(free)) } }) { u?.let { FitReason(it.fit(free), free) } }
        } else if (yearlyAi) {
            val q = s.aiQuota?.quota()
            PlanGaugeCard(AiGaugeText, q?.percent, q?.level(), { showAi = true }, { q?.let { AiFitPill(it.fit()) } }) { q?.let { AiFitReason(it.fit()) } }
        } else if (yearly) TinyLabel(stringResource(R.string.edit_yearly_note)) else s.score?.let { score ->
            // บันทึกผลคำนวณเมื่อถึงจุดประเมินแล้ว (เก็บ raw + modelVersion เสมอ)
            LaunchedEffect(cycle.id, score.status, score.reason, score.rawPrediction) {
                if (!s.today.isBefore(Schedule.evaluationPoint(cycle.renewalDate))) vm.persistScore(cycle.id, score)
            }
            GaugeCard(score, mode, surveyAnswered = s.survey != null)
        }

        val summary = s.score?.usage
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (yearlyStorage) StatBox(stringResource(R.string.storage_used),
                s.storage?.let { stringResource(R.string.storage_gb, it.usedGb.hours()) } ?: stringResource(R.string.gauge_none), Modifier.weight(1f))
            if (finance) StatBox(stringResource(R.string.feat_stat),
                if (s.features.isEmpty()) stringResource(R.string.gauge_none) else stringResource(R.string.baht_format, s.features.sumOf { it.bahtPerMonth }.money()), Modifier.weight(1f))
            if (yearly || finance) StatBox(stringResource(R.string.stat_monthly_avg), stringResource(R.string.baht_format, monthlyCost.money()), Modifier.weight(1f))
            else StatBox(stringResource(R.string.stat_hours), stringResource(R.string.hours_format, (summary?.hours ?: 0.0).hours()), Modifier.weight(1f))
            if (!yearly && !finance) StatBox(stringResource(R.string.stat_coverage), "${summary?.coveredDays ?: 0}/${summary?.totalDays ?: 0}", Modifier.weight(1f))
            StatBox(stringResource(R.string.stat_cost), stringResource(R.string.baht_format, cycle.amountPaidByUser.money()), Modifier.weight(1f))
        }

        if (cycle.originalAmount != null && cycle.originalCurrency != null) {
            TinyLabel(stringResource(R.string.detail_estimated, ForeignAmount(cycle.originalAmount, cycle.originalCurrency).label(), (cycle.fxRate ?: 0.0).plain()))
        }

        ProtocolCards(s, cycle, onSurvey, onFollowUp, onNextCycle = { vm.nextCycle(s.service.id, it) })

        if (s.service.category == ServiceCategory.AI) AiQuotaCard(s, cycle, mode) { showAi = true }
        if (s.service.category == ServiceCategory.STORAGE) StorageCard(s, cycle, mode, vm) { showStorage = true }

        if (finance) FeatureValueCard(s.features, monthlyCost) { showFeatures = true }

        if (!yearly && !finance) UsageCard(
            s, cycle,
            onSync = { vm.sync(s.service.id) { n -> scope.launch { snackbar.showSnackbar(context.getString(R.string.detail_synced, n)) } } },
            onAddManual = { showManual = true },
            onFillPhone = { showPhoneDays = true },
            onToggleNoUsage = { vm.setNoUsage(cycle.id, it) },
            onDeleteRecord = { vm.deleteUsage(it) },
        )

        if (!yearly && !finance) s.score?.let { WhyCard(it, cycle, showModel = mode == ResearchMode.SHOW_SCORE && s.survey != null) }

        if (finance) TinyLabel(stringResource(R.string.feat_scope_note))
        else if (yearlyStorage || yearlyAi) TinyLabel(stringResource(R.string.edit_yearly_note))
        GhostButton(stringResource(R.string.action_edit), onEdit)
    }

    if (showFeatures) {
        state?.let { s ->
            s.current?.let { cy ->
                FeatureValueDialog(s.features, onDismiss = { showFeatures = false }) { vm.saveFeatures(cy.id, it); showFeatures = false }
            }
        }
    }

    if (showAi) {
        state?.let { s ->
            s.current?.let { cy ->
                AiQuotaDialog(s.aiQuota, onDismiss = { showAi = false }) { vm.saveAiQuota(cy.id, it); showAi = false }
            }
        }
    }

    if (showStorage) {
        state?.let { s ->
            s.current?.let { cy ->
                StorageDialog(s.storage, onDismiss = { showStorage = false }) { vm.saveStorage(cy.id, it); showStorage = false }
            }
        }
    }

    if (showPhoneDays) {
        state?.let { s ->
            s.current?.let { cy ->
                PhoneDaysDialog(cy, s.usage, s.today, onDismiss = { showPhoneDays = false }) { days ->
                    vm.savePhoneDays(cy.id, days)
                    showPhoneDays = false
                }
            }
        }
    }

    if (showManual) {
        state?.current?.let { cy ->
            ManualUsageDialog(cy, onDismiss = { showManual = false }) { hours, device, from, to, comp ->
                vm.addManualUsage(cy.id, hours, device, from, to, comp)
                showManual = false
            }
        }
    }
}
