package com.example.subsscription.ui.screens.editservice

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.example.subsscription.data.CycleForm
import com.example.subsscription.data.BahtRate
import com.example.subsscription.data.ExchangeRates
import com.example.subsscription.data.ImageTextReader
import com.example.subsscription.data.Repository
import com.example.subsscription.data.ServiceForm
import com.example.subsscription.data.ProfileSession
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.ServiceEntity
import com.example.subsscription.domain.CatalogService
import com.example.subsscription.domain.ImageReceipt
import com.example.subsscription.domain.ImageReceipts
import com.example.subsscription.domain.ServiceCatalog
import com.example.subsscription.ui.common.BaseViewModel
import com.example.subsscription.usage.InstalledServices
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** เพิ่ม/แก้ไขบริการและรอบบิลปัจจุบัน */
class EditServiceViewModel(
    private val repo: Repository,
    private val profile: ProfileSession,
    private val installed: InstalledServices,
    private val images: ImageTextReader,
    private val rates: ExchangeRates,
    appScope: CoroutineScope,
) : BaseViewModel(appScope) {

    /**
     * บริการที่พบแอปติดตั้งในเครื่องและยังไม่ได้เพิ่ม (ตรวจเฉพาะรายการ whitelist)
     * ช่วยกรอกชื่อและแอปให้เท่านั้น ราคาต้องกรอกเองหรือวางใบเสร็จ — ติดตั้งแอปไม่ได้แปลว่าจ่ายเงิน
     */
    suspend fun foundInDevice(): List<CatalogService> {
        val added = repo.services.first()
        val ids = installed.installedIds(ServiceCatalog.enabled())
        return ServiceCatalog.enabled().filter { c -> c.id in ids && added.none { ServiceCatalog.find(it.name, it.packageName) == c || it.name == c.displayName } }
    }

    suspend fun rate(currency: String, on: LocalDate): BahtRate? = rates.toBaht(currency, on)

    /** อ่านภาพหน้าจอรายการจ่ายเงินที่ผู้ใช้เลือก, null = เปิดหรืออ่านภาพไม่ได้ */
    suspend fun readImage(uri: Uri): Pair<Bitmap, ImageReceipt>? = try {
        val r = images.read(uri)
        r.bitmap to ImageReceipts.parse(r.text, LocalDate.now())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("WorthImage", "read failed: ${e.javaClass.simpleName}") // ไม่ log ข้อความในภาพ
        null
    }

    /** บริการกับรอบบิลล่าสุด สำหรับเติมฟอร์มตอนแก้ไข */
    suspend fun load(serviceId: Long): Pair<ServiceEntity, BillingCycleEntity?>? {
        val s = repo.getService(serviceId) ?: return null
        return s to repo.latestCycle(serviceId)
    }

    fun saveService(id: Long?, form: ServiceForm, cycle: CycleForm, onDone: (Long) -> Unit) = write {
        if (id == null) onDone(repo.addService(form, cycle)) else {
            repo.updateService(id, form, cycle); onDone(id)
        }
    }

    fun deleteService(id: Long, onDone: () -> Unit) = write { repo.deleteService(id); onDone() }

    /** เอาออกจากรายการ "เลือกไว้แต่ยังไม่กรอกค่าใช้จ่าย" ในหน้าภาพรวม */
    fun removePendingPick(id: String) = write { profile.removePendingPick(id) }
}
