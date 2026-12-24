package com.example.subsscription.ui.screens.onboarding

import com.example.subsscription.data.Repository
import com.example.subsscription.data.ProfileSession
import com.example.subsscription.domain.ServiceCatalog
import com.example.subsscription.ui.common.BaseViewModel
import com.example.subsscription.usage.InstalledServices
import kotlinx.coroutines.CoroutineScope

/** ขั้นเริ่มต้น: ยินยอมเข้าร่วมวิจัย → เลือกบริการ → ขอสิทธิ์ Usage Access (แยกหน้ากัน ข้อ 6.5) */
class OnboardingViewModel(
    private val repo: Repository,
    private val profile: ProfileSession,
    private val installed: InstalledServices,
    appScope: CoroutineScope,
) : BaseViewModel(appScope) {

    fun giveConsent(participantId: String) = write { repo.giveResearchConsent(participantId) }

    /** แอปในแคตตาล็อกที่ติดตั้งอยู่ในเครื่อง (ตรวจเฉพาะ package ใน whitelist) */
    fun installedCatalogIds(): Set<String> = installed.installedIds(ServiceCatalog.enabled())

    fun setPendingPicks(ids: Set<String>) = write { profile.setPendingPicks(ids) }

    fun hasUsageAccess() = repo.hasUsageAccess()

    fun finishOnboarding() = write {
        repo.recordUsageAccessIfGranted()
        profile.setOnboarded(true)
    }
}
