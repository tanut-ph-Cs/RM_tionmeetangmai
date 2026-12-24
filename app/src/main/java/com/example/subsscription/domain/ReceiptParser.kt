package com.example.subsscription.domain

import java.time.DateTimeException
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * ผลการสกัดข้อความใบเสร็จ — ช่องที่สกัดไม่ได้อย่างมั่นใจจะเป็น null (ไม่เดา)
 * ผู้ใช้ต้องตรวจและแก้ไขก่อนบันทึกเสมอ (ข้อ 5.6)
 */
data class ParsedReceipt(
    val service: CatalogService?,
    val amount: Double?,
    val date: LocalDate?,
) {
    val isEmpty: Boolean get() = service == null && amount == null && date == null
}

/**
 * สกัด ชื่อบริการ / ยอดเงิน / วันที่ ด้วย Regex เฉพาะรูปแบบที่กำหนด ทำงานในเครื่องทั้งหมด
 *
 * ยอดเงิน: ใช้บรรทัดที่มีป้ายกำกับ (Total, ยอดรวม, ยอดชำระ ...) ก่อน
 *          ถ้าไม่มีป้าย ใช้ได้เฉพาะเมื่อมียอดที่มีหน่วยเงินเพียงค่าเดียว
 * วันที่:   ใช้วันที่ที่มีป้าย (Date, วันที่ ...) ก่อน ถ้าไม่มีป้ายใช้ได้เมื่อพบเพียงวันเดียว
 *          รองรับปี พ.ศ. (> 2400) โดยลบ 543
 * บริการ:   ต้องตรงกับรายการที่รู้จักเพียงรายการเดียว
 */
object ReceiptParser {

    private const val NUM = """(\d{1,3}(?:,\d{3})+|\d+)(?:\.(\d{1,2}))?"""

    /** ยอดที่ตามด้วยสกุลเงินอื่นไม่ใช่บาท — ไม่แปลงเอง ให้ผู้ใช้กรอกยอดบาทที่จ่ายจริง */
    private const val NOT_FOREIGN = """(?![\d.,]*\s*(?:USD|EUR|GBP|JPY|SGD|HKD|\$|€|£|¥))"""

    private val labeledAmount = Regex(
        """(?i)(?<![a-z])(?:grand\s*total|total|amount\s*(?:paid|due)?|ยอดรวม|ยอดชำระ|ยอดเงิน|จำนวนเงิน|รวมทั้งสิ้น|รวม)\s*[:：]?\s*(?:฿|THB|บาท)?\s*$NUM$NOT_FOREIGN"""
    )
    private val prefixedAmount = Regex("""(?i)(?:฿|THB)\s*$NUM""")
    private val suffixedAmount = Regex("""(?i)$NUM\s*(?:บาท|THB|฿)""")

    private val numericDate = Regex("""\b(\d{1,2})[/.-](\d{1,2})[/.-](\d{4})\b""")
    private val isoDate = Regex("""\b(\d{4})-(\d{2})-(\d{2})\b""")
    private val namedDate = Regex("""(?i)\b(\d{1,2})\s+([A-Za-z]{3,9}\.?|[ก-๙.]{3,12})\s+(\d{4})\b""")
    /** November 29, 2026 */
    private val monthFirstDate = Regex("""(?i)\b([a-z]{3,9})\.?\s+(\d{1,2}),\s*(\d{4})\b""")
    /** Nov 26–Dec 26, 2026 (ปีของวันเริ่มมักไม่เขียน) */
    private val period = Regex(
        """(?i)\b([a-z]{3,9})\.?\s+(\d{1,2})(?:,\s*(\d{4}))?\s*[–—-]\s*([a-z]{3,9})\.?\s+(\d{1,2}),\s*(\d{4})\b"""
    )
    private const val FOREIGN = """((?:US)?\$|€|£|USD|EUR|GBP|JPY|SGD|CNY)"""
    private fun foreignAfter(label: String) = listOf(
        Regex("""(?i)(?<![a-z])$label\s*[:：]?\s*$FOREIGN\s*$NUM"""),
        Regex("""(?i)(?<![a-z])$label\s*[:：]?\s*$NUM\s*$FOREIGN(?![a-z])"""),
    )
    private val foreignPatterns = foreignAfter("amount\\s*paid") + foreignAfter("total")
    private val yearlyPrice = Regex("""(?i)$NUM\s*(?:฿|บาท|THB|USD)?\s*/\s*(?:year|yr|ปี)""")
    private val credited = Regex("""(?i)credited\s+(?:sub)?total|credit\s+note|amount\s+refunded|refunded\s+on|คืนเงินแล้ว""")

    private val dateLabel = Regex("""(?i)(date|วันที่|ชำระเมื่อ|paid\s*on)""")

    private val englishMonths = listOf(
        "jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec",
    )
    private val thaiMonthsShort = listOf(
        "ม.ค.", "ก.พ.", "มี.ค.", "เม.ย.", "พ.ค.", "มิ.ย.", "ก.ค.", "ส.ค.", "ก.ย.", "ต.ค.", "พ.ย.", "ธ.ค.",
    )
    private val thaiMonthsFull = listOf(
        "มกราคม", "กุมภาพันธ์", "มีนาคม", "เมษายน", "พฤษภาคม", "มิถุนายน",
        "กรกฎาคม", "สิงหาคม", "กันยายน", "ตุลาคม", "พฤศจิกายน", "ธันวาคม",
    )

    fun parse(text: String, catalog: List<CatalogService> = ServiceCatalog.all): ParsedReceipt =
        ParsedReceipt(
            service = findService(text, catalog),
            amount = findAmount(text),
            date = findDate(text),
        )

