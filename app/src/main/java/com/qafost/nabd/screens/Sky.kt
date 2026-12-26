package com.qafost.nabd.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.imageResource
import com.qafost.nabd.R
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.AppState
import com.qafost.nabd.data.NextPrayer
import com.qafost.nabd.data.PrayerDay
import com.qafost.nabd.ui.Naskh
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.Plex
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * A sky per prayer: the first screen shows the next prayer over a sky that belongs to that prayer —
 * fajr's deep purple with a crescent, sunrise's warm orange, the day's blue, the sunset's pink, and
 * isha's navy with stars. The skyline is drawn, not a picture, so it stays sharp at any size.
 */
enum class Sky(val key: String) {
    FAJR("fajr"),
    SUNRISE("sunrise"),
    DAY("day"),
    ASR("asr"),
    SUNSET("sunset"),
    NIGHT("night");

    companion object {
        /** Which sky belongs to a prayer key: fajr, sunrise, dhuhr/asr, maghrib, isha. */
        fun of(prayerKey: String): Sky = when (prayerKey) {
            "fajr" -> FAJR
            "sunrise" -> SUNRISE
            "dhuhr" -> DAY
            "asr" -> ASR
            "maghrib" -> SUNSET
            else -> NIGHT
        }
    }
}

private data class SkyPaint(
    val top: Color,
    val mid: Color,
    val low: Color,
    val bottom: Color,
    /** لون الشمس/القمر */
    val sun: Color,
    val hillFar: Color,
    val hillNear: Color,
    val silhouette: Color,
    val dune1: Color,
    val dune2: Color,
    val dune3: Color,
    val night: Boolean = false,
    val stars: Boolean = false,
)

/** The stone the skyline is cut from — the nav band uses the same colour so it reads as one scene. */
internal fun silhouetteOf(sky: Sky): Color = paintOf(sky).silhouette

private fun paintOf(sky: Sky): SkyPaint = when (sky) {
    Sky.FAJR -> SkyPaint(
        top = Color(0xFF1A0B33), mid = Color(0xFF3A1F5C), low = Color(0xFF6B3A7A), bottom = Color(0xFFA25E82),
        sun = Color(0xFFEBD8F2), hillFar = Color(0xFF4A2A63), hillNear = Color(0xFF2A1640),
        silhouette = Color(0xFF14081F), dune1 = Color(0xFF22102F), dune2 = Color(0xFF180A24), dune3 = Color(0xFF100618),
        night = true, stars = true,
    )
    Sky.SUNRISE -> SkyPaint(
        top = Color(0xFFE0603C), mid = Color(0xFFEE8558), low = Color(0xFFF5AE7C), bottom = Color(0xFFFFD9B0),
        sun = Color(0xFFFFF6DE), hillFar = Color(0xFFC25A48), hillNear = Color(0xFF8E3A34),
        silhouette = Color(0xFF5C2320), dune1 = Color(0xFF6E2A26), dune2 = Color(0xFF4E1C1C), dune3 = Color(0xFF351112),
    )
    Sky.DAY -> SkyPaint(
        top = Color(0xFF1668A8), mid = Color(0xFF2C8CC4), low = Color(0xFF6FBADB), bottom = Color(0xFFC6E8F5),
        sun = Color(0xFFFFFBE4), hillFar = Color(0xFF3E8CB4), hillNear = Color(0xFF1E5C82),
        silhouette = Color(0xFF0E3A58), dune1 = Color(0xFF17506F), dune2 = Color(0xFF103B54), dune3 = Color(0xFF0A2839),
    )
    Sky.ASR -> SkyPaint(
        top = Color(0xFF26547F), mid = Color(0xFF44759E), low = Color(0xFF8FAFBF), bottom = Color(0xFFE8CFAE),
        sun = Color(0xFFFFF1D2), hillFar = Color(0xFF7A93A8), hillNear = Color(0xFF45647C),
        silhouette = Color(0xFF1B3348), dune1 = Color(0xFF2C4A61), dune2 = Color(0xFF1E3546), dune3 = Color(0xFF132430),
    )
    Sky.SUNSET -> SkyPaint(
        top = Color(0xFFC2443F), mid = Color(0xFFDC6440), low = Color(0xFFF0995C), bottom = Color(0xFFFFC894),
        sun = Color(0xFFFFF0C8), hillFar = Color(0xFFD07A4E), hillNear = Color(0xFF8E3A2E),
        silhouette = Color(0xFF4A1A16), dune1 = Color(0xFF5C231C), dune2 = Color(0xFF3E1714), dune3 = Color(0xFF2A0F0E),
    )
    Sky.NIGHT -> SkyPaint(
        top = Color(0xFF070F26), mid = Color(0xFF122043), low = Color(0xFF1D3160), bottom = Color(0xFF33507F),
        sun = Color(0xFFE3E9F7), hillFar = Color(0xFF22315A), hillNear = Color(0xFF101B33),
        silhouette = Color(0xFF04070F), dune1 = Color(0xFF0B1424), dune2 = Color(0xFF070D18), dune3 = Color(0xFF04070F),
        night = true, stars = true,
    )
}

