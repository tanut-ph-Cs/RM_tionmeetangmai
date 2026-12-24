package com.example.subsscription.ui.screens.notifications

import com.example.subsscription.data.Repository
import com.example.subsscription.ui.common.BaseViewModel
import com.example.subsscription.ui.common.ServiceRow
import com.example.subsscription.ui.common.serviceRows
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** หน้าแจ้งเตือน: ใกล้ครบกำหนด / ถึงเวลาตอบแบบประเมิน / ถึงเวลาติดตามผล */
class NotificationsViewModel(repo: Repository, appScope: CoroutineScope) : BaseViewModel(appScope) {
    val rows: StateFlow<List<ServiceRow>> = repo.serviceRows().state(emptyList())
}
