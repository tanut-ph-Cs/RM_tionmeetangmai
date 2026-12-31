package com.example.subsscription.ui.screens.editservice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.subsscription.R
import com.example.subsscription.data.CycleForm
import com.example.subsscription.data.ServiceForm
import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.domain.CatalogService
import com.example.subsscription.domain.CostSource
import com.example.subsscription.domain.Currencies
import com.example.subsscription.domain.ForeignAmount
import com.example.subsscription.domain.ImageReceipt
import com.example.subsscription.domain.ReceiptParser
import com.example.subsscription.domain.Schedule
import com.example.subsscription.domain.ServiceCatalog
import com.example.subsscription.domain.ServiceCategory
import com.example.subsscription.domain.StudyConfig
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.CheckRow
import com.example.subsscription.ui.components.ChoiceChips
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.components.DateField
import com.example.subsscription.ui.components.ExtractChip
import com.example.subsscription.ui.components.FieldLabel
import com.example.subsscription.ui.components.FloatingBarSpace
import com.example.subsscription.ui.components.GhostButton
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.PageTitle
import com.example.subsscription.ui.components.PeachButton
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.label
import com.example.subsscription.ui.money
import com.example.subsscription.ui.plain
import com.example.subsscription.ui.pretty
import com.example.subsscription.ui.theme.Ws
import java.time.LocalDate

private const val CUSTOM = "custom"

/**
 * เพิ่มบริการ (แท็บ +) และแก้ไขบริการ
 * ข้อความใบเสร็จสกัดในเครื่องด้วย Regex แล้วกรอกให้ ผู้ใช้ต้องตรวจก่อนกดบันทึก (ข้อ 8)
 */
