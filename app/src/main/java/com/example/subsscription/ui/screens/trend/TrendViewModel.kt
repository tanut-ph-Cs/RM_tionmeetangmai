package com.example.subsscription.ui.screens.trend

import com.example.subsscription.data.Repository
import com.example.subsscription.data.db.ServiceEntity
import com.example.subsscription.domain.UsageAggregation
import com.example.subsscription.ui.common.BaseViewModel
import com.example.subsscription.ui.common.slice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import java.time.YearMonth

data class TrendServiceRow(
    val service: ServiceEntity,
    val costs: List<Double>,
    val hours: List<Double>,
    val coverage: List<Pair<Int, Int>>,
)

data class TrendState(
    val months: List<YearMonth>,
    val monthTotals: List<Double>,
    val services: List<TrendServiceRow>,
)

/** แนวโน้ม: ยอดใช้จ่ายรายเดือน 6 เดือน + ค่าใช้จ่าย/ชั่วโมงต่อรอบบิลของแต่ละบริการ (ข้อมูลจริงในเครื่อง) */
class TrendViewModel(repo: Repository, appScope: CoroutineScope) : BaseViewModel(appScope) {

    val trend: StateFlow<TrendState> = combine(repo.services, repo.cycles, repo.allUsage) { services, cycles, usage ->
        val now = YearMonth.now()
        val months = (5 downTo 0).map { now.minusMonths(it.toLong()) }
        val totals = months.map { m -> cycles.filter { YearMonth.from(it.startDate) == m }.sumOf { it.amountPaidByUser } }
        val usageByCycle = usage.groupBy { it.cycleId }
        val rows = services.map { s ->
            val cs = cycles.filter { it.serviceId == s.id }.sortedBy { it.cycleIndex }
            val sums = cs.map { c ->
                UsageAggregation.summarize(usageByCycle[c.id].orEmpty().map { it.slice() }, c.startDate, c.endDate.plusDays(1))
            }
            TrendServiceRow(s, cs.map { it.amountPaidByUser }, sums.map { it.hours }, sums.map { it.coveredDays to it.totalDays })
        }
        TrendState(months, totals, rows)
    }.state(TrendState(emptyList(), emptyList(), emptyList()))
}
