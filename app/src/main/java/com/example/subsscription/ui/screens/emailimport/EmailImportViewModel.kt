package com.example.subsscription.ui.screens.emailimport

import android.content.Intent
import com.example.subsscription.data.CycleForm
import com.example.subsscription.data.BahtRate
import com.example.subsscription.data.ExchangeRates
import com.example.subsscription.data.GoogleAccess
import com.example.subsscription.data.GoogleError
import com.example.subsscription.data.GoogleException
import com.example.subsscription.data.GmailReader
import com.example.subsscription.data.ProfileSession
import com.example.subsscription.data.Repository
import com.example.subsscription.data.ServiceForm
import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.domain.CatalogService
import com.example.subsscription.domain.CostSource
import com.example.subsscription.domain.ForeignAmount
import com.example.subsscription.domain.ServiceCatalog
import com.example.subsscription.ui.common.BaseViewModel
import com.example.subsscription.ui.plain
import com.example.subsscription.usage.InstalledServices
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** ใบเสร็จที่พบ 1 รายการ — ผู้ใช้แก้ราคา/วันที่ และเลือกว่าจะเพิ่มหรือไม่ */
data class FoundItem(
    val service: CatalogService,
    val amount: String,
    val date: LocalDate,
    val selected: Boolean,
    val foreign: ForeignAmount? = null,
    val rate: BahtRate? = null,
    val credited: Boolean = false,
    val period: BillingPeriod = BillingPeriod.MONTHLY,
) {
    /** ยอดบาทที่แปลงให้ — ถ้าผู้ใช้แก้เป็นยอดอื่น ถือว่าเป็นยอดบาทจริงจากบัตร */
    val estimate: Double? get() = rate?.let { foreign?.toBaht(it.rate) }
    val usesEstimate get() = estimate != null && amountValue == estimate
    val amountValue: Double? get() = amount.replace(",", "").toDoubleOrNull()?.takeIf { it >= 0 }
}

data class EmailImportState(
    val choices: List<CatalogService> = emptyList(),
    val installed: Set<String> = emptySet(),
    val picked: Set<String> = emptySet(),
    /** ชื่อบริการที่กำลังค้น, null = ไม่ได้ค้นอยู่ */
    val searching: String? = null,
    /** null = ยังไม่ได้ค้น */
    val results: List<FoundItem>? = null,
    val notFound: List<String> = emptyList(),
    val error: GoogleError? = null,
    val saving: Boolean = false,
) {
    val toAdd get() = results.orEmpty().filter { it.selected }
    val canAdd get() = !saving && toAdd.isNotEmpty() && toAdd.all { it.amountValue != null }
}

/** เลือกแอป → ค้นใบเสร็จใน Gmail → ตรวจ/แก้/เลือก → บันทึก (ไม่บันทึกอะไรจนกว่าผู้ใช้จะกดยืนยัน) */
class EmailImportViewModel(
    private val repo: Repository,
    private val profile: ProfileSession,
    installedServices: InstalledServices,
    private val gmail: GmailReader,
    private val rates: ExchangeRates,
    appScope: CoroutineScope,
) : BaseViewModel(appScope) {

    private val _state = MutableStateFlow(EmailImportState())
    val state: StateFlow<EmailImportState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        viewModelScope.launch {
            val added = repo.services.first()
            val choices = ServiceCatalog.enabled().filter { c -> added.none { ServiceCatalog.find(it.name, it.packageName) == c || it.name == c.displayName } }
            val here = installedServices.installedIds(choices)
            _state.update { it.copy(choices = choices.sortedByDescending { c -> c.id in here }, installed = here, picked = here) }
        }
    }

    fun toggle(id: String) = _state.update { it.copy(picked = if (id in it.picked) it.picked - id else it.picked + id) }
    fun edit(item: FoundItem) = _state.update { s -> s.copy(results = s.results?.map { if (it.service.id == item.service.id) item else it }) }
    fun searchAgain() = _state.update { it.copy(results = null, notFound = emptyList(), error = null) }

    /** @param onConsent เปิดหน้าขออนุญาตของ Google (ครั้งแรกของแต่ละบัญชี) */
    fun start(accountName: String, onConsent: (GoogleAccess.NeedsConsent) -> Unit) = run { search(gmail.requestAccess(accountName), onConsent) }
    fun consentResult(data: Intent?) = run { search(gmail.accessFromConsent(data)) { throw GoogleException(GoogleError.DENIED) } }

    private fun run(block: suspend () -> Unit) {
        if (job?.isActive == true) return
        _state.update { it.copy(error = null) }
        job = viewModelScope.launch {
            try {
                block()
            } catch (e: GoogleException) {
                _state.update { it.copy(error = e.error) }
            } finally {
                _state.update { it.copy(searching = null) }
            }
        }
    }

    private suspend fun search(access: GoogleAccess, onConsent: (GoogleAccess.NeedsConsent) -> Unit) = when (access) {
        is GoogleAccess.NeedsConsent -> onConsent(access)
        is GoogleAccess.Granted -> {
            val found = mutableListOf<FoundItem>()
            val missing = mutableListOf<String>()
            val s = _state.value
            for (svc in s.choices.filter { it.id in s.picked }) {
                _state.update { it.copy(searching = svc.displayName) }
                val r = gmail.findReceipt(access, svc)
                if (r == null) missing += svc.displayName
                else {
                    val rate = r.foreignAmount?.let { rates.toBaht(it.currency, r.date) }
                    val estimate = rate?.let { r.foreignAmount.toBaht(it.rate) }
                    found += FoundItem(
                        // ยอดที่แปลงให้เป็นแค่ประมาณ จึงกรอกให้แต่ไม่ติ๊ก ผู้ใช้ต้องเลือกเอง
                        svc, (r.amount ?: estimate)?.plain().orEmpty(), r.date, selected = r.amount != null && !r.credited,
                        foreign = r.foreignAmount, rate = rate, credited = r.credited, period = r.period,
                    )
                }
            }
            _state.update { it.copy(results = found, notFound = missing) }
        }
    }

    fun save(onDone: () -> Unit) {
        val s = _state.value
        if (!s.canAdd) return
        _state.update { it.copy(saving = true) }
        write {
            for (i in s.toAdd) {
                repo.addService(
                    ServiceForm(i.service.displayName, i.service.category, i.service.packageName, "", false, false, false, false, i.period),
                    CycleForm(
                        i.date, i.amountValue!!, 0.0, CostSource.RECEIPT_PARSED,
                        foreign = i.foreign.takeIf { i.usesEstimate }, fxRate = i.rate?.rate.takeIf { i.usesEstimate },
                    ),
                )
                profile.removePendingPick(i.service.id)
            }
            onDone()
        }
    }
}
