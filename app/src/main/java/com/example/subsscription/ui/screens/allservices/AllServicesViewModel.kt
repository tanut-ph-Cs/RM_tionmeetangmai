package com.example.subsscription.ui.screens.allservices

import com.example.subsscription.data.Repository
import com.example.subsscription.ui.common.BaseViewModel
import com.example.subsscription.ui.common.ServiceRow
import com.example.subsscription.ui.common.serviceRows
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** หน้าบริการทั้งหมด (กดเพื่อแก้ไข) */
class AllServicesViewModel(repo: Repository, appScope: CoroutineScope) : BaseViewModel(appScope) {
    val rows: StateFlow<List<ServiceRow>> = repo.serviceRows().state(emptyList())
}