@Composable
fun EditServiceScreen(
    serviceId: Long?,
    sharedReceiptText: String?,
    onBack: (() -> Unit)?,
    onSaved: (Long) -> Unit,
    initialCatalogId: String? = null,
    onDeleted: () -> Unit = {},
    onEmailImport: (() -> Unit)? = null,
    vm: EditServiceViewModel = viewModel(factory = AppViewModelFactory),
) {
    val c = Ws.colors
    var catalogId by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(ServiceCategory.VIDEO) }
    var pkg by rememberSaveable { mutableStateOf("") }
    var plan by rememberSaveable { mutableStateOf("") }
    var startDate by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var amount by rememberSaveable { mutableStateOf("") }
    var period by rememberSaveable { mutableStateOf(BillingPeriod.MONTHLY) }
    var currency by rememberSaveable { mutableStateOf(Currencies.BAHT) }
    var rate by rememberSaveable { mutableStateOf("") }
    var rateDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    // true = ผู้ใช้กรอกเองหรือเป็นอัตราที่บันทึกไว้ → ไม่ดึงมาทับ
    var rateKept by rememberSaveable { mutableStateOf(false) }
    var rateStatus by remember { mutableStateOf(RateStatus.IDLE) }
    var discount by rememberSaveable { mutableStateOf("") }
    var free by rememberSaveable { mutableStateOf(false) }
    var shared by rememberSaveable { mutableStateOf(false) }
    var separable by rememberSaveable { mutableStateOf(false) }
    var bundle by rememberSaveable { mutableStateOf(false) }
    var source by rememberSaveable { mutableStateOf(CostSource.MANUAL) }
    var receipt by rememberSaveable { mutableStateOf("") }
    var gotService by rememberSaveable { mutableStateOf(false) }
    var gotAmount by rememberSaveable { mutableStateOf(false) }
    var gotDate by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var originalName by rememberSaveable { mutableStateOf("") }

    fun applyCatalog(id: String?) {
        catalogId = id
        ServiceCatalog.all.firstOrNull { it.id == id }?.let { name = it.displayName; category = it.category; pkg = it.packageName.orEmpty() }
    }

    fun pickCurrency(code: String) {
        if (code == currency) return
        if (code == Currencies.BAHT) amount = "" // ยอดเดิมเป็นเงินต่างประเทศ ห้ามค้างให้กลายเป็นบาท
        currency = code; rate = ""; rateDate = null; rateKept = false; rateStatus = RateStatus.IDLE
    }

    fun setForeign(f: ForeignAmount) { pickCurrency(f.currency); amount = f.value.plain() }

    fun onReceipt(text: String) {
        receipt = text
        val r = ReceiptParser.parse(text)
        r.service?.let { applyCatalog(it.id) }
        val foreign = if (r.amount == null) ReceiptParser.findForeignAmount(text) else null
        r.amount?.let { pickCurrency(Currencies.BAHT); amount = it.plain() }
        foreign?.let(::setForeign)
        r.date?.let { startDate = it }
        ReceiptParser.findPeriod(text)?.let { startDate = it.first; period = it.second }
        if (ReceiptParser.hasYearlyPrice(text)) period = BillingPeriod.YEARLY
        gotService = r.service != null; gotAmount = r.amount != null || foreign != null; gotDate = r.date != null
        if (!r.isEmpty) source = CostSource.RECEIPT_PARSED
    }

    fun onImage(r: ImageReceipt) {
        r.service?.let { applyCatalog(it.id) }
        // หลายยอด/ไม่พบยอด → ล้างช่อง ไม่ปล่อยยอดเก่าค้างให้เข้าใจผิดว่าอ่านมาจากภาพนี้
        pickCurrency(Currencies.BAHT)
        amount = r.amounts.singleOrNull()?.plain().orEmpty()
        r.foreign?.let(::setForeign)
        r.date?.let { startDate = it }
        if (!r.isEmpty) source = CostSource.RECEIPT_PARSED
    }

    var found by remember { mutableStateOf<List<CatalogService>>(emptyList()) }
    LaunchedEffect(serviceId) { if (serviceId == null) found = vm.foundInDevice() }
    LaunchedEffect(initialCatalogId) { if (serviceId == null && initialCatalogId != null) applyCatalog(initialCatalogId) }
    LaunchedEffect(sharedReceiptText) { if (!sharedReceiptText.isNullOrBlank()) onReceipt(sharedReceiptText) }
    LaunchedEffect(serviceId) {
        if (serviceId == null) return@LaunchedEffect
        val (s, cy) = vm.load(serviceId) ?: return@LaunchedEffect
        catalogId = ServiceCatalog.all.firstOrNull { it.packageName == s.packageName && it.displayName == s.name }?.id ?: CUSTOM
        name = s.name; originalName = s.name; category = s.category; pkg = s.packageName.orEmpty(); plan = s.planName
        free = s.isFreeOrTrial; shared = s.isSharedAccount; separable = s.sharedCostSeparable; bundle = s.isBundleInseparable
        cy?.let {
            period = s.billingCycle; startDate = it.startDate
            if (it.originalAmount != null && it.originalCurrency != null) {
                currency = it.originalCurrency; amount = it.originalAmount.plain(); rate = it.fxRate?.plain().orEmpty(); rateKept = true
            } else amount = it.amountPaidByUser.plain()
            discount = if (it.discount > 0) it.discount.money().replace(",", "") else ""; source = it.source
        }
    }

    LaunchedEffect(currency, startDate, rateKept) {
        if (currency == Currencies.BAHT || rateKept) return@LaunchedEffect
        rateStatus = RateStatus.LOADING
        val r = vm.rate(currency, startDate)
        if (r != null) { rate = r.rate.plain(); rateDate = r.date }
        rateStatus = if (r == null) RateStatus.FAILED else RateStatus.IDLE
    }

    ScreenColumn(bottomSpace = FloatingBarSpace) {
        when {
            serviceId != null -> HeaderBack(stringResource(R.string.edit_title_edit), originalName, onBack ?: {})
            onBack != null -> HeaderBack(stringResource(R.string.add_title2), null, onBack)
            else -> PageTitle(stringResource(R.string.add_title2))
        }

        if (serviceId == null) {
            WsBox(spacing = 12.dp) {
                FieldLabel(stringResource(R.string.add_found_title))
                if (found.isNotEmpty()) {
                    ChoiceChips(found.map { it.id }, catalogId, { id -> found.firstOrNull { it.id == id }?.displayName.orEmpty() }, ::applyCatalog)
                }
                TinyLabel(stringResource(if (found.isEmpty()) R.string.add_found_none else R.string.add_found_note))
            }
            if (onEmailImport != null) {
                WsBox(spacing = 12.dp) {
                    FieldLabel(stringResource(R.string.email_card_title))
                    TinyLabel(stringResource(R.string.email_card_note))
                    GhostButton(stringResource(R.string.email_card_button), onEmailImport)
                }
            }
            ImageReceiptCard(vm, ::onImage) { amount = it.plain() }
            WsBox(spacing = 12.dp) {
                WsTextField(receipt, ::onReceipt, stringResource(R.string.receipt_label2),
                    hint = stringResource(R.string.receipt_inline_hint), singleLine = false, minLines = 3, dashed = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExtractChip(stringResource(R.string.receipt_got_service), gotService)
                    ExtractChip(stringResource(R.string.receipt_got_amount), gotAmount)
                    ExtractChip(stringResource(R.string.receipt_got_date), gotDate)
                }
                TinyLabel(stringResource(R.string.receipt_check))
            }
        }

        WsBox(spacing = 14.dp) {
            FieldLabel(stringResource(R.string.edit_pick_service))
            ChoiceChips(
                ServiceCatalog.enabled().map { it.id } + CUSTOM, catalogId,
                { id -> ServiceCatalog.all.firstOrNull { it.id == id }?.displayName ?: stringResource(R.string.edit_custom) },
                { if (it == CUSTOM) catalogId = CUSTOM else applyCatalog(it) },
            )
            WsTextField(name, { name = it }, stringResource(R.string.edit_name))
            if (catalogId == CUSTOM || (catalogId == null && name.isNotBlank())) {
                FieldLabel(stringResource(R.string.edit_category))
                ChoiceChips(ServiceCategory.entries, category, { stringResource(it.label()) }, { category = it })
                WsTextField(pkg, { pkg = it.trim() }, stringResource(R.string.edit_package), supporting = stringResource(R.string.edit_package_hint))
            }
            WsTextField(plan, { plan = it }, stringResource(R.string.edit_plan), hint = stringResource(R.string.edit_plan_hint))
            FieldLabel(stringResource(R.string.edit_period))
            ChoiceChips(BillingPeriod.entries, period, { stringResource(it.label()) }, { period = it })
            if (period == BillingPeriod.YEARLY) TinyLabel(stringResource(R.string.edit_yearly_note))
            FieldLabel(stringResource(R.string.edit_currency))
            ChoiceChips(Currencies.all, currency, { it }, ::pickCurrency)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WsTextField(amount, { amount = it },
                    if (currency == Currencies.BAHT) stringResource(R.string.stat_cost) + " (฿)" else stringResource(R.string.fx_amount_label, currency), Modifier.weight(1f), number = true)
                DateField(stringResource(R.string.edit_start_date), startDate, { startDate = it }, Modifier.weight(1f))
            }
            RateFields(currency, amount.replace(",", "").toDoubleOrNull(), rate, rateDate, rateStatus) { rate = it; rateKept = true; rateDate = null; rateStatus = RateStatus.IDLE }
            TinyLabel(stringResource(R.string.edit_amount_hint))
            TinyLabel(stringResource(R.string.edit_cycle_preview, Schedule.cycleEnd(startDate, period).pretty(), Schedule.renewalDate(startDate, period).pretty()))
            WsTextField(discount, { discount = it }, stringResource(R.string.edit_discount), number = true)
        }

        WsBox(spacing = 2.dp) {
            FieldLabel(stringResource(R.string.add_section_flags))
            CheckRow(stringResource(R.string.edit_free), free, { free = it })
            CheckRow(stringResource(R.string.edit_shared), shared, { shared = it })
            if (shared) CheckRow(stringResource(R.string.edit_shared_separable), separable, { separable = it })
            CheckRow(stringResource(R.string.edit_bundle), bundle, { bundle = it })
        }

        val scopeReason = when {
            period == BillingPeriod.YEARLY -> R.string.reason_yearly
            free -> R.string.reason_free
            category !in StudyConfig.ENABLED_CATEGORIES -> R.string.reason_category
            bundle -> R.string.reason_bundle
            shared && !separable -> R.string.reason_shared
            else -> null
        }
        scopeReason?.let { Text(stringResource(R.string.edit_scope_note, stringResource(it)), color = c.warn) }
        error?.let { Text(stringResource(it), color = c.bad) }

        CtaButton(stringResource(R.string.action_save), {
            val amt = amount.replace(",", "").toDoubleOrNull()
            val fx = rate.toDoubleOrNull()
            val foreign = if (currency == Currencies.BAHT || amt == null) null else ForeignAmount(amt, currency)
            val disc = discount.replace(",", "").ifBlank { "0" }.toDoubleOrNull()
            error = when {
                name.isBlank() -> R.string.edit_error_name
                amt == null || amt < 0 || disc == null || disc < 0 -> R.string.edit_error_amount
                foreign != null && (fx == null || fx <= 0) -> R.string.fx_error
                else -> null
            }
            if (error == null) {
                vm.saveService(
                    serviceId,
                    ServiceForm(name, category, pkg, plan, free, shared, shared && separable, bundle, period),
                    CycleForm(startDate, foreign?.toBaht(fx!!) ?: amt!!, disc!!, source, foreign, if (foreign != null) fx else null),
                ) { id ->
                    catalogId?.let { vm.removePendingPick(it) }
                    onSaved(id)
                }
            }
        })
        if (serviceId != null) PeachButton(stringResource(R.string.lbl_delete_service), { confirmDelete = true })
    }

    if (confirmDelete && serviceId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.detail_delete_title)) },
            text = { Text(stringResource(R.string.detail_delete_body)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.deleteService(serviceId, onDeleted) }) {
                    Text(stringResource(R.string.action_delete), color = c.bad)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
