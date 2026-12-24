package com.example.subsscription.domain

import java.time.LocalDate

/** สิ่งที่อ่านได้จากภาพหน้าจอรายการจ่ายเงิน — ไม่แน่ใจ = ให้ผู้ใช้เลือก/กรอกเอง */
data class ImageReceipt(
    val service: CatalogService?,
    /** ยอดที่พบ: 1 ค่า = กรอกให้, หลายค่า = ให้ผู้ใช้แตะเลือก */
    val amounts: List<Double>,
    val date: LocalDate?,
    /** มีแต่ยอดต่างประเทศ ไม่มียอดบาทในภาพ */
    val foreign: ForeignAmount? = null,
) {
    val isEmpty get() = service == null && amounts.isEmpty() && date == null && foreign == null
}

/**
 * ตีความตัวหนังสือที่ OCR ได้จากภาพ (TrueMoney, ShopeePay, แอปธนาคาร ฯลฯ)
 * OCR ในเครื่องอ่านภาษาไทยและ "฿" ไม่ได้แน่นอน จึงยึดตัวเลขที่มีทศนิยม 2 ตำแหน่งเป็นหลัก
 */
object ImageReceipts {
    private val money = Regex("""(?<![\d.,/:])(\d{1,3}(?:,\d{3})+|\d{1,6})\.(\d{2})(?![\d.,/:%])""")
    // รายการบัตรมักแสดงยอดต่างประเทศคู่กับยอดบาท — ตัดยอดต่างประเทศออก เหลือยอดบาทที่จ่ายจริง
    private const val CODE = """(?:USD|EUR|GBP|JPY|SGD|HKD|US\$|\$|€|£|¥)"""
    private const val N = """\d[\d,]*(?:\.\d+)?"""
    private val foreign = Regex("""(?i)$CODE[ \t]*-?$N|$N[ \t]*$CODE""")
    /** "20.00 USD 745.31" — บอกไม่ได้ว่ายอดไหนเป็นต่างประเทศ จึงไม่ตัด ให้ผู้ใช้เลือกเอง */
    private val ambiguous = Regex("""(?i)$N[ \t]*$CODE[ \t]*-?$N""")
    private const val MAX_AGE_DAYS = 62L

    fun parse(text: String, today: LocalDate, catalog: List<CatalogService> = ServiceCatalog.all): ImageReceipt {
        val baht = text.lines().joinToString("\n") { if (ambiguous.containsMatchIn(it)) it else foreign.replace(it, " ") }
        val labeled = ReceiptParser.findAmount(baht)
        val all = money.findAll(baht).mapNotNull { (it.groupValues[1].replace(",", "") + "." + it.groupValues[2]).toDoubleOrNull() }
            .filter { it > 0 }.distinct().toList()
        val none = labeled == null && all.isEmpty()
        return ImageReceipt(
            foreign = if (none) ReceiptParser.findForeignAmount(text) ?: loneForeign(text) else null,
            service = findMerchant(text, catalog),
            amounts = if (labeled != null) listOf(labeled) else all.take(6),
            date = ReceiptParser.findDate(text)?.takeIf { !it.isAfter(today) && !it.isBefore(today.minusDays(MAX_AGE_DAYS)) },
        )
    }

    private fun loneForeign(text: String): ForeignAmount? = foreign.findAll(text).map { it.value }.distinct().toList().singleOrNull()
        ?.let { ReceiptParser.findForeignAmount("total $it") }

    /** ชื่อร้านในรายการบัตรมักเขียนติดกัน เช่น "GOOGLE *YouTubePremium", "OPENAI *CHATGPT SUBSCR" */
    private fun findMerchant(text: String, catalog: List<CatalogService>): CatalogService? {
        ReceiptParser.parse(text, catalog).service?.let { return it }
        val packed = compact(text)
        return catalog.filter { s -> (listOf(s.displayName) + s.aliases).map(::compact).any { it.length >= 5 && it in packed } }.singleOrNull()
    }

    private fun compact(s: String) = s.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }
}