/**
 * الخلفية الحية: صورة المشهد نفسها (سما برتقالي، شمس، مسجد، كثبان، جمال) بزوم بطيء وبان خفيف
 * وتنفّس إضاءة بسيط. الطبقات المتقدّمة (سحاب بيزحف، parallax) بتتضاف فوقها في [liveOverlays].
 */
@Composable
fun SkyBackdrop(sky: Sky, modifier: Modifier = Modifier, phaseOverride: Float? = null) {
    val image = runCatching { ImageBitmap.imageResource(R.drawable.nabd_sky) }.getOrNull()
    // الحركة كلها على قيمة واحدة، وبتتقرأ جوّه الرسم نفسه: مفيش recomposition لكل فريم
    val phaseState = if (phaseOverride != null) null else {
        val transition = rememberInfiniteTransition(label = "sky")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "skyPhase",
        )
    }
    Canvas(modifier.fillMaxSize()) {
        val phase = phaseOverride ?: phaseState!!.value
        if (image == null) {
            drawRect(Brush.verticalGradient(listOf(paintOf(sky).top, paintOf(sky).bottom)))
            return@Canvas
        }
        // المشهد مربوط بالعرض: المسجد والقبب فوق الكارت، والكثيب بيكمّل لتحت بنفس لونه
        val zoom = 1.00f + 0.10f * phase
        val dstW = size.width * zoom
        val dstH = dstW / SKY_ASPECT
        val wave = kotlin.math.sin(phase * 6.2831855f)
        val panX = 0.005f * wave * size.width
        val panY = 0.008f * wave * size.height
        // مركز الشمس (٦٤.٥٪ من الصورة) عند ٤٨٪ من الشاشة: الشمس والقبة والجمال كلهم فوق الكارت
        val top = size.height * 0.455f - dstH * 0.645f + panY
        val left = (size.width - dstW) / 2f + panX
        drawRect(Color(0xFF1C0B0D))
        val grade = gradeOf(sky)
        val matrix = androidx.compose.ui.graphics.ColorMatrix().apply {
            setToSaturation(grade.saturation)
            val m = values
            for (i in 0 until 20 step 5) {
                m[i] = m[i] * grade.brightness + grade.r / 255f
                m[i + 1] = m[i + 1] * grade.brightness + grade.g / 255f
                m[i + 2] = m[i + 2] * grade.brightness + grade.b / 255f
            }
        }
        drawImage(
            image = image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(image.width, image.height),
            dstOffset = IntOffset(left.toInt(), top.toInt()),
            dstSize = IntSize(dstW.toInt(), dstH.toInt()),
            colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(matrix),
        )
        if (grade.tintAlpha > 0f) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(grade.tint.copy(alpha = grade.tintAlpha), grade.tint.copy(alpha = grade.tintAlpha * 0.45f)),
                ),
            )
        }
        // تنفّس إضاءة ±٢٪
        val breathe = 0.02f * kotlin.math.sin(phase * 6.2831855f)
        if (breathe > 0f) {
            drawRect(Color.White.copy(alpha = breathe))
        } else {
            drawRect(Color.Black.copy(alpha = -breathe))
        }
        liveOverlays(phase, image)
    }
}

