package com.example.subsscription.ui.screens.settings

import com.example.subsscription.data.ProfileSession
import com.example.subsscription.data.UserCard
import com.example.subsscription.data.Repository
import com.example.subsscription.data.SettingsStore
import com.example.subsscription.data.db.ParticipantEntity
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.ui.common.BaseViewModel
import com.example.subsscription.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** ตั้งค่า: ธีม สิทธิ์ โหมดวิจัย และข้อมูลเวอร์ชัน/โมเดลเพื่อตรวจย้อนกลับ */
class SettingsViewModel(
    private val repo: Repository,
    private val settings: SettingsStore,
    profile: ProfileSession,
    appScope: CoroutineScope,
) : BaseViewModel(appScope) {

    val userCard: StateFlow<UserCard> = profile.userCard.state(UserCard())
    val participant: StateFlow<ParticipantEntity?> = repo.participant.state(null)
    val researchMode: StateFlow<ResearchMode> = settings.researchMode.state(ResearchMode.HIDE_SCORE)
    val theme: StateFlow<ThemeMode> = settings.theme.state(ThemeMode.SYSTEM)
    val modelVersion: String? get() = repo.model?.version

    fun hasUsageAccess() = repo.hasUsageAccess()
    fun onResume() = write { repo.recordUsageAccessIfGranted() }
    fun setResearchMode(m: ResearchMode) = write { settings.setResearchMode(m) }
    fun setTheme(m: ThemeMode) = write { settings.setTheme(m) }
}
