package com.example.subsscription.domain

import java.time.LocalDate

data class ScoreInput(
    val category: ServiceCategory,
    val isFreeOrTrial: Boolean,
    val isSharedAccount: Boolean,
    val sharedCostSeparable: Boolean,
    val isBundleInseparable: Boolean,
    val cost: Double?,
    val cycleStart: LocalDate,
    val renewalDate: LocalDate,
    val today: LocalDate,
    val confirmedNoUsage: Boolean,
    val usage: List<UsageSlice>,
    val period: BillingPeriod = BillingPeriod.MONTHLY,
    val enabledCategories: Set<ServiceCategory> = StudyConfig.ENABLED_CATEGORIES,
)

data class ScoreOutcome(
    val status: ScoreStatus,
    val reason: ScoreReason,
    val rawPrediction: Double? = null,
    val worthScore: Double? = null,
    val modelVersion: String? = null,
    val cost: Double? = null,
    val hours: Double? = null,
    val usage: UsageSummary? = null,
    val evaluationEndExclusive: LocalDate? = null,
)

/**
 * คำนวณ Worth Score ตามข้อ 6 — ไม่แทนคะแนนที่ข้อมูลไม่พอด้วยศูนย์ แต่คืนสถานะ + เหตุผล
 * ช่วงประเมิน = [วันเริ่มรอบบิล, จุดประเมิน) ใช้ช่วงเดียวกันทั้งค่าใช้จ่ายและชั่วโมง
 */
object WorthScoreCalculator {

    fun evaluate(input: ScoreInput, model: WorthModel?): ScoreOutcome {
        if (input.isFreeOrTrial) return ScoreOutcome(ScoreStatus.FREE_TRIAL, ScoreReason.FREE_OR_TRIAL)
        if (input.category !in input.enabledCategories)
            return ScoreOutcome(ScoreStatus.OUT_OF_SCOPE, ScoreReason.CATEGORY_NOT_IN_SCOPE)
        if (input.isBundleInseparable)
            return ScoreOutcome(ScoreStatus.OUT_OF_SCOPE, ScoreReason.BUNDLE_NOT_SEPARABLE)
        if (input.isSharedAccount && !input.sharedCostSeparable)
            return ScoreOutcome(ScoreStatus.OUT_OF_SCOPE, ScoreReason.SHARED_NOT_SEPARABLE)

        if (input.period != BillingPeriod.MONTHLY)
            return ScoreOutcome(ScoreStatus.OUT_OF_SCOPE, ScoreReason.YEARLY_NOT_IN_SCOPE)

        val evalEnd = Schedule.evaluationPoint(input.renewalDate)
        val summary = UsageAggregation.summarize(input.usage, input.cycleStart, evalEnd)
        val base = ScoreOutcome(
            ScoreStatus.INSUFFICIENT_DATA, ScoreReason.NONE,
            cost = input.cost, usage = summary, evaluationEndExclusive = evalEnd,
        )

        if (model == null) return base.copy(status = ScoreStatus.NO_MODEL, reason = ScoreReason.NO_MODEL)
        val cost = input.cost ?: return base.copy(reason = ScoreReason.NO_COST)
        if (input.today.isBefore(evalEnd)) return base.copy(reason = ScoreReason.BEFORE_EVALUATION_POINT)

        // ยืนยันว่าไม่ได้ใช้งาน → H = 0 แล้วคำนวณตามสมการ (ไม่กำหนดคะแนนเอง)
        val hours = if (input.confirmedNoUsage) {
            0.0
        } else {
            if (!summary.fullyCovered) return base.copy(reason = ScoreReason.USAGE_NOT_COVERED)
            if (summary.hasPartial) return base.copy(reason = ScoreReason.USAGE_PARTIAL)
            summary.hours
        }

        val raw = model.predict(WorthFeatures(cost = cost, hours = hours))
        return base.copy(
            status = ScoreStatus.OK,
            reason = ScoreReason.NONE,
            rawPrediction = raw,
            worthScore = clampScore(raw),
            modelVersion = model.version,
            hours = hours,
        )
    }
}
