package com.example.subsscription

import com.example.subsscription.domain.Completeness
import com.example.subsscription.domain.LinearWorthModel
import com.example.subsscription.domain.ScoreInput
import com.example.subsscription.domain.ScoreReason
import com.example.subsscription.domain.ScoreStatus
import com.example.subsscription.domain.ServiceCategory
import com.example.subsscription.domain.UsageAggregation
import com.example.subsscription.domain.UsageSlice
import com.example.subsscription.domain.UsageSource
import com.example.subsscription.domain.WorthScoreCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class WorthScoreCalculatorTest {
    private val start = LocalDate.of(2026, 11, 1)
    private val renewal = LocalDate.of(2026, 12, 1)
    private val evalEnd = renewal.minusDays(3) // 28 พ.ย. (ช่วงประเมิน 1–27 พ.ย. = 27 วัน)
    private val model = LinearWorthModel("t1", intercept = 4.0, coefCost = -0.01, coefHours = 0.1)

    /** ข้อมูลอัตโนมัติรายวันครบทุกวัน วันละ h ชั่วโมง */
    private fun dailyUsage(h: Double, from: LocalDate = start, toExclusive: LocalDate = evalEnd) =
        generateSequence(from) { it.plusDays(1) }.takeWhile { it.isBefore(toExclusive) }.map {
            UsageSlice(h, UsageSource.AUTO_ANDROID, it, it, Completeness.COMPLETE, UsageAggregation.autoKey(1, it))
        }.toList()

    private fun input(
        cost: Double? = 199.0,
        usage: List<UsageSlice> = dailyUsage(1.0),
        today: LocalDate = evalEnd,
        noUsage: Boolean = false,
        category: ServiceCategory = ServiceCategory.VIDEO,
        free: Boolean = false,
        shared: Boolean = false,
        separable: Boolean = false,
        bundle: Boolean = false,
    ) = ScoreInput(category, free, shared, separable, bundle, cost, start, renewal, today, noUsage, usage)

    @Test fun normalCase_computesLinearPrediction() {
        val o = WorthScoreCalculator.evaluate(input(), model)
        assertEquals(ScoreStatus.OK, o.status)
        // 4 - 0.01*199 + 0.1*27 = 4.71
        assertEquals(4.71, o.rawPrediction!!, 1e-9)
        assertEquals(4.71, o.worthScore!!, 1e-9)
        assertEquals("t1", o.modelVersion)
    }

    @Test fun outOfRange_isClampedButRawKept() {
        val high = WorthScoreCalculator.evaluate(input(cost = 0.0, usage = dailyUsage(5.0)), model)
        assertEquals(7.0, high.worthScore!!, 0.0)
        assertEquals(4.0 + 0.1 * 135, high.rawPrediction!!, 1e-9)

        val low = WorthScoreCalculator.evaluate(input(cost = 1000.0, usage = dailyUsage(0.0)), model)
        assertEquals(1.0, low.worthScore!!, 0.0)
        assertEquals(-6.0, low.rawPrediction!!, 1e-9)
    }

    @Test fun confirmedNoUsage_usesHZeroViaEquation() {
        val o = WorthScoreCalculator.evaluate(input(usage = emptyList(), noUsage = true), model)
        assertEquals(ScoreStatus.OK, o.status)
        assertEquals(4.0 - 1.99, o.rawPrediction!!, 1e-9)
        assertEquals(0.0, o.hours!!, 0.0)
    }

    @Test fun missingUsageDays_isInsufficientNotZero() {
        val o = WorthScoreCalculator.evaluate(input(usage = dailyUsage(1.0, toExclusive = start.plusDays(10))), model)
        assertEquals(ScoreStatus.INSUFFICIENT_DATA, o.status)
        assertEquals(ScoreReason.USAGE_NOT_COVERED, o.reason)
        assertNull(o.worthScore)
        assertEquals(10, o.usage!!.coveredDays)
        assertEquals(27, o.usage!!.totalDays)
    }

    @Test fun noUsageDataAtAll_isNotTreatedAsNoUse() {
        val o = WorthScoreCalculator.evaluate(input(usage = emptyList()), model)
        assertEquals(ScoreStatus.INSUFFICIENT_DATA, o.status)
        assertNull(o.worthScore)
    }

    @Test fun partialRecord_blocksScore() {
        val usage = dailyUsage(1.0).toMutableList()
        usage[3] = usage[3].copy(completeness = Completeness.PARTIAL)
        val o = WorthScoreCalculator.evaluate(input(usage = usage), model)
        assertEquals(ScoreReason.USAGE_PARTIAL, o.reason)
    }

    @Test fun beforeEvaluationPoint_isInsufficient() {
        val o = WorthScoreCalculator.evaluate(input(today = evalEnd.minusDays(1)), model)
        assertEquals(ScoreStatus.INSUFFICIENT_DATA, o.status)
        assertEquals(ScoreReason.BEFORE_EVALUATION_POINT, o.reason)
    }

    @Test fun missingCost_isInsufficient() {
        assertEquals(ScoreReason.NO_COST, WorthScoreCalculator.evaluate(input(cost = null), model).reason)
    }

    @Test fun noModel_returnsNoModelStatus() {
        val o = WorthScoreCalculator.evaluate(input(), null)
        assertEquals(ScoreStatus.NO_MODEL, o.status)
        assertNull(o.worthScore)
    }

    @Test fun freeOrTrial_notComputed() {
        val o = WorthScoreCalculator.evaluate(input(free = true), model)
        assertEquals(ScoreStatus.FREE_TRIAL, o.status)
        assertNull(o.rawPrediction)
    }

    @Test fun scopeRules() {
        assertEquals(ScoreReason.CATEGORY_NOT_IN_SCOPE,
            WorthScoreCalculator.evaluate(input(category = ServiceCategory.AI).copy(enabledCategories = setOf(ServiceCategory.VIDEO)), model).reason)
        // ขอบเขตแบบ (ข): AI และพื้นที่จัดเก็บคำนวณได้เหมือนวิดีโอ
        assertEquals(ScoreStatus.OK, WorthScoreCalculator.evaluate(input(category = ServiceCategory.AI), model).status)
        assertEquals(ScoreStatus.OK, WorthScoreCalculator.evaluate(input(category = ServiceCategory.STORAGE), model).status)
        assertEquals(ScoreReason.SHARED_NOT_SEPARABLE,
            WorthScoreCalculator.evaluate(input(shared = true, separable = false), model).reason)
        assertEquals(ScoreStatus.OK,
            WorthScoreCalculator.evaluate(input(shared = true, separable = true), model).status)
        assertEquals(ScoreReason.BUNDLE_NOT_SEPARABLE,
            WorthScoreCalculator.evaluate(input(bundle = true), model).reason)
    }
}
