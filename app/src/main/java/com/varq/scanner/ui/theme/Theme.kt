package com.varq.scanner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.varq.scanner.data.ThemeMode

/** Varq's colour tokens, taken from the approved design. */
@Immutable
data class VarqColors(
    val ground: Color,
    val surface: Color,
    val sunken: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val good: Color,
    val danger: Color,
    val bar: Color,
    val onBar: Color,
)

val LightVarq = VarqColors(
    ground = Color(0xFFF6F5F2),
    surface = Color(0xFFFFFFFF),
    sunken = Color(0xFFF1EFEA),
    line = Color(0xFFE3E1DB),
    ink = Color(0xFF16181D),
    muted = Color(0xFF5D6068),
    accent = Color(0xFF3D3BF3),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFFECEBFE),
    good = Color(0xFF3F6B4F),
    danger = Color(0xFFB3261E),
    bar = Color(0xFF16181D),
    onBar = Color(0xFFFFFFFF),
)

val DarkVarq = VarqColors(
    ground = Color(0xFF111216),
    surface = Color(0xFF1B1C21),
    sunken = Color(0xFF24252B),
    line = Color(0xFF2E2F36),
    ink = Color(0xFFF2F2F4),
    muted = Color(0xFFA3A5AD),
    accent = Color(0xFF8E8CFF),
    onAccent = Color(0xFF0D0E11),
    accentSoft = Color(0xFF26264A),
    good = Color(0xFF7CC99A),
    danger = Color(0xFFFFB4A0),
    bar = Color(0xFFF2F2F4),
    onBar = Color(0xFF111216),
)

val LocalVarq = staticCompositionLocalOf { LightVarq }

object Varq {
    val colors: VarqColors @Composable get() = LocalVarq.current
}

private val VarqType = Typography(
    headlineLarge = TextStyle(fontSize = 32.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun VarqTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val tokens = if (dark) DarkVarq else LightVarq
    val scheme = if (dark) {
        darkColorScheme(
            primary = tokens.accent, onPrimary = tokens.onAccent, background = tokens.ground,
            surface = tokens.surface, onSurface = tokens.ink, onBackground = tokens.ink,
            surfaceContainerLow = tokens.surface, surfaceContainerHigh = tokens.surface,
        )
    } else {
        lightColorScheme(
            primary = tokens.accent, onPrimary = tokens.onAccent, background = tokens.ground,
            surface = tokens.surface, onSurface = tokens.ink, onBackground = tokens.ink,
            surfaceContainerLow = tokens.surface, surfaceContainerHigh = tokens.surface,
        )
    }
    CompositionLocalProvider(LocalVarq provides tokens) {
        MaterialTheme(colorScheme = scheme, typography = VarqType, content = content)
    }
}