/** طبقات متحركة فوق الصورة: سحاب رفيع بيزحف + نبض إضاءة حوالين الشمس. */

/** تدرّج لوني لكل وقت على نفس الصورة: (إضاءة، تشبّع، إزاحة حمراء/خضراء/زرقاء، صبغة، شفافية الصبغة). */
private data class SkyGrade(
    val brightness: Float,
    val saturation: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val tint: Color,
    val tintAlpha: Float,
)

private fun gradeOf(sky: Sky): SkyGrade = when (sky) {
    // فجر: بنفسجي/وردي بارد وخفيف
    Sky.FAJR -> SkyGrade(0.72f, 0.85f, 10f, -6f, 26f, Color(0xFF3B2A6B), 0.42f)
    // شروق: دفء وردي على الحواف
    Sky.SUNRISE -> SkyGrade(0.94f, 1.05f, 18f, 2f, 6f, Color(0xFFFF8A5C), 0.20f)
    // نهار: أفتح وأصفى
    Sky.DAY -> SkyGrade(1.12f, 0.92f, 6f, 10f, 14f, Color(0xFF7FB2E5), 0.16f)
    // عصر: أصفر دافئ
    Sky.ASR -> SkyGrade(1.0f, 0.98f, 14f, 8f, -10f, Color(0xFFE2A24A), 0.18f)
    // مغرب: نفس الحالة الأصلية (صورته)
    Sky.SUNSET -> SkyGrade(1.0f, 1.0f, 0f, 0f, 0f, Color(0x00000000), 0.0f)
    // عشاء: أزرق ليلي غامق
    Sky.NIGHT -> SkyGrade(0.52f, 0.55f, -16f, -10f, 18f, Color(0xFF0B1533), 0.62f)
}

private const val SKY_ASPECT = 736f / 1308f

private fun DrawScope.liveOverlays(phase: Float, image: ImageBitmap) {
    val w = size.width
    val h = size.height
    // الشمس في الصورة عند ٥٠٪ عرض و٦١٪ ارتفاع، نص قطرها ٢٣٪ من العرض
    val sun = Offset(w * 0.50f, h * 0.615f)
    val sunR = w * 0.235f
    val pulse = 0.10f + 0.05f * kotlin.math.sin(phase * 6.2831855f * 2f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF3D6).copy(alpha = pulse * 0.55f), Color.Transparent),
            center = sun,
            radius = sunR * 1.55f,
        ),
        radius = sunR * 1.55f,
        center = sun,
    )
    // شرائط سحاب رفيعة، كل واحد بسرعة مختلفة وبيلف
    val strips = listOf(
        Triple(0.505f, 0.030f, 0.9f),
        Triple(0.560f, 0.020f, 0.6f),
        Triple(0.585f, 0.014f, 1.3f),
    )
    strips.forEachIndexed { i, (y, thickness, speed) ->
        val shift = ((phase * speed + i * 0.33f) % 1f)
        val x = (shift * 2.2f - 1.1f) * w
        val bandH = h * thickness
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color(0xFFFFF0DC).copy(alpha = 0.10f), Color.Transparent),
                startX = x - w * 0.45f,
                endX = x + w * 0.45f,
            ),
            topLeft = Offset(0f, h * y),
            size = Size(w, bandH),
        )
    }
}

