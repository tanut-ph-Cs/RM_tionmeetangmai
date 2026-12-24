package com.example.subsscription.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.subsscription.ui.theme.Ws
import java.time.LocalDate

/** ช่องวันในปฏิทิน: จุดน้ำเงิน = ครบกำหนด, จุดเหลือง = เปิดแบบประเมิน */
@Composable
internal fun DayCell(d: LocalDate?, selected: Boolean, today: Boolean, renew: Boolean, survey: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Ws.colors
    val shape = RoundedCornerShape(16.dp)
    Box(modifier.aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
        if (d == null) return@Box
        Column(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.1f)
                .clip(shape)
                .background(
                    when {
                        selected -> c.accent
                        renew || survey -> c.accentSoft
                        else -> Color.Transparent
                    },
                )
                .then(if (today && !selected) Modifier.border(2.dp, c.lime, shape) else Modifier)
                .clickable(onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("${d.dayOfMonth}", color = if (selected) c.accentFg else c.fg,
                fontWeight = if (renew || survey || selected) FontWeight.Bold else FontWeight.Normal, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                if (renew) Box(Modifier.size(6.dp).clip(CircleShape).background(if (selected) c.lime else c.accent))
                if (survey) Box(Modifier.size(6.dp).clip(CircleShape).background(c.warn))
            }
        }
    }
}
