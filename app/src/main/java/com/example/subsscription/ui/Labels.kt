package com.example.subsscription.ui

import androidx.annotation.StringRes
import com.example.subsscription.R
import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.domain.Completeness
import com.example.subsscription.domain.Intention
import com.example.subsscription.domain.RenewalStatus
import com.example.subsscription.domain.ScoreReason
import com.example.subsscription.domain.ScoreStatus
import com.example.subsscription.domain.ServiceCategory
import java.text.DecimalFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@StringRes fun ServiceCategory.label() = when (this) {
    ServiceCategory.VIDEO -> R.string.category_video
    ServiceCategory.STORAGE -> R.string.category_storage
    ServiceCategory.AI -> R.string.category_ai
    ServiceCategory.FINANCE -> R.string.category_finance
}

@StringRes fun BillingPeriod.label() = when (this) {
    BillingPeriod.MONTHLY -> R.string.period_monthly
    BillingPeriod.YEARLY -> R.string.period_yearly
}

@StringRes fun Intention.label() = when (this) {
    Intention.RENEW -> R.string.intention_renew
    Intention.CHANGE_PLAN -> R.string.intention_change_plan
    Intention.PAUSE -> R.string.intention_pause
    Intention.CANCEL -> R.string.intention_cancel
    Intention.UNDECIDED -> R.string.intention_undecided
}

@StringRes fun RenewalStatus.label() = when (this) {
    RenewalStatus.RENEWED -> R.string.status_renewed
    RenewalStatus.CHANGED_PLAN -> R.string.status_changed_plan
    RenewalStatus.PAUSED -> R.string.status_paused
    RenewalStatus.CHURNED -> R.string.status_churned
    RenewalStatus.AUTO_RENEW_OFF -> R.string.status_auto_renew_off
    RenewalStatus.UNKNOWN -> R.string.status_unknown
}

@StringRes fun Completeness.label() = when (this) {
    Completeness.COMPLETE -> R.string.completeness_complete
    Completeness.ESTIMATED -> R.string.completeness_estimated
    Completeness.PARTIAL -> R.string.completeness_partial
}

@StringRes fun ScoreStatus.label() = when (this) {
    ScoreStatus.OK -> R.string.score_header
    ScoreStatus.INSUFFICIENT_DATA -> R.string.score_status_insufficient
    ScoreStatus.OUT_OF_SCOPE -> R.string.score_status_out_of_scope
    ScoreStatus.FREE_TRIAL -> R.string.score_status_free
    ScoreStatus.NO_MODEL -> R.string.score_status_no_model
}

/** เหตุผลที่ไม่มีพารามิเตอร์ (ส่วนที่มีพารามิเตอร์จัดการในหน้าจอ) */
@StringRes fun ScoreReason.simpleLabel(): Int? = when (this) {
    ScoreReason.FREE_OR_TRIAL -> R.string.reason_free
    ScoreReason.CATEGORY_NOT_IN_SCOPE -> R.string.reason_category
    ScoreReason.SHARED_NOT_SEPARABLE -> R.string.reason_shared
    ScoreReason.BUNDLE_NOT_SEPARABLE -> R.string.reason_bundle
    ScoreReason.YEARLY_NOT_IN_SCOPE -> R.string.reason_yearly
    ScoreReason.NO_MODEL -> R.string.reason_no_model
    ScoreReason.NO_COST -> R.string.reason_no_cost
    ScoreReason.USAGE_PARTIAL -> R.string.reason_partial
    else -> null
}

/** ข้อความกำกับระดับคะแนน — ไม่พึ่งสีอย่างเดียว และไม่มีคำแนะนำให้คง/ยกเลิก */
@StringRes fun scoreLevelLabel(score: Double) = when (score.roundToInt().coerceIn(1, 7)) {
    1 -> R.string.score_level_1
    2 -> R.string.score_level_2
    3 -> R.string.score_level_3
    4 -> R.string.score_level_4
    5 -> R.string.score_level_5
    6 -> R.string.score_level_6
    else -> R.string.score_level_7
}

private val thaiLocale = Locale.forLanguageTag("th-TH")
private val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", thaiLocale)
private val moneyFmt = DecimalFormat("#,##0.##")
private val hoursFmt = DecimalFormat("#,##0.#")
private val scoreFmt = DecimalFormat("0.0")

fun LocalDate.pretty(): String = format(dateFmt)
fun Double.money(): String = moneyFmt.format(this)
/** ใส่ในช่องกรอก: ไม่มีคอมมา ไม่มีศูนย์ท้าย */
fun Double.plain(): String = toBigDecimal().stripTrailingZeros().toPlainString()
fun Double.hours(): String = hoursFmt.format(this)
fun Double.score(): String = scoreFmt.format(this)