private fun DrawScope.stars() {
    // نفس التوزيع كل مرة، عشان السما تبقى ثابتة
    val spots = listOf(
        0.08f to 0.10f, 0.17f to 0.22f, 0.26f to 0.07f, 0.33f to 0.17f, 0.42f to 0.11f,
        0.51f to 0.05f, 0.58f to 0.19f, 0.66f to 0.09f, 0.74f to 0.23f, 0.83f to 0.12f,
        0.91f to 0.06f, 0.12f to 0.30f, 0.88f to 0.28f, 0.47f to 0.27f, 0.70f to 0.33f,
    )
    spots.forEachIndexed { i, (x, y) ->
        drawCircle(
            color = Color.White.copy(alpha = if (i % 3 == 0) 0.85f else 0.45f),
            radius = if (i % 4 == 0) 2.4f else 1.6f,
            center = Offset(size.width * x, size.height * y),
        )
    }
}

private fun crescentPath(centre: Offset, radius: Float): Path {
    val outer = Path().apply {
        addOval(
            Rect(
                left = centre.x - radius, top = centre.y - radius,
                right = centre.x + radius, bottom = centre.y + radius,
            ),
        )
    }
    val bite = Path().apply {
        addOval(
            Rect(
                left = centre.x - radius * 0.62f, top = centre.y - radius * 1.20f,
                right = centre.x + radius * 1.05f, bottom = centre.y + radius * 0.78f,
            ),
        )
    }
    return Path().apply { op(outer, bite, PathOperation.Difference) }
}

private fun hillPath(w: Float, h: Float, top: Float, amp: Float, phase: Float): Path = Path().apply {
    moveTo(0f, h * top)
    cubicTo(
        w * 0.22f, h * (top - amp * 1.4f),
        w * 0.45f, h * (top + amp * 0.5f),
        w * 0.68f, h * (top - amp * 0.6f),
    )
    cubicTo(
        w * 0.82f, h * (top - amp * 1.2f),
        w * 0.92f, h * (top + amp * 0.3f),
        w, h * (top - amp * 0.2f),
    )
    lineTo(w, h)
    lineTo(0f, h)
    close()
}

private fun dunePath(w: Float, h: Float, top: Float, amp: Float, phase: Float): Path = Path().apply {
    moveTo(0f, h * (top + amp * 0.6f))
    cubicTo(
        w * 0.30f, h * (top - amp),
        w * 0.58f, h * (top + amp * 0.9f),
        w, h * (top - amp * 0.5f),
    )
    lineTo(w, h)
    lineTo(0f, h)
    close()
}

/** قبة بصلة (onion dome) على الطراز المملوكي */
private fun onionPath(cx: Float, baseY: Float, r: Float): Path = Path().apply {
    moveTo(cx - r, baseY)
    cubicTo(cx - r * 1.06f, baseY - r * 1.05f, cx - r * 0.62f, baseY - r * 1.20f, cx - r * 0.34f, baseY - r * 1.78f)
    cubicTo(cx - r * 0.20f, baseY - r * 2.16f, cx + r * 0.20f, baseY - r * 2.16f, cx + r * 0.34f, baseY - r * 1.78f)
    cubicTo(cx + r * 0.62f, baseY - r * 1.20f, cx + r * 1.06f, baseY - r * 1.05f, cx + r, baseY)
    close()
}

private fun DrawScope.mosque(w: Float, h: Float, color: Color) {
    val groundY = h * 0.545f
    fun fill(path: Path) = drawPath(path, color)

    // المبنى الأساسي
    fill(
        Path().apply {
            addRect(Rect(w * 0.02f, groundY - h * 0.030f, w * 0.60f, groundY + h * 0.010f))
        },
    )
    // القبة الكبيرة
    fill(onionPath(w * 0.145f, groundY - h * 0.028f, w * 0.080f))
    // قبب أصغر
    fill(onionPath(w * 0.360f, groundY - h * 0.020f, w * 0.048f))
    fill(onionPath(w * 0.470f, groundY - h * 0.016f, w * 0.038f))
    fill(onionPath(w * 0.556f, groundY - h * 0.012f, w * 0.026f))

    // مئذنة شمال (قصيرة) ومئذنة تانية أطول
    fun minaret(x: Float, topY: Float, barWidth: Float) {
        fill(
            Path().apply {
                addRect(Rect(x, topY, x + barWidth, groundY + h * 0.010f))
                // شرفة صغيرة
                addRect(Rect(x - barWidth * 0.55f, topY + h * 0.012f, x + barWidth * 1.55f, topY + h * 0.019f))
            },
        )
        fill(onionPath(x + barWidth / 2f, topY, barWidth * 0.92f))
        drawPath(crescentPath(Offset(x + barWidth / 2f, topY - barWidth * 2.6f), barWidth * 0.55f), color)
    }
    minaret(w * 0.030f, h * 0.452f, w * 0.020f)
    minaret(w * 0.268f, h * 0.424f, w * 0.024f)

    // أهلّة على القبة الكبيرة
    drawPath(crescentPath(Offset(w * 0.145f, groundY - h * 0.028f - w * 0.180f), w * 0.016f), color)
}

