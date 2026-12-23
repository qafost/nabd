package com.qafost.nabd.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.qafost.nabd.R

val Pink = Color(0xFFFF2D78)

val Kufi = FontFamily(Font(R.font.noto_kufi))
val Naskh = FontFamily(Font(R.font.amiri_quran))
val Mono = FontFamily.Monospace

data class Palette(
    val bg: Color,
    val card: Color,
    val line: Color,
    val text: Color,
    val dim: Color,
    val pink: Color = Pink,
)

val DarkPalette = Palette(
    bg = Color(0xFF08080A),
    card = Color(0xFF101014),
    line = Color(0xFF1E1E24),
    text = Color(0xFFF3F3F6),
    dim = Color(0xFF8A8A93),
)

val LightPalette = Palette(
    bg = Color(0xFFF5F5F7),
    card = Color(0xFFFFFFFF),
    line = Color(0xFFE2E2E8),
    text = Color(0xFF0B0B0E),
    dim = Color(0xFF6E6E78),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

object NabdTheme {
    val colors: Palette
        @Composable get() = LocalPalette.current
}

private fun typography() = Typography(
    displayLarge = TextStyle(fontFamily = Kufi, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 56.sp),
    headlineLarge = TextStyle(fontFamily = Kufi, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = Kufi, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = Kufi, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Kufi, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = Kufi, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontFamily = Kufi, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontFamily = Kufi, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 16.sp),
)

@Composable
fun NabdTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(
            colorScheme = if (dark) darkColorScheme(
                primary = Pink, background = palette.bg, surface = palette.card,
                onPrimary = Color(0xFF08080A), onBackground = palette.text, onSurface = palette.text,
            ) else lightColorScheme(
                primary = Pink, background = palette.bg, surface = palette.card,
                onPrimary = Color.White, onBackground = palette.text, onSurface = palette.text,
            ),
            typography = typography(),
            content = content,
        )
    }
}
