package com.example.subsscription.usage

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.subsscription.domain.CatalogService

/**
 * ตรวจว่าแอปของบริการในรายการ (whitelist) ติดตั้งอยู่ในเครื่องหรือไม่ เพื่อช่วยติ๊กให้ตอนเลือกบริการ
 * - ถามเฉพาะ package ใน ServiceCatalog (ประกาศไว้ใน <queries>) ไม่ได้ดูรายชื่อแอปทั้งเครื่อง
 * - "ติดตั้งแอป" ไม่เท่ากับ "สมัครสมาชิกแบบเสียเงิน" ผู้ใช้ต้องยืนยันเองเสมอ
 * - ไม่อ่านอีเมล/SMS/บัญชีธนาคารเพื่อหาการสมัครสมาชิก (สรุปเค้าโครง ข้อ 3)
 */
class InstalledServices(private val context: Context) {
    fun installedIds(catalog: List<CatalogService>): Set<String> =
        catalog.filter { it.packageName != null && isInstalled(it.packageName) }.map { it.id }.toSet()

    private fun isInstalled(pkg: String): Boolean = try {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION") pm.getPackageInfo(pkg, 0)
        }
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}
