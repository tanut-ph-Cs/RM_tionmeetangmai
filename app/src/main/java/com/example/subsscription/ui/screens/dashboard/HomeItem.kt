package com.example.subsscription.ui.screens.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.subsscription.R
import com.example.subsscription.domain.ResearchMode
import com.example.subsscription.domain.ScoreStatus
import com.example.subsscription.ui.common.ServiceRow
import com.example.subsscription.ui.common.catalogKey
import com.example.subsscription.ui.components.RingBadge
import com.example.subsscription.ui.components.ServiceRowCard
import com.example.subsscription.ui.hours
import com.example.subsscription.ui.money
import com.example.subsscription.ui.score

/** แถวบริการในหน้าภาพรวม: วงแหวนแสดงคะแนน (ถ้าเปิดได้) หรือจำนวนวันก่อนครบกำหนด */
@Composable
internal fun HomeItem(row: ServiceRow, mode: ResearchMode, onClick: () -> Unit) {
    val s = row.score
    // แสดงคะแนนได้เฉพาะเมื่อปิดโหมดซ่อนคะแนน คำนวณได้ และตอบแบบประเมินรอบนี้แล้ว (ข้อ 10, 11)
    val showScore = mode == ResearchMode.SHOW_SCORE && s?.status == ScoreStatus.OK && row.surveyAnswered && s.worthScore != null
    ServiceRowCard(
        row.service.name, catalogKey(row.service.name),
        if (row.isYearly) stringResource(R.string.home_item_sub_year, (row.cycle?.amountPaidByUser ?: 0.0).money(), row.monthlyCost.money())
        else stringResource(R.string.home_item_sub, (row.cycle?.amountPaidByUser ?: 0.0).money(), row.hoursSoFar.hours()),
        onClick = onClick, dimmed = !row.service.inScope,
    ) {
        if (showScore) {
            val v = s!!.worthScore!!
            RingBadge(((v - 1) / 6).toFloat(), v.score(), stringResource(R.string.gauge_desc, v.score()))
        } else {
            val d = (row.daysToRenewal ?: 0).coerceAtLeast(0)
            RingBadge(1f - row.cycleProgress, "$d", stringResource(R.string.ring_days_desc, d.toInt()), sub = stringResource(R.string.ring_days))
        }
    }
}
