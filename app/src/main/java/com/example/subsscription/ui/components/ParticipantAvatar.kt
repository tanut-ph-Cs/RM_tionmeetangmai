package com.example.subsscription.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.example.subsscription.data.Repository
import com.example.subsscription.data.db.ParticipantEntity
import com.example.subsscription.ui.pretty
import com.example.subsscription.ui.theme.Ws
import java.time.Instant
import java.time.ZoneId

/** วันที่จาก epoch millis เป็นรูปแบบไทย */
fun Long.asDate(): String = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate().pretty()

/** เป็นผู้เข้าร่วมวิจัยจริง (ให้ความยินยอมแล้ว และไม่ใช่ผู้ใช้ในเครื่องแบบไม่เข้าร่วม) */
fun ParticipantEntity?.isResearch(): Boolean = this?.consentResearchAt != null && id != Repository.LOCAL_ID

/** วงกลมตัวอักษรแรกของรหัสผู้เข้าร่วม (ใช้ในหน้าตั้งค่าและโปรไฟล์) */
@Composable
fun ParticipantAvatar(p: ParticipantEntity?, size: Dp) {
    val c = Ws.colors
    Box(
        Modifier.size(size).clip(CircleShape).background(c.accent)
            .border(size * .05f, c.lime, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (p.isResearch()) p!!.id.take(1).uppercase() else "?", color = Color.White, fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * .4f).sp)
    }
}
