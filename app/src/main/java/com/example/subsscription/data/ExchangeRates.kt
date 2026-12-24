package com.example.subsscription.data

import android.util.Log
import com.example.subsscription.domain.Currencies
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/** 1 หน่วยเงินต่างประเทศ = rate บาท ณ วันทำการ date */
data class BahtRate(val rate: Double, val date: LocalDate)

/**
 * อัตราอ้างอิงของธนาคารกลางยุโรป (ECB) ผ่าน frankfurter.dev — ไม่ต้องมีบัญชี
 * ส่งออกไปเฉพาะรหัสสกุลเงินกับวันที่ ไม่มียอดเงิน ชื่อบริการ หรือข้อมูลผู้ใช้
 */
class ExchangeRates {
    private val cache = ConcurrentHashMap<String, BahtRate>()

    /** null = ดึงไม่ได้ ให้ผู้ใช้กรอกอัตราเอง */
    suspend fun toBaht(currency: String, on: LocalDate): BahtRate? {
        if (currency !in Currencies.all || currency == Currencies.BAHT) return null
        val day = if (on.isBefore(LocalDate.now())) on.toString() else "latest"
        cache["$currency:$day"]?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val c = URL("https://api.frankfurter.dev/v1/$day?base=$currency&symbols=THB").openConnection() as HttpURLConnection
                try {
                    c.connectTimeout = 10_000; c.readTimeout = 10_000
                    if (c.responseCode != 200) return@withContext null
                    val o = JSONObject(c.inputStream.bufferedReader().readText())
                    val r = BahtRate(o.getJSONObject("rates").getDouble("THB"), LocalDate.parse(o.getString("date")))
                    if (r.rate <= 0) null else r.also { cache["$currency:$day"] = it }
                } finally {
                    c.disconnect()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("WorthRates", "rate failed: ${e.javaClass.simpleName}")
                null
            }
        }
    }
}
