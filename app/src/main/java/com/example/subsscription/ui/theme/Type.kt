package com.example.subsscription.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * ฟอนต์ไทยเริ่มต้นของ Android คือ Noto Sans Thai อยู่แล้ว จึงใกล้เคียงแบบโดยไม่ต้องฝังไฟล์ฟอนต์
 * ถ้าต้องการฟอนต์ตัวเลขเฉพาะ ให้วางไฟล์ .ttf ใน res/font แล้วเปลี่ยน NumberFont
 */
val NumberFont: FontFamily = FontFamily.Default

private val base = TextStyle(fontFamily = FontFamily.Default)

val Typography = Typography(
    displaySmall = base.copy(fontSize = 34.sp, lineHeight = 42.sp, fontWeight = FontWeight.ExtraBold),
    headlineLarge = base.copy(fontSize = 30.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold),
    headlineMedium = base.copy(fontSize = 25.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = base.copy(fontSize = 19.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold),
    titleMedium = base.copy(fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold),
    titleSmall = base.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
    bodyLarge = base.copy(fontSize = 15.sp, lineHeight = 23.sp),
    bodyMedium = base.copy(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = base.copy(fontSize = 12.5.sp, lineHeight = 19.sp),
    labelLarge = base.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
    labelMedium = base.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold),
    labelSmall = base.copy(fontSize = 11.sp, lineHeight = 16.sp),
)
