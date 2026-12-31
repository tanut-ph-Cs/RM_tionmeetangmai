package com.example.subsscription.data

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

enum class GoogleError { NOT_SET_UP, DENIED, NETWORK, NO_LIMIT }
class GoogleException(val error: GoogleError) : Exception(error.name)

sealed interface GoogleAccess {
    /** ใช้ครั้งเดียวแล้วทิ้ง ไม่บันทึกลงเครื่อง */
    class Granted(val token: String) : GoogleAccess
    class NeedsConsent(val intent: PendingIntent) : GoogleAccess
}

/** ขอสิทธิ์และเรียก API ของ Google ด้วยสิทธิ์เดียวที่ระบุ (ใช้ร่วมกันระหว่าง Gmail กับ Drive) */
class GoogleApi(private val context: Context, private val scope: String, private val tag: String) {

    private val client get() = Identity.getAuthorizationClient(context)

    suspend fun requestAccess(accountName: String): GoogleAccess = guarded {
        client.authorize(
            AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(scope)))
                .setAccount(Account(accountName, "com.google"))
                .build(),
        ).await().toAccess()
    }

    fun accessFromConsent(data: Intent?): GoogleAccess = try {
        client.getAuthorizationResultFromIntent(data).toAccess()
    } catch (e: Exception) {
        Log.w(tag, "consent failed: ${e.message}")
        throw GoogleException(GoogleError.DENIED)
    }

    private fun AuthorizationResult.toAccess(): GoogleAccess {
        pendingIntent?.takeIf { hasResolution() }?.let { return GoogleAccess.NeedsConsent(it) }
        val token = accessToken
        if (token == null || scope !in grantedScopes) throw GoogleException(GoogleError.DENIED)
        return GoogleAccess.Granted(token)
    }

    /** เรียกจาก Dispatchers.IO */
    fun get(token: String, url: String): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000; c.readTimeout = 15_000
            c.setRequestProperty("Authorization", "Bearer $token")
            val code = c.responseCode
            if (code != 200) {
                val err = c.errorStream?.bufferedReader()?.readText().orEmpty()
                Log.w(tag, "http $code")
                throw GoogleException(
                    if ("accessNotConfigured" in err || "SERVICE_DISABLED" in err) GoogleError.NOT_SET_UP
                    else if (code == 401 || code == 403) GoogleError.DENIED else GoogleError.NETWORK,
                )
            }
            return JSONObject(c.inputStream.bufferedReader().readText())
        } finally {
            c.disconnect()
        }
    }

    suspend fun <T> guarded(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: GoogleException) {
        throw e
    } catch (e: IOException) {
        throw GoogleException(GoogleError.NETWORK)
    } catch (e: Exception) {
        // มักเป็น ApiException ตอนยังไม่ได้ตั้งค่า OAuth client (SHA-1 + package) ใน Google Cloud
        Log.w(tag, "failed: ${e.javaClass.simpleName} ${e.message}")
        throw GoogleException(GoogleError.NOT_SET_UP)
    }
}