    private fun toAmount(m: MatchResult): Double? {
        val whole = m.groupValues[1].replace(",", "")
        val frac = m.groupValues[2]
        return (if (frac.isEmpty()) whole else "$whole.$frac").toDoubleOrNull()
    }

    fun findAmount(text: String): Double? {
        val labeled = text.lines().flatMap { line -> labeledAmount.findAll(line).mapNotNull(::toAmount).toList() }
            .filter { it > 0 }.distinct()
        if (labeled.size == 1) return labeled.single()
        if (labeled.size > 1) return null // หลายยอดที่มีป้ายกำกับ — ไม่เดา

        val withCurrency = (prefixedAmount.findAll(text) + suffixedAmount.findAll(text))
            .mapNotNull(::toAmount).filter { it > 0 }.distinct().toList()
        return withCurrency.singleOrNull()
    }

    /** ยอดที่จ่ายเป็นเงินต่างประเทศ เช่น "Amount paid $21.40" */
    fun findForeignAmount(text: String): ForeignAmount? =
        foreignPatterns.firstNotNullOfOrNull { it.find(text) }?.let { foreignOf(it.groupValues.drop(1)) }

    /** แยกกลุ่มที่จับได้เป็นสกุลเงินกับตัวเลข ไม่ว่าสกุลเงินจะอยู่หน้าหรือหลัง */
    private fun foreignOf(g: List<String>): ForeignAmount? {
        val code = g.firstNotNullOfOrNull { Currencies.codeOf(it) } ?: return null
        val nums = g.filter { it.isNotEmpty() && it.first().isDigit() }
        val value = (nums[0].replace(",", "") + if (nums.size > 1) ".${nums[1]}" else "").toDoubleOrNull()
        return value?.takeIf { it > 0 }?.let { ForeignAmount(it, code) }
    }

    /** ใบเสร็จมีรายการเครดิต/คืนเงิน — ยอดที่จ่ายจริงอาจน้อยกว่าที่เห็น */
    fun hasCredit(text: String): Boolean = credited.containsMatchIn(text)

    /** วันเริ่มรอบบิลและความยาวรอบจากช่วงวันที่ (ราว 1 เดือน หรือ 1 ปี) */
    fun findPeriod(text: String): Pair<LocalDate, BillingPeriod>? = period.findAll(text).mapNotNull { m ->
        val (m1, d1, y1, m2, d2, y2) = m.destructured
        val from = monthOf(m1) ?: return@mapNotNull null
        val to = monthOf(m2) ?: return@mapNotNull null
        val end = safeDate(y2.toInt(), to, d2.toInt()) ?: return@mapNotNull null
        val start = safeDate(y1.toIntOrNull() ?: if (from > to) y2.toInt() - 1 else y2.toInt(), from, d1.toInt())
            ?: return@mapNotNull null
        when (ChronoUnit.DAYS.between(start, end)) {
            in 27..32 -> start to BillingPeriod.MONTHLY
            in 360..367 -> start to BillingPeriod.YEARLY
            else -> null
        }
    }.distinct().singleOrNull()

    /** ราคาต่อปี เช่น "฿1,290.00/year" */
    fun hasYearlyPrice(text: String): Boolean = yearlyPrice.containsMatchIn(text)

    fun findDate(text: String): LocalDate? {
        val labeledLines = text.lines().filter { dateLabel.containsMatchIn(it) }
        val fromLabeled = labeledLines.flatMap(::datesIn).distinct()
        if (fromLabeled.size == 1) return fromLabeled.single()
        if (fromLabeled.size > 1) return null
        return datesIn(text).distinct().singleOrNull()
    }

    private fun datesIn(s: String): List<LocalDate> {
        val out = mutableListOf<LocalDate>()
        isoDate.findAll(s).forEach { m ->
            safeDate(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())?.let(out::add)
        }
        numericDate.findAll(s).forEach { m ->
            safeDate(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt())?.let(out::add)
        }
        monthFirstDate.findAll(s).forEach { m ->
            val month = monthOf(m.groupValues[1]) ?: return@forEach
            safeDate(m.groupValues[3].toInt(), month, m.groupValues[2].toInt())?.let(out::add)
        }
        namedDate.findAll(s).forEach { m ->
            val month = monthOf(m.groupValues[2]) ?: return@forEach
            safeDate(m.groupValues[3].toInt(), month, m.groupValues[1].toInt())?.let(out::add)
        }
        return out
    }

    private fun monthOf(token: String): Int? {
        val t = token.lowercase().trimEnd('.')
        englishMonths.indexOfFirst { t.startsWith(it) }.takeIf { it >= 0 }?.let { return it + 1 }
        thaiMonthsFull.indexOf(token).takeIf { it >= 0 }?.let { return it + 1 }
        thaiMonthsShort.indexOf(token).takeIf { it >= 0 }?.let { return it + 1 }
        thaiMonthsShort.indexOfFirst { it.trimEnd('.') == token.trimEnd('.') }.takeIf { it >= 0 }?.let { return it + 1 }
        return null
    }

    private fun safeDate(year: Int, month: Int, day: Int): LocalDate? {
        val y = if (year > 2400) year - 543 else year
        return try {
            LocalDate.of(y, month, day)
        } catch (_: DateTimeException) {
            null
        }
    }

    private fun findService(text: String, catalog: List<CatalogService>): CatalogService? {
        val lower = text.lowercase()
        val hits = catalog.filter { svc ->
            (listOf(svc.displayName) + svc.aliases).any { name -> containsWord(lower, name.lowercase()) }
        }
        return hits.singleOrNull()
    }

    private fun containsWord(haystack: String, needle: String): Boolean =
        Regex("""(?<![a-z0-9])${Regex.escape(needle)}(?![a-z0-9])""").containsMatchIn(haystack)
}
