package com.example.subsscription.ui.screens.dashboard

import com.example.subsscription.data.UserCard
import com.example.subsscription.data.ProfileSession
import com.example.subsscription.data.Repository
import com.example.subsscription.data.SettingsStore
import com.example.subsscription.data.db.ParticipantEntity
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.ui.common.BaseViewModel
import com.example.subsscription.ui.common.ServiceRow
import com.example.subsscription.ui.common.serviceRows
import com.example.subsscription.ui.common.unreadCount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

/** หน้าภาพรวม: ค่าใช้จ่ายรวม รายการบริการ และงานที่ต้องทำ (ใช้งานได้แม้ยังไม่มีคะแนน) */
class DashboardViewModel(
    private val repo: Repository,
    settings: SettingsStore,
    private val profile: ProfileSession,
    appScope: CoroutineScope,
) : BaseViewModel(appScope) {

    val rows: StateFlow<List<ServiceRow>> = repo.serviceRows().state(emptyList())
    /** เลขบนกระดิ่ง: เฉพาะที่ยังไม่ได้เปิดอ่าน */
    val unread: StateFlow<Int> = combine(repo.serviceRows(), profile.readAlerts) { r, read -> unreadCount(r, read) }.state(0)
    val researchMode: StateFlow<ResearchMode> = settings.researchMode.state(ResearchMode.HIDE_SCORE)
    val userCard: StateFlow<UserCard> = profile.userCard.state(UserCard())
    val participant: StateFlow<ParticipantEntity?> = repo.participant.state(null)
    /** บริการที่เลือกไว้ตอนเริ่มต้นแต่ยังไม่ได้กรอกค่าใช้จ่าย */
    val pendingPicks: StateFlow<Set<String>> = profile.pendingPicks.state(emptySet())

    /** เอาออกจากรายการรอกรอกเท่านั้น เพิ่มใหม่ได้จากปุ่ม + */
    fun removePick(id: String) = write { profile.removePendingPick(id) }
    fun clearPicks() = write { profile.setPendingPicks(emptySet()) }

    fun hasUsageAccess() = repo.hasUsageAccess()
    fun onResume() = write { repo.recordUsageAccessIfGranted(); repo.refreshScope() }
}
