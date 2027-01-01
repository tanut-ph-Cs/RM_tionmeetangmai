package com.example.subsscription.ui.screens.detail

import com.example.subsscription.domain.FeatureItem
import com.example.subsscription.domain.AiQuota
import com.example.subsscription.data.db.AiQuotaEntity
import com.example.subsscription.domain.StorageUsage
import com.example.subsscription.domain.StorageSource
import com.example.subsscription.data.db.StorageUsageEntity
import com.example.subsscription.data.GoogleException
import com.example.subsscription.data.GoogleError
import com.example.subsscription.data.GoogleAccess
import com.example.subsscription.data.DriveQuotaReader
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.lifecycle.viewModelScope
import android.content.Intent
import com.example.subsscription.data.Repository
import com.example.subsscription.data.SettingsStore
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.RenewalOutcomeEntity
import com.example.subsscription.data.db.ServiceEntity
import com.example.subsscription.data.db.UsageRecordEntity
import com.example.subsscription.data.db.ValueSurveyEntity
import com.example.subsscription.domain.Completeness
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.domain.ScoreOutcome
import com.example.subsscription.ui.common.BaseViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

data class DetailState(
    val service: ServiceEntity,
    val cycles: List<BillingCycleEntity>,
    val current: BillingCycleEntity?,
    val usage: List<UsageRecordEntity>,
    val survey: ValueSurveyEntity?,
    val outcome: RenewalOutcomeEntity?,
    val score: ScoreOutcome?,
    val storage: StorageUsageEntity?,
    val aiQuota: AiQuotaEntity?,
    val features: List<FeatureItem>,
    val today: LocalDate,
)

data class StorageFetch(val busy: Boolean = false, val error: GoogleError? = null)

/** รายละเอียดบริการ + คะแนน + ชั่วโมงใช้งาน + งานตามโปรโตคอล (แบบประเมิน/ติดตามผล/รอบถัดไป) */
@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModel(
    private val repo: Repository,
    settings: SettingsStore,
    private val drive: DriveQuotaReader,
    appScope: CoroutineScope,
) : BaseViewModel(appScope) {

    val researchMode: StateFlow<ResearchMode> = settings.researchMode.state(ResearchMode.HIDE_SCORE)

    fun detail(serviceId: Long): Flow<DetailState?> =
        combine(repo.service(serviceId), repo.cyclesFor(serviceId)) { s, cs -> s to cs }
            .flatMapLatest { (s, cs) ->
                if (s == null) return@flatMapLatest flowOf(null)
                val current = cs.maxByOrNull { it.cycleIndex }
                val usageFlow = current?.let { repo.usageFor(it.id) } ?: flowOf(emptyList())
                val storageFlow = current?.let { repo.storageFor(it.id) } ?: flowOf(null)
                val aiFlow = current?.let { repo.aiQuotaFor(it.id) } ?: flowOf(null)
                val featureFlow = current?.let { repo.featuresFor(it.id) } ?: flowOf(emptyList())
                val extras = combine(storageFlow, aiFlow, featureFlow) { storage, ai, features -> Triple(storage, ai, features) }
                combine(usageFlow, repo.surveys, repo.outcomes, extras) { usage, surveys, outcomes, (storage, ai, features) ->
                    val today = LocalDate.now()
                    DetailState(
                        service = s, cycles = cs, current = current, usage = usage,
                        survey = current?.let { c -> surveys.firstOrNull { it.cycleId == c.id } },
                        outcome = current?.let { c -> outcomes.firstOrNull { it.cycleId == c.id } },
                        score = current?.let { repo.evaluate(s, it, usage, today) },
                        storage = storage,
                        aiQuota = ai,
                        features = features,
                        today = today,
                    )
                }
            }

    /** ดึงเวลาใช้งานจาก UsageStatsManager แล้วคืนจำนวนวันที่บันทึกของบริการนี้ (0 ถ้าล้มเหลว) */
    fun sync(serviceId: Long, onDone: (Int) -> Unit) =
        write { onDone(runCatching { repo.syncUsage()[serviceId] }.getOrNull() ?: 0) }

    fun savePhoneDays(cycleId: Long, days: Map<LocalDate, Double?>) = write { repo.savePhoneDays(cycleId, days) }

    fun addManualUsage(cycleId: Long, hours: Double, device: String, from: LocalDate, to: LocalDate, c: Completeness) =
        write { repo.addManualUsage(cycleId, hours, device, from, to, c) }

    private val _storageFetch = MutableStateFlow(StorageFetch())
    val storageFetch: StateFlow<StorageFetch> = _storageFetch.asStateFlow()

    fun saveFeatures(cycleId: Long, items: List<FeatureItem>) = write { repo.saveFeatures(cycleId, items) }

    fun saveAiQuota(cycleId: Long, q: AiQuota) = write { repo.saveAiQuota(cycleId, q) }

    fun saveStorage(cycleId: Long, u: StorageUsage) = write {
        repo.saveStorage(cycleId, u, StorageSource.MANUAL)
        _storageFetch.value = StorageFetch()
    }

    /** @param onConsent เปิดหน้าขออนุญาตของ Google (ครั้งแรกของแต่ละบัญชี) */
    fun fetchStorage(cycleId: Long, accountName: String, onConsent: (GoogleAccess.NeedsConsent) -> Unit) =
        runFetch(cycleId, onConsent) { drive.requestAccess(accountName) }

    fun storageConsentResult(cycleId: Long, data: Intent?) =
        runFetch(cycleId, { throw GoogleException(GoogleError.DENIED) }) { drive.accessFromConsent(data) }

    private fun runFetch(cycleId: Long, onConsent: (GoogleAccess.NeedsConsent) -> Unit, access: suspend () -> GoogleAccess) {
        if (_storageFetch.value.busy) return
        _storageFetch.value = StorageFetch(busy = true)
        viewModelScope.launch {
            var error: GoogleError? = null
            try {
                when (val a = access()) {
                    is GoogleAccess.NeedsConsent -> onConsent(a)
                    is GoogleAccess.Granted -> repo.saveStorage(cycleId, drive.read(a), StorageSource.GOOGLE_API)
                }
            } catch (e: GoogleException) {
                error = e.error
            } finally {
                _storageFetch.value = StorageFetch(error = error)
            }
        }
    }

    fun deleteUsage(id: Long) = write { repo.deleteUsage(id) }
    fun setNoUsage(cycleId: Long, v: Boolean) = write { repo.setConfirmedNoUsage(cycleId, v) }
    fun nextCycle(serviceId: Long, amount: Double) = write { repo.addNextCycle(serviceId, amount, 0.0) }

    /** บันทึกผลคำนวณ (ทั้ง OK และสถานะอื่น) เพื่อตรวจสอบย้อนกลับ */
    fun persistScore(cycleId: Long, o: ScoreOutcome) = write { repo.persistScore(cycleId, o) }
}
