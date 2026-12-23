package com.qafost.nabd.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.composed
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.qafost.nabd.R

data class Accent(val id: String, val name: String, val dark: Color, val light: Color)

val Accents = listOf(
    Accent("green", "أخضر قرآني", Color(0xFF35C77A), Color(0xFF0F7A46)),
    Accent("gold", "ذهبي", Color(0xFFE0B252), Color(0xFF8A5A00)),
    Accent("navy", "كحلي", Color(0xFF5B8DEF), Color(0xFF1B3F8F)),
    Accent("maroon", "نبيتي", Color(0xFFE0526E), Color(0xFF9B1B36)),
    Accent("pink", "وردي", Color(0xFFFF2D78), Color(0xFF8E0E3E)),
)

private val accentState = androidx.compose.runtime.mutableStateOf(Accents.last().dark)

/** The single accent colour of the whole app; reading it inside a composable keeps that composable in sync. */
val Pink: Color get() = accentState.value

fun setAccent(accent: Accent, dark: Boolean) {
    accentState.value = if (dark) accent.dark else accent.light
}

fun accentById(id: String?): Accent = Accents.firstOrNull { it.id == id } ?: Accents.last()

val Kufi = FontFamily(Font(R.font.noto_kufi))

/** The v2 identity: IBM Plex Sans Arabic for everything that is not Quran text. */
val Plex = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold),
)
val Naskh = FontFamily(Font(R.font.amiri_quran))
val Mono = FontFamily.Monospace

data class Palette(
    val bg: Color,
    val card: Color,
    val line: Color,
    val text: Color,
    val dim: Color,
    val pink: Color = Color(0xFFFF2D78),
)

val DarkPalette = Palette(
    bg = Color(0xFF150813),
    card = Color(0xFF260D1F),
    line = Color(0xFF3A1630),
    text = Color(0xFFFFFFFF),
    dim = Color(0xFFB9A3B0),
)

// The light theme is warm and deep on purpose: ivory-plum paper, plum ink, a rich dark pink
// accent. No white cards on grey, which is what made the first attempt look washed out.
val LightPalette = Palette(
    bg = Color(0xFFEADCE2),
    card = Color(0xFFF4E9ED),
    line = Color(0xFFD2BAC4),
    text = Color(0xFF24101C),
    dim = Color(0xFF6B4E5B),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

/**
 * «الروح» foundation: the dotted backdrop of every screen. Pitch, dot size and dot alpha are
 * measured from the reference screens (25dp pitch, 1.2dp dot, white at 5%).
 */
fun Modifier.dotGrid(color: Color = Color.White): Modifier = composed {
    drawBehind {
        val pitch = 25.dp.toPx()
        val radius = 1.2.dp.toPx()
        var y = pitch / 2f
        while (y < size.height) {
            var x = pitch / 2f
            while (x < size.width) {
                drawCircle(color = color.copy(alpha = 0.05f), radius = radius, center = Offset(x, y))
                x += pitch
            }
            y += pitch
        }
    }
}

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
