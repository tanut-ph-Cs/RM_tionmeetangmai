package com.example.subsscription.ui.screens.notifications

import com.example.subsscription.data.ProfileSession
import com.example.subsscription.data.Repository
import com.example.subsscription.ui.common.BaseViewModel
import com.example.subsscription.ui.common.ServiceRow
import com.example.subsscription.ui.common.serviceRows
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** หน้าแจ้งเตือน: ใกล้ครบกำหนด / ถึงเวลาตอบแบบประเมิน / ถึงเวลาติดตามผล */
class NotificationsViewModel(repo: Repository, private val profile: ProfileSession, appScope: CoroutineScope) : BaseViewModel(appScope) {
    val rows: StateFlow<List<ServiceRow>> = repo.serviceRows().state(emptyList())

    /** เปิดหน้านี้ = อ่านแล้ว เลขบนกระดิ่งจึงหาย รายการยังอยู่ในหน้านี้จนกว่าจะทำเสร็จหรือเลยกำหนด */
    fun markRead(keys: Set<String>) = write { profile.setReadAlerts(keys) }
}
