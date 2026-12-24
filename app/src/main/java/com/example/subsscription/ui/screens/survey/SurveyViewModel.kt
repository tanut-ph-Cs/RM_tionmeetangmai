package com.example.subsscription.ui.screens.survey

import com.example.subsscription.data.Repository
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.RenewalOutcomeEntity
import com.example.subsscription.data.db.ServiceEntity
import com.example.subsscription.data.db.ValueSurveyEntity
import com.example.subsscription.ui.common.BaseViewModel
import kotlinx.coroutines.CoroutineScope

/** แบบประเมินก่อนต่ออายุ และแบบติดตามผลหลังครบกำหนด (ข้อ 11, 12) */
class SurveyViewModel(private val repo: Repository, appScope: CoroutineScope) : BaseViewModel(appScope) {

    suspend fun loadCycle(cycleId: Long): Pair<ServiceEntity, BillingCycleEntity>? {
        val c = repo.getCycle(cycleId) ?: return null
        val s = repo.getService(c.serviceId) ?: return null
        return s to c
    }

    fun saveSurvey(s: ValueSurveyEntity, onDone: () -> Unit) = write { repo.saveSurvey(s); onDone() }
    fun saveOutcome(o: RenewalOutcomeEntity, onDone: () -> Unit) = write { repo.saveOutcome(o); onDone() }
}
