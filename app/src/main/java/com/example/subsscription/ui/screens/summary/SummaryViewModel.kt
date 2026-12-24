package com.example.subsscription.ui.screens.summary

import com.example.subsscription.data.Repository
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.RenewalOutcomeEntity
import com.example.subsscription.data.db.ServiceEntity
import com.example.subsscription.ui.common.BaseViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** สรุปค่าใช้จ่ายทุกรอบบิลที่บันทึก พร้อมผลติดตาม (ไม่มีหน้า "ประหยัดแล้ว") */
class SummaryViewModel(repo: Repository, appScope: CoroutineScope) : BaseViewModel(appScope) {
    val services: StateFlow<List<ServiceEntity>> = repo.services.state(emptyList())
    val cycles: StateFlow<List<BillingCycleEntity>> = repo.cycles.state(emptyList())
    val outcomes: StateFlow<List<RenewalOutcomeEntity>> = repo.outcomes.state(emptyList())
}