private fun DrawScope.camels(w: Float, h: Float, color: Color) {
    val baseY = h * 0.530f
    val s = w * 0.0115f
    fun camel(x: Float, scale: Float) {
        val p = Path()
        val b = scale
        // الجسم
        p.addOval(Rect(x, baseY - b * 1.05f, x + b * 2.0f, baseY))
        // السنام
        p.addOval(Rect(x + b * 0.45f, baseY - b * 1.62f, x + b * 1.45f, baseY - b * 0.55f))
        // الرقبة (بتروح للشمال)
        p.moveTo(x + b * 0.10f, baseY - b * 0.55f)
        p.lineTo(x - b * 0.42f, baseY - b * 1.95f)
        p.lineTo(x - b * 0.16f, baseY - b * 2.02f)
        p.lineTo(x + b * 0.42f, baseY - b * 0.75f)
        p.close()
        // الراس
        p.addOval(Rect(x - b * 0.62f, baseY - b * 2.18f, x - b * 0.02f, baseY - b * 1.78f))
        // الرجلين
        for (i in 0..3) {
            val lx = x + b * (0.28f + i * 0.45f)
            p.addRect(Rect(lx, baseY - b * 0.22f, lx + b * 0.14f, baseY + b * 0.62f))
        }
        drawPath(p, color)
    }
    camel(w * 0.075f, s * 0.95f)
    camel(w * 0.185f, s)
    camel(w * 0.300f, s * 0.88f)
}

/** H:MM:SS, in Arabic-Indic digits. */
internal fun countdownText(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60).arabicDigits()
}

/** Seconds left until the next prayer, counted to the minute aladhan gave. */
internal fun secondsToNext(day: PrayerDay, next: NextPrayer, now: Calendar = Calendar.getInstance()): Int {
    val parts = next.prayer.time.split(":")
    val target = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, if (next.tomorrow) 1 else 0)
        set(Calendar.HOUR_OF_DAY, parts.getOrNull(0)?.toIntOrNull() ?: 0)
        set(Calendar.MINUTE, parts.getOrNull(1)?.toIntOrNull() ?: 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return ((target.timeInMillis - now.timeInMillis) / 1000).toInt().coerceAtLeast(0)
}

/** لون هادي من لون سما كل صلاة، بيتستخدم في كارت المواقيت وخلفية الشريط. */
internal fun skyTint(sky: Sky): Color = Color(0xFF4A1E22)

/**
 * الشاشة الأولى: الصلاة الجاية والعدّاد بالساعة والدقيقة والثانية فوق سماء الصلاة نفسها،
 * وتحتها قايمة الصلوات.
 */
