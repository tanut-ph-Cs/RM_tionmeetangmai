package com.example.subsscription.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** ระยะห่างคงที่ทั้งแอป (สรุปเค้าโครง ข้อ 9) */
object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val sm = 12.dp
    val m = 16.dp
    val l = 24.dp
}

/** โทนสีตามแบบ worth-screens: น้ำเงิน + เหลืองมะนาว พื้นไล่สีฟ้า */
@Immutable
data class WsColors(
    val bgTop: Color,
    val bgBottom: Color,
    val surface: Color,
    val surface2: Color,
    val line: Color,
    val fg: Color,
    val muted: Color,
    val accent: Color,
    val accentFg: Color,
    val accentSoft: Color,
    val navy: Color,
    val lime: Color,
    val onLime: Color,
    val peach: Color,
    val good: Color,
    val goodBg: Color,
    val warn: Color,
    val warnBg: Color,
    val bad: Color,
    val badBg: Color,
    val dark: Boolean,
) {
    val bg: Color get() = bgTop
}

private val Light = WsColors(
    bgTop = Color(0xFFF3F6FE), bgBottom = Color(0xFFBACDF4),
    surface = Color(0xFFF9FBFF), surface2 = Color(0xFFE5EBFA), line = Color(0xFFD3DCF3),
    fg = Color(0xFF0F1B45), muted = Color(0xFF5B6A8E),
    accent = Color(0xFF2747C8), accentFg = Color.White, accentSoft = Color(0xFFE1E8FB),
    navy = Color(0xFF0F1D45), lime = Color(0xFFD9F26A), onLime = Color(0xFF26330A), peach = Color(0xFFF8A18A),
    good = Color(0xFF1C7A45), goodBg = Color(0xFFDDF3E5), warn = Color(0xFF9A6200), warnBg = Color(0xFFFCEFCF),
    bad = Color(0xFFC0392B), badBg = Color(0xFFFDE2DD), dark = false,
)

private val Dark = WsColors(
    bgTop = Color(0xFF0B1230), bgBottom = Color(0xFF15265C),
    surface = Color(0xFF16204A), surface2 = Color(0xFF1F2C5E), line = Color(0xFF2C3A72),
    fg = Color(0xFFE8EDFF), muted = Color(0xFF9EABD3),
    accent = Color(0xFF7090FF), accentFg = Color(0xFF071039), accentSoft = Color(0xFF22306A),
    navy = Color(0xFF0A1333), lime = Color(0xFFD9F26A), onLime = Color(0xFF26330A), peach = Color(0xFFF8A18A),
    good = Color(0xFF6FD69A), goodBg = Color(0xFF173A2A), warn = Color(0xFFF0C062), warnBg = Color(0xFF3A2E12),
    bad = Color(0xFFF2907F), badBg = Color(0xFF45201B), dark = true,
)

private val LocalWs = staticCompositionLocalOf { Light }

object Ws {
    val colors: WsColors
        @Composable @ReadOnlyComposable get() = LocalWs.current
}

enum class ThemeMode { LIGHT, DARK, SYSTEM }

private fun WsColors.toScheme() = if (dark) {
    darkColorScheme(
        primary = accent, onPrimary = accentFg, primaryContainer = accentSoft, onPrimaryContainer = fg,
        secondary = accent, secondaryContainer = accentSoft, onSecondaryContainer = fg,
        tertiary = warn, tertiaryContainer = warnBg, background = bgTop, onBackground = fg,
        surface = surface, onSurface = fg, surfaceVariant = surface2, onSurfaceVariant = muted,
        outline = line, outlineVariant = line, surfaceContainer = surface, surfaceContainerHigh = surface,
        surfaceContainerHighest = surface2, surfaceContainerLow = surface, error = bad, errorContainer = badBg,
    )
} else {
    lightColorScheme(
        primary = accent, onPrimary = accentFg, primaryContainer = accentSoft, onPrimaryContainer = fg,
        secondary = accent, secondaryContainer = accentSoft, onSecondaryContainer = fg,
        tertiary = warn, tertiaryContainer = warnBg, background = bgTop, onBackground = fg,
        surface = surface, onSurface = fg, surfaceVariant = surface2, onSurfaceVariant = muted,
        outline = line, outlineVariant = line, surfaceContainer = surface, surfaceContainerHigh = surface,
        surfaceContainerHighest = surface2, surfaceContainerLow = surface, error = bad, errorContainer = badBg,
    )
}

/** ธีมเดียวทั้งแอป ไม่ใช้ dynamic color เพื่อให้หน้าตาเหมือนกันทุกเครื่องของผู้เข้าร่วม */
@Composable
fun SubsscriptionTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val ws = if (dark) Dark else Light
    CompositionLocalProvider(LocalWs provides ws) {
        MaterialTheme(colorScheme = ws.toScheme(), typography = Typography, content = content)
    }
}
