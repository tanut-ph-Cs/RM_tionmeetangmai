package com.example.subsscription.data

import android.content.Context
import android.content.Intent
import com.example.subsscription.domain.StorageUsage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * อ่านขนาดแพ็กและพื้นที่ที่ใช้ของบัญชี Google เมื่อผู้ใช้กดเองเท่านั้น
 * ใช้สิทธิ์ drive.appdata ซึ่งแคบพอที่จะเปิดดูไฟล์หรือรายชื่อไฟล์ของผู้ใช้ไม่ได้
 */
class DriveQuotaReader(context: Context) {
    private val api = GoogleApi(context, SCOPE, "WorthDrive")

    suspend fun requestAccess(accountName: String): GoogleAccess = api.requestAccess(accountName)
    fun accessFromConsent(data: Intent?): GoogleAccess = api.accessFromConsent(data)

    /** พื้นที่รวมทั้งบัญชี (Drive + Gmail + Photos) เพราะแพ็ก Google One คิดรวมกัน */
    suspend fun read(access: GoogleAccess.Granted): StorageUsage = withContext(Dispatchers.IO) {
        api.guarded {
            val q = api.get(access.token, "https://www.googleapis.com/drive/v3/about?fields=storageQuota(limit,usage)")
                .getJSONObject("storageQuota")
            // บัญชีที่ไม่จำกัดพื้นที่จะไม่มี limit → ให้ผู้ใช้กรอกเอง
            StorageUsage.fromBytes(q.optString("limit").toLongOrNull() ?: 0, q.optString("usage").toLongOrNull() ?: -1)
                ?: throw GoogleException(GoogleError.NO_LIMIT)
        }
    }

    private companion object { const val SCOPE = "https://www.googleapis.com/auth/drive.appdata" }
}