@Composable
fun SkyScreen(
    state: AppState,
    onOpenSettings: () -> Unit,
    onOpenTimes: () -> Unit,
    previewSky: Sky? = null,
    previewCountdown: String? = null,
    previewNextKey: String? = null,
    bottomInset: Dp = 14.dp,
    frosted: ImageBitmap? = null,
    sheetBottomGap: Dp = 0.dp,
    previewPhase: Float? = null,
) {
    val day = state.prayer
    val next = day?.next()
    val sky = previewSky ?: next?.let { Sky.of(it.prayer.key) } ?: Sky.NIGHT
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(previewCountdown) {
        if (previewCountdown != null) return@LaunchedEffect
        while (true) {
            delay(1000)
            tick++
        }
    }
    val shown = previewCountdown ?: run {
        tick.let { }
        if (day != null && next != null) countdownText(secondsToNext(day, next)) else "--:--:--"
    }
    var sheetHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    // المربع بقى بلون السما اللي وراه، مش زجاج رمادي
    // بانل ثابت أسود تقريبًا وشبه شفاف — مش متلوّن من صورة الخلفية
    val sheetTint = Color(0xFF000000)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val totalW = maxWidth
        val totalH = maxHeight
        SkyBackdrop(sky, phaseOverride = previewPhase)
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                        .clickable { onOpenTimes() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                        .clickable { onOpenSettings() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(16.dp))
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "الصلاة الجاية",
                    color = Color.White.copy(alpha = 0.72f),
                    fontFamily = Plex,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    (previewNextKey?.let { k -> day?.times?.firstOrNull { it.key == k }?.name })
                        ?: next?.prayer?.name ?: "—",
                    color = Color.White,
                    fontFamily = Plex,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                // Forced left-to-right: HH:MM:SS must read hours, minutes, seconds, never reversed.
                Text(
                    shown,
                    color = Color.White,
                    fontFamily = Naskh,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(textDirection = TextDirection.Ltr),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "اليوم · ${day?.hijri ?: ""}".arabicDigits(),
                    color = Color.White.copy(alpha = 0.85f),
                    fontFamily = Plex,
                    fontSize = 12.sp,
                )
            }

            Spacer(Modifier.weight(1f))

            // ---- كارت المواقيت: شبكة واحدة (4/8/12/16/24) وكل عمود على محور ثابت ----
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = if (sheetBottomGap > 0.dp) sheetBottomGap else 12.dp),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                0f to sheetTint.copy(alpha = 0.84f),
                                1f to sheetTint.copy(alpha = 0.90f),
                            ),
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(24.dp))
                        .onSizeChanged { sheetHeight = it.height }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "مواقيت الصلاة",
                            color = Color.White.copy(alpha = 0.92f),
                            fontFamily = Plex,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            day?.city ?: "القاهرة",
                            color = Color.White.copy(alpha = 0.55f),
                            fontFamily = Plex,
                            fontSize = 10.sp,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    val rows = day?.times ?: emptyList()
                    rows.forEachIndexed { index, prayer ->
                        val isNext = (previewNextKey ?: next?.prayer?.key) == prayer.key
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isNext) Color.White.copy(alpha = 0.10f) else Color.Transparent)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Spacer(Modifier.weight(1f))
                            // الاسم: عمود ثابت، كل الأسماء على محور واحد
                            Text(
                                prayer.name,
                                modifier = Modifier.width(72.dp),
                                color = if (isNext) Color.White else Color.White.copy(alpha = 0.80f),
                                fontFamily = Plex,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Start,
                                fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            Spacer(Modifier.width(12.dp))
                            // الوقت: عمود ثابت، كل الأوقات على محور واحد
                            // الوقت: أرقام النسخ و«ص/م» ملزوقين وعلى نفس خط الأساس بالظبط
                            val clock = formatClock(prayer.time)
                            val clockTime = clock.substringBefore(' ')
                            val clockSuffix = clock.substringAfter(' ', "")
                            val timeColor = if (isNext) Pink else Color.White.copy(alpha = 0.90f)
                            Row(
                                modifier = Modifier.width(104.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    clockTime,
                                    modifier = Modifier.alignByBaseline(),
                                    color = timeColor,
                                    fontFamily = Naskh,
                                    fontSize = 15.sp,
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                )
                                if (clockSuffix.isNotEmpty()) {
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        clockSuffix,
                                        modifier = Modifier.alignByBaseline(),
                                        color = timeColor.copy(alpha = 0.85f),
                                        fontFamily = Plex,
                                        fontSize = 9.sp,
                                        fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                }
                            }
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(bottomInset))
                }
            }
        }
    }
}
