package com.example.subsscription.ui.screens.detail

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
    val today: LocalDate,
)

/** รายละเอียดบริการ + คะแนน + ชั่วโมงใช้งาน + งานตามโปรโตคอล (แบบประเมิน/ติดตามผล/รอบถัดไป) */
@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModel(
    private val repo: Repository,
    settings: SettingsStore,
    appScope: CoroutineScope,
) : BaseViewModel(appScope) {

    val researchMode: StateFlow<ResearchMode> = settings.researchMode.state(ResearchMode.HIDE_SCORE)

    fun detail(serviceId: Long): Flow<DetailState?> =
        combine(repo.service(serviceId), repo.cyclesFor(serviceId)) { s, cs -> s to cs }
            .flatMapLatest { (s, cs) ->
                if (s == null) return@flatMapLatest flowOf(null)
                val current = cs.maxByOrNull { it.cycleIndex }
                val usageFlow = current?.let { repo.usageFor(it.id) } ?: flowOf(emptyList())
                combine(usageFlow, repo.surveys, repo.outcomes) { usage, surveys, outcomes ->
                    val today = LocalDate.now()
                    DetailState(
                        service = s, cycles = cs, current = current, usage = usage,
                        survey = current?.let { c -> surveys.firstOrNull { it.cycleId == c.id } },
                        outcome = current?.let { c -> outcomes.firstOrNull { it.cycleId == c.id } },
                        score = current?.let { repo.evaluate(s, it, usage, today) },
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

    fun deleteUsage(id: Long) = write { repo.deleteUsage(id) }
    fun setNoUsage(cycleId: Long, v: Boolean) = write { repo.setConfirmedNoUsage(cycleId, v) }
    fun nextCycle(serviceId: Long, amount: Double) = write { repo.addNextCycle(serviceId, amount, 0.0) }

    /** บันทึกผลคำนวณ (ทั้ง OK และสถานะอื่น) เพื่อตรวจสอบย้อนกลับ */
    fun persistScore(cycleId: Long, o: ScoreOutcome) = write { repo.persistScore(cycleId, o) }
}
