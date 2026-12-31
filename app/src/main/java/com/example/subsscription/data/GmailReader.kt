package com.example.subsscription.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import com.example.subsscription.domain.CatalogService
import com.example.subsscription.domain.EmailReceipt
import com.example.subsscription.domain.EmailReceipts
import com.example.subsscription.domain.EmailText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId

/**
 * อ่านใบเสร็จจาก Gmail เมื่อผู้ใช้กดเองเท่านั้น (ผู้ใช้ตัดสินใจ 24 ธ.ค. 2569 — สรุปเค้าโครง ข้อ 2)
 * - ค้นเฉพาะใบเสร็จของบริการที่ผู้ใช้เลือก เนื้ออีเมลถูกสกัดในเครื่องแล้วทิ้ง ไม่บันทึก ไม่ส่งต่อ ไม่ลง log
 * - ไม่ทำงานเบื้องหลัง และเลือกบัญชี Gmail ใหม่ทุกครั้ง (กันอ่านเมลของคนที่ใช้เครื่องก่อนหน้า)
 */
interface GmailReader {
    suspend fun requestAccess(accountName: String): GoogleAccess
    fun accessFromConsent(data: Intent?): GoogleAccess
    suspend fun findReceipt(access: GoogleAccess.Granted, service: CatalogService): EmailReceipt?
}

class GoogleGmailReader(context: Context) : GmailReader {

    private val api = GoogleApi(context, SCOPE, "WorthGmail")

    override suspend fun requestAccess(accountName: String): GoogleAccess = api.requestAccess(accountName)
    override fun accessFromConsent(data: Intent?): GoogleAccess = api.accessFromConsent(data)

    override suspend fun findReceipt(access: GoogleAccess.Granted, service: CatalogService): EmailReceipt? =
        withContext(Dispatchers.IO) {
            api.guarded {
                val list = get(access.token, "messages?maxResults=$MAX_PER_SERVICE&q=" + Uri.encode(EmailReceipts.query(service)))
                val ids = list.optJSONArray("messages")?.let { a -> List(a.length()) { a.getJSONObject(it).getString("id") } }.orEmpty()
                EmailReceipts.pick(service, ids.map { readMessage(access.token, it) })
            }
        }

    private fun readMessage(token: String, id: String): EmailText {
        val m = get(token, "messages/$id?format=full")
        val payload = m.getJSONObject("payload")
        val subject = payload.optJSONArray("headers")?.let { h ->
            (0 until h.length()).map { h.getJSONObject(it) }.firstOrNull { it.optString("name").equals("Subject", true) }?.optString("value")
        }.orEmpty()
        val body = bodyOf(payload, "text/html")?.let(EmailReceipts::htmlToText) ?: bodyOf(payload, "text/plain").orEmpty()
        val received = Instant.ofEpochMilli(m.getString("internalDate").toLong()).atZone(ZoneId.systemDefault()).toLocalDate()
        return EmailText(received, subject + "\n" + body)
    }

    private fun bodyOf(part: JSONObject, mime: String): String? {
        if (part.optString("mimeType") == mime) {
            part.optJSONObject("body")?.optString("data")?.takeIf { it.isNotEmpty() }
                ?.let { return String(Base64.decode(it, Base64.URL_SAFE)) }
        }
        val parts = part.optJSONArray("parts") ?: return null
        for (i in 0 until parts.length()) bodyOf(parts.getJSONObject(i), mime)?.let { return it }
        return null
    }

    private fun get(token: String, path: String): JSONObject =
        api.get(token, "https://gmail.googleapis.com/gmail/v1/users/me/$path")

    companion object {
        private const val SCOPE = "https://www.googleapis.com/auth/gmail.readonly"
        private const val MAX_PER_SERVICE = 4
    }
}
