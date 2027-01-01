package com.qafost.nabd.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
    Accent("green", "أخضر قرآني", Color(0xFF35C77A), Color(0xFF0B6B3A)),
    Accent("gold", "ذهبي", Color(0xFFE0B252), Color(0xFF8A5A00)),
    Accent("navy", "كحلي", Color(0xFF5B8DEF), Color(0xFF1B3F8F)),
)

private val accentPick = androidx.compose.runtime.mutableStateOf(Accents.first())

/** اللون المختار نفسه (مش درجته) — والدرجة بتتحسب من الوضع، فمستحيل الوضع الفاتح ياخد أخضر غامق. */
private val accentResolved = androidx.compose.runtime.mutableStateOf(Accents.first().dark)

/** The single accent colour of the whole app; reading it inside a composable keeps that composable in sync. */
val Pink: Color get() = accentResolved.value

fun setAccent(accent: Accent, dark: Boolean) {
    accentPick.value = accent
    accentResolved.value = if (dark) accent.dark else accent.light
}

fun accentById(id: String?): Accent = Accents.firstOrNull { it.id == id } ?: Accents.first()

/** The one UI font of the whole app: IBM Plex Sans Arabic. */
val Plex = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold),
)
/** خط المصحف نفسه — النص العثماني بيفضل بخطه. */
val Naskh = FontFamily(Font(R.font.amiri_quran))

/**
 * خط واحد للتطبيق كله: العناوين والأرقام والنصوص كلها بنفس العيلة.
 * الأسماء القديمة (Kufi/Mono) اتفضّلت كأسماء مستعارة عشان الشاشات القديمة تفضل شغالة،
 * لكنها كلها بترجع لنفس الخط — مفيش خلط.
 */
val Kufi = Plex
val Mono = Plex

data class Palette(
    val bg: Color,
    val card: Color,
    val line: Color,
    val text: Color,
    val dim: Color,
    val pink: Color = Color(0xFF35C77A),
)

// v3: black surface, hairline rules, one accent. No tinted cards anywhere.
val DarkPalette = Palette(
    bg = Color(0xFF000000),
    card = Color(0xFF121215),
    line = Color(0x17FFFFFF),
    text = Color(0xFFFFFFFF),
    dim = Color(0xFF7E7E86),
)

// The light theme is warm and deep on purpose: ivory-plum paper, plum ink, a rich dark pink
// accent. No white cards on grey, which is what made the first attempt look washed out.
// v3 light: explicit white, near-black ink, the same hairline language.
val LightPalette = Palette(
    bg = Color(0xFFFFFFFF),
    card = Color(0xFFFAFAF9),
    line = Color(0x1A000000),
    text = Color(0xFF0B0B0C),
    dim = Color(0xFF6E6E76),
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


/**
 * v3 design tokens: a black or white surface, one accent, hairline rules instead of cards,
 * and no shadows anywhere. Every value here is measured from the approved 360 renders.
 */
data class Tokens(
    val bg: Color, val fg: Color, val fg2: Color, val dim: Color, val dim2: Color,
    val line: Color, val line2: Color, val accent: Color, val onAccent: Color,
    val bar: Color, val barBorder: Color, val btnBorder: Color,
    val tick: Color, val tickStrong: Color, val soft: Color, val warn: Color,
)

val TokDark = Tokens(
    bg = Color(0xFF000000), fg = Color(0xFFFFFFFF), fg2 = Color(0xFFC9C9CF),
    dim = Color(0xFF7E7E86), dim2 = Color(0xFF5E5E66),
    line = Color(0x17FFFFFF), line2 = Color(0x29FFFFFF),
    accent = Color(0xFF35C77A), onAccent = Color(0xFF04120B),
    bar = Color(0xFF121215), barBorder = Color(0x14FFFFFF), btnBorder = Color(0x24FFFFFF),
    tick = Color(0x2EFFFFFF), tickStrong = Color(0x8CFFFFFF), soft = Color(0x6B35C77A),
    warn = Color(0xFFE8A33D),
)

val TokLight = Tokens(
    bg = Color(0xFFFFFFFF), fg = Color(0xFF0B0B0C), fg2 = Color(0xFF2A2A2E),
    dim = Color(0xFF6E6E76), dim2 = Color(0xFF8A8A92),
    line = Color(0x1A000000), line2 = Color(0x29000000),
    accent = Color(0xFF0B6B3A), onAccent = Color(0xFFFFFFFF),
    bar = Color(0xFFFFFFFF), barBorder = Color(0x1A000000), btnBorder = Color(0x24000000),
    tick = Color(0x2E000000), tickStrong = Color(0x8C000000), soft = Color(0x660B6B3A),
    warn = Color(0xFF9A5B00),
)

val LocalTok = staticCompositionLocalOf { TokDark }

/** The v3 tokens for the current theme. */
val Tok: Tokens @Composable get() = LocalTok.current

/** Hairline rule used everywhere instead of a card edge. */
@Composable
fun Rule(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LocalTok.current.line))
}

/** The one accent capsule button of the design. */
@Composable
fun AccentButton(text: String, modifier: Modifier = Modifier, height: Dp = 59.dp, onClick: () -> Unit) {
    val t = LocalTok.current
    Box(
        modifier.height(height).clip(RoundedCornerShape(height / 2)).background(t.accent).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { Text(text, color = t.onAccent, fontFamily = Kufi, fontSize = 22.sp) }
}

/** The outlined twin of [AccentButton]. */
@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, height: Dp = 59.dp, onClick: () -> Unit) {
    val t = LocalTok.current
    Box(
        modifier.height(height).clip(RoundedCornerShape(height / 2))
            .border(1.dp, t.btnBorder, RoundedCornerShape(height / 2)).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { Text(text, color = t.fg, fontFamily = Plex, fontSize = 20.sp) }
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
    // الـaccent بيتغيّر وقت التشغيل، والدرجة بتتحسب من الوضع هنا نفسِه — مش من state برّه ممكن يتأخر فريم
    val pick = accentPick.value
    val accentNow = if (dark) pick.dark else pick.light
    androidx.compose.runtime.SideEffect {
        if (accentResolved.value != accentNow) accentResolved.value = accentNow
    }
    val base = if (dark) TokDark else TokLight
    val live = base.copy(accent = accentNow, onAccent = if (dark) Color(0xFF04120B) else Color(0xFFFFFFFF))
    CompositionLocalProvider(LocalPalette provides palette, LocalTok provides live) {
        MaterialTheme(
            colorScheme = if (dark) darkColorScheme(
                primary = accentNow, background = palette.bg, surface = palette.card,
                onPrimary = Color(0xFF08080A), onBackground = palette.text, onSurface = palette.text,
            ) else lightColorScheme(
                primary = accentNow, background = palette.bg, surface = palette.card,
                onPrimary = Color.White, onBackground = palette.text, onSurface = palette.text,
            ),
            typography = typography(),
            content = content,
        )
    }
}
