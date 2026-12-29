package com.example.subsscription

import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.ServiceEntity
import com.example.subsscription.domain.CostSource
import com.example.subsscription.domain.ServiceCategory
import com.example.subsscription.ui.common.ServiceRow
import com.example.subsscription.ui.common.alertKeys
import com.example.subsscription.ui.common.homeCards
import com.example.subsscription.ui.common.unreadCount
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HomeAlertsTest {
    private val today = LocalDate.of(2026, 12, 29)

    private fun row(id: Long, days: Long, survey: Boolean = false, follow: Boolean = false, answered: Boolean = false): ServiceRow {
        val renewal = today.plusDays(days)
        return ServiceRow(
            ServiceEntity(id, "s$id", ServiceCategory.AI, null, "", isFreeOrTrial = false, isSharedAccount = false,
                sharedCostSeparable = false, isBundleInseparable = false, inScope = true, createdAt = 0),
            BillingCycleEntity(id, id, 1, renewal.minusMonths(1), renewal.minusDays(1), renewal, 100.0, 0.0, CostSource.MANUAL),
            surveyDue = survey, followUpDue = follow, surveyAnswered = answered, score = null,
            hoursSoFar = 0.0, daysToRenewal = days, cycleProgress = 0f,
        )
    }

    private fun ids(rows: List<ServiceRow>) = homeCards(rows).map { it.service.id }

    @Test fun answeredService_doesNotHideNextSurvey() {
        assertEquals(listOf(2L), ids(listOf(row(1, 1, answered = true), row(2, 2, survey = true))))
    }

    @Test fun answeredService_leavesHome_whenNothingElseIsDue() {
        assertEquals(emptyList<Long>(), ids(listOf(row(1, 1, answered = true), row(3, 20))))
        assertEquals(listOf(2L), ids(listOf(row(1, 1, answered = true), row(2, 6))))
    }

    @Test fun allPendingTasksAreShown() {
        assertEquals(listOf(3L, 1L, 2L), ids(listOf(row(1, 1, survey = true), row(2, 3, survey = true), row(3, -1, follow = true))))
    }

    @Test fun bellClearsAfterReading_andReturnsForNewKindOfAlert() {
        val before = listOf(row(1, 1, answered = true), row(2, 4))
        assertEquals(2, unreadCount(before, emptySet()))
        val read = before.flatMap { it.alertKeys() }.toSet()
        assertEquals(0, unreadCount(before, read))
        // วันถัดมา แบบประเมินของบริการ 2 เปิด (วันครบกำหนดเดิม)
        val r2 = before[1].copy(daysToRenewal = 3, surveyDue = true)
        assertEquals(1, unreadCount(listOf(before[0], r2), read))
    }
}
