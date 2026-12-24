package com.example.subsscription.data

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.subsscription.domain.CatalogService
import com.example.subsscription.domain.EmailReceipt
import com.example.subsscription.domain.EmailReceipts
import com.example.subsscription.domain.EmailText
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId

enum class GmailError { NOT_SET_UP, DENIED, NETWORK }
class GmailException(val error: GmailError) : Exception(error.name)

sealed interface GmailAccess {
    /** ใช้ครั้งเดียวแล้วทิ้ง ไม่บันทึกลงเครื่อง */
    class Granted(val token: String) : GmailAccess
    class NeedsConsent(val intent: PendingIntent) : GmailAccess
}

/**
 * อ่านใบเสร็จจาก Gmail เมื่อผู้ใช้กดเองเท่านั้น (ผู้ใช้ตัดสินใจ 24 ธ.ค. 2569 — สรุปเค้าโครง ข้อ 2)
 * - ค้นเฉพาะใบเสร็จของบริการที่ผู้ใช้เลือก เนื้ออีเมลถูกสกัดในเครื่องแล้วทิ้ง ไม่บันทึก ไม่ส่งต่อ ไม่ลง log
 * - ไม่ทำงานเบื้องหลัง และเลือกบัญชี Gmail ใหม่ทุกครั้ง (กันอ่านเมลของคนที่ใช้เครื่องก่อนหน้า)
 */
interface GmailReader {
    suspend fun requestAccess(accountName: String): GmailAccess
    fun accessFromConsent(data: Intent?): GmailAccess
    suspend fun findReceipt(access: GmailAccess.Granted, service: CatalogService): EmailReceipt?
}

class GoogleGmailReader(private val context: Context) : GmailReader {

    private val client get() = Identity.getAuthorizationClient(context)

    override suspend fun requestAccess(accountName: String): GmailAccess = guarded {
        client.authorize(
            AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(SCOPE)))
                .setAccount(Account(accountName, "com.google"))
                .build(),
        ).await().toAccess()
    }

    override fun accessFromConsent(data: Intent?): GmailAccess = try {
        client.getAuthorizationResultFromIntent(data).toAccess()
    } catch (e: Exception) {
        Log.w(TAG, "consent failed: ${e.message}")
        throw GmailException(GmailError.DENIED)
    }

    private fun AuthorizationResult.toAccess(): GmailAccess {
        pendingIntent?.takeIf { hasResolution() }?.let { return GmailAccess.NeedsConsent(it) }
        val token = accessToken
        if (token == null || SCOPE !in grantedScopes) throw GmailException(GmailError.DENIED)
        return GmailAccess.Granted(token)
    }

    override suspend fun findReceipt(access: GmailAccess.Granted, service: CatalogService): EmailReceipt? =
        withContext(Dispatchers.IO) {
            guarded {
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

    private fun get(token: String, path: String): JSONObject {
        val c = URL("https://gmail.googleapis.com/gmail/v1/users/me/$path").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000; c.readTimeout = 15_000
            c.setRequestProperty("Authorization", "Bearer $token")
            val code = c.responseCode
            if (code != 200) {
                val err = c.errorStream?.bufferedReader()?.readText().orEmpty()
                Log.w(TAG, "gmail http $code")
                throw GmailException(
                    if ("accessNotConfigured" in err || "SERVICE_DISABLED" in err) GmailError.NOT_SET_UP
                    else if (code == 401 || code == 403) GmailError.DENIED else GmailError.NETWORK,
                )
            }
            return JSONObject(c.inputStream.bufferedReader().readText())
        } finally {
            c.disconnect()
        }
    }

    private inline fun <T> guarded(block: () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: GmailException) {
        throw e
    } catch (e: IOException) {
        throw GmailException(GmailError.NETWORK)
    } catch (e: Exception) {
        // มักเป็น ApiException ตอนยังไม่ได้ตั้งค่า OAuth client (SHA-1 + package) ใน Google Cloud
        Log.w(TAG, "gmail failed: ${e.javaClass.simpleName} ${e.message}")
        throw GmailException(GmailError.NOT_SET_UP)
    }

    companion object {
        private const val TAG = "WorthGmail"
        private const val SCOPE = "https://www.googleapis.com/auth/gmail.readonly"
        private const val MAX_PER_SERVICE = 4
    }
}
