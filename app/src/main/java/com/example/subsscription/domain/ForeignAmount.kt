package com.example.subsscription.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/** ยอดเงินต่างประเทศตามใบเสร็จ */
data class ForeignAmount(val value: Double, val currency: String) {
    /** ยอดบาทโดยประมาณ — ไม่รวมค่าธรรมเนียมแปลงสกุลเงินของบัตร จึงไม่ใช่ยอดที่ถูกตัดจริง */
    fun toBaht(rate: Double): Double =
        BigDecimal.valueOf(value).multiply(BigDecimal.valueOf(rate)).setScale(2, RoundingMode.HALF_UP).toDouble()

    fun label(): String = String.format(Locale.US, "%,.2f %s", value, currency)
}

object Currencies {
    const val BAHT = "THB"
    val all = listOf(BAHT, "USD", "EUR", "GBP", "JPY", "SGD", "CNY")

    /** สัญลักษณ์หรือรหัสในใบเสร็จ → รหัสสกุลเงิน ("$" ถือเป็น USD ผู้ใช้เปลี่ยนได้) */
    fun codeOf(token: String): String? = when (val t = token.uppercase()) {
        "$", "US$" -> "USD"
        "€" -> "EUR"
        "£" -> "GBP"
        else -> t.takeIf { it in all && it != BAHT }
    }
}
