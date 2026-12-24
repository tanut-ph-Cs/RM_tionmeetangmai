package com.example.subsscription.ui.screens.calendar

import com.example.subsscription.data.Repository
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.ServiceEntity
import com.example.subsscription.ui.common.BaseViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** ปฏิทินตัดเงิน: วันครบกำหนดของทุกรอบบิล และวันเปิดแบบประเมิน */
class CalendarViewModel(repo: Repository, appScope: CoroutineScope) : BaseViewModel(appScope) {
    val services: StateFlow<List<ServiceEntity>> = repo.services.state(emptyList())
    val cycles: StateFlow<List<BillingCycleEntity>> = repo.cycles.state(emptyList())
}
