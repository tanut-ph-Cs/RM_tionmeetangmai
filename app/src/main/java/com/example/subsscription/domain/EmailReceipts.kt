package com.example.subsscription.domain

import java.time.LocalDate

/** อีเมล 1 ฉบับหลังแปลงเป็นข้อความ — อยู่ในหน่วยความจำระหว่างสกัดเท่านั้น ไม่บันทึกลงเครื่อง */
data class EmailText(val receivedOn: LocalDate, val body: String)

/** สิ่งที่สกัดได้จากใบเสร็จ — amount = null คือไม่มั่นใจ ให้ผู้ใช้กรอกเอง */
data class EmailReceipt(
    val service: CatalogService,
    val amount: Double?,
    val date: LocalDate,
    /** ยอดเงินต่างประเทศตามใบเสร็จ ใช้ประมาณเป็นบาทให้ผู้ใช้ตรวจ */
    val foreignAmount: ForeignAmount? = null,
    val period: BillingPeriod = BillingPeriod.MONTHLY,
    /** มีรายการเครดิต/คืนเงินในใบเสร็จ ผู้ใช้ต้องเช็กก่อนว่าจ่ายจริง */
    val credited: Boolean = false,
)

/** ส่วนที่ไม่ผูกกับ Android ของการดึงใบเสร็จจากอีเมล: คำค้น แปลง HTML และเลือกฉบับที่ใช้ */
object EmailReceipts {

    /** บริการรายเดือนต้องมีใบเสร็จในช่วงนี้ ถ้าเก่ากว่านี้น่าจะเลิกจ่ายไปแล้ว */
    private const val DAYS = 35

    private val subjectWords = listOf(
        "receipt", "invoice", "payment", "order", "subscription", "ใบเสร็จ", "ใบแจ้งหนี้", "ชำระเงิน", "คำสั่งซื้อ", "สมัครสมาชิก",
    )

    /** ค้นเฉพาะใบเสร็จของบริการที่ผู้ใช้เลือก ไม่ดึงอีเมลอื่นมาดู ({ } ใน Gmail = หรือ) */
    fun query(s: CatalogService): String {
        val names = (listOf(s.displayName) + s.aliases).joinToString(" ") { "\"$it\"" }
        val subjects = subjectWords.joinToString(" ") { "subject:$it" }
        return "newer_than:${DAYS}d {$names} {$subjects from:googleplay-noreply@google.com}"
    }

    /** ฉบับล่าสุดที่ระบุชื่อบริการนี้ — เลือกฉบับที่มียอดเงินก่อน */
    fun pick(service: CatalogService, emails: List<EmailText>): EmailReceipt? {
        val found = emails.sortedByDescending { it.receivedOn }.mapNotNull { e ->
            val r = ReceiptParser.parse(e.body, listOf(service))
            if (r.service == null) return@mapNotNull null
            // วันที่ในใบเสร็จที่ห่างจากวันรับอีเมลมาก มักเป็นวันอื่น (เช่น วันหมดอายุ) จึงใช้วันรับอีเมลแทน
            val date = r.date?.takeIf { !it.isAfter(e.receivedOn.plusDays(1)) && !it.isBefore(e.receivedOn.minusDays(7)) }
            val period = ReceiptParser.findPeriod(e.body)
            val periodStart = period?.first
                ?.takeIf { !it.isAfter(e.receivedOn.plusDays(7)) && !it.isBefore(e.receivedOn.minusDays(32)) }
            EmailReceipt(
                service, r.amount, periodStart ?: date ?: e.receivedOn,
                foreignAmount = if (r.amount == null) ReceiptParser.findForeignAmount(e.body) else null,
                period = period?.second ?: if (ReceiptParser.hasYearlyPrice(e.body)) BillingPeriod.YEARLY else BillingPeriod.MONTHLY,
                credited = ReceiptParser.hasCredit(e.body),
            )
        }
        return found.firstOrNull { it.amount != null || it.foreignAmount != null } ?: found.firstOrNull()
    }

    fun htmlToText(html: String): String = html
        .replace(Regex("(?is)<(style|script|head)[^>]*>.*?</\\1>"), " ")
        .replace(Regex("(?s)<!--.*?-->"), " ")
        .replace(Regex("\\s+"), " ")
        .replace(Regex("(?i)<br[^>]*>|</(p|div|tr|li|h[1-6]|table)>"), "\n")
        .replace(Regex("<[^>]+>"), " ")
        .replace(Regex("&#(x?)([0-9a-fA-F]+);")) { m ->
            runCatching { String(Character.toChars(m.groupValues[2].toInt(if (m.groupValues[1].isEmpty()) 10 else 16))) }.getOrDefault(" ")
        }
        .replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&amp;", "&")
        .lines().joinToString("\n") { it.replace(Regex("[\\s\u00a0\u200b-\u200f\u034f]+"), " ").trim() }
        .replace(Regex("\n{2,}"), "\n").trim()
}
