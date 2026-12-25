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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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
    SUNSET("sunset"),
    NIGHT("night");

    companion object {
        /** Which sky belongs to a prayer key: fajr, sunrise, dhuhr/asr, maghrib, isha. */
        fun of(prayerKey: String): Sky = when (prayerKey) {
            "fajr" -> FAJR
            "sunrise" -> SUNRISE
            "dhuhr", "asr" -> DAY
            "maghrib" -> SUNSET
            else -> NIGHT
        }
    }
}

private data class SkyPaint(
    val top: Color,
    val middle: Color,
    val bottom: Color,
    val glow: Color,
    val glowAt: Offset,      // fraction of width/height
    val glowSize: Float,     // fraction of width
    val moon: Boolean,
    val stars: Boolean,
    val silhouette: Color,
    val scrim: Boolean = false,
    /** غيوم وهيز */
    val clouds: Boolean = true,
    /** لون تلوين صورة المسجد عشان تبان جزء من المشهد مش صورة ملزوقة */
    val mosqueTint: Color = Color(0xFFAFC4DC),
)

/** The stone the skyline is cut from — the nav band uses the same colour so it reads as one scene. */
internal fun silhouetteOf(sky: Sky): Color = paintOf(sky).silhouette

private fun paintOf(sky: Sky): SkyPaint = when (sky) {
    Sky.FAJR -> SkyPaint(
        top = Color(0xFF1B0F38), middle = Color(0xFF35205F), bottom = Color(0xFF55357C),
        glow = Color(0xFF8E5FC0), glowAt = Offset(0.66f, 0.42f), glowSize = 0.62f,
        moon = true, stars = true, silhouette = Color(0xFF0A0518),
        mosqueTint = Color(0xFF3E4668),
    )
    Sky.SUNRISE -> SkyPaint(
        top = Color(0xFFEE7F44), middle = Color(0xFFF6A96E), bottom = Color(0xFFFBD9B4),
        glow = Color(0xFFFFF0B8), glowAt = Offset(0.50f, 0.42f), glowSize = 0.90f,
        moon = false, stars = false, silhouette = Color(0xFF7C3B31), scrim = true,
        mosqueTint = Color(0xFF8C6A5A),
    )
    Sky.DAY -> SkyPaint(
        top = Color(0xFF2C93D0), middle = Color(0xFF5FBCE6), bottom = Color(0xFFA9DCF2),
        glow = Color(0xFFFFF6C8), glowAt = Offset(0.84f, 0.155f), glowSize = 0.24f,
        moon = false, stars = false, silhouette = Color(0xFF13465F), scrim = true,
        mosqueTint = Color(0xFF5A6E8C),
    )
    Sky.SUNSET -> SkyPaint(
        top = Color(0xFFD94E7C), middle = Color(0xFF9C4183), bottom = Color(0xFF4E3277),
        glow = Color(0xFFFFC46B), glowAt = Offset(0.50f, 0.42f), glowSize = 0.85f,
        moon = false, stars = false, silhouette = Color(0xFF2A1030),
        mosqueTint = Color(0xFF7A5A66),
    )
    Sky.NIGHT -> SkyPaint(
        top = Color(0xFF0B1634), middle = Color(0xFF15224C), bottom = Color(0xFF243469),
        glow = Color(0xFF6C7FD0), glowAt = Offset(0.66f, 0.42f), glowSize = 0.60f,
        moon = true, stars = true, silhouette = Color(0xFF070B1C),
        mosqueTint = Color(0xFF2E3550),
    )
}

/** The sky, the glow, the stars and the skyline. Draws everything; the caller stacks content on top. */
@Composable
fun SkyBackdrop(sky: Sky, modifier: Modifier = Modifier) {
    val paint = remember(sky) { paintOf(sky) }
    val mosque = runCatching { ImageBitmap.imageResource(R.drawable.mosque_cairo) }.getOrNull()
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(paint.top, paint.middle, paint.bottom)))
        // soft light around the sun or the moon
        val centre = Offset(size.width * paint.glowAt.x, size.height * paint.glowAt.y)
        val radius = size.width * paint.glowSize
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(paint.glow.copy(alpha = 0.55f), paint.glow.copy(alpha = 0.0f)),
                center = centre,
                radius = radius,
            ),
            radius = radius,
            center = centre,
        )
        if (paint.scrim) {
            drawRect(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.28f),
                    0.45f to Color.Black.copy(alpha = 0.0f),
                    startY = 0f,
                    endY = size.height * 0.6f,
                ),
            )
        }
        if (paint.stars) stars(paint)
        if (paint.moon) crescent(centre, size.width * 0.075f)
        else sun(centre, size.width * 0.085f, paint.glow)
        // غيوم خفيفة وهيز عند الأفق عشان السما تبان طبيعية
        if (paint.clouds) {
            haze(paint, size)
            clouds(paint, size)
        }
        // المسجد: صورة حقيقية (CC0) مقصوصة من سماها، متغمقة عشان تبقى سيلويت
        if (mosque != null) {
            val dw = size.width * 1.06f
            val mh = dw * mosque.height / mosque.width
            val top = size.height - mh
            val left = (size.width - dw) / 2f
            drawImage(
                image = mosque,
                dstOffset = IntOffset(left.toInt(), top.toInt()),
                dstSize = IntSize(dw.toInt(), mh.toInt()),
                colorFilter = ColorFilter.tint(paint.mosqueTint, BlendMode.Modulate),
            )
            // ضباب خفيف على القاعدة يوصل المسجد بالسما (يبدأ شفاف من فوق عشان مفيش خط)
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.65f to paint.silhouette.copy(alpha = 0.10f),
                    1f to paint.silhouette.copy(alpha = 0.42f),
                    startY = top,
                    endY = size.height,
                ),
                topLeft = Offset(left, top),
                size = Size(dw, mh),
            )
        } else {
            skyline(paint.silhouette)
        }
    }
}

private fun DrawScope.stars(paint: SkyPaint) {
    // a fixed scatter, so the sky looks the same every time the screen is opened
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

private fun DrawScope.crescent(centre: Offset, radius: Float) {
    val outer = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                left = centre.x - radius, top = centre.y - radius,
                right = centre.x + radius, bottom = centre.y + radius,
            ),
        )
    }
    val bite = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                left = centre.x - radius * 0.55f, top = centre.y - radius * 0.94f,
                right = centre.x + radius * 1.45f, bottom = centre.y + radius * 1.06f,
            ),
        )
    }
    drawPath(Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, outer, bite), Color(0xFFFFF7E2))
}

private fun DrawScope.sun(centre: Offset, radius: Float, glow: Color) {
    // هالة واسعة حوالين الشمس
    drawCircle(
        brush = Brush.radialGradient(
            0f to glow.copy(alpha = 0.50f),
            0.40f to glow.copy(alpha = 0.18f),
            1f to glow.copy(alpha = 0f),
            center = centre,
            radius = radius * 4.4f,
        ),
        radius = radius * 4.4f,
        center = centre,
    )
    // قرص الشمس بحواف ناعمة
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFFFFFCEE),
            0.70f to glow.copy(alpha = 0.92f),
            1f to glow.copy(alpha = 0f),
            center = centre,
            radius = radius * 1.22f,
        ),
        radius = radius * 1.22f,
        center = centre,
    )
}

/** A drawn silhouette: domes, minarets and low roofs along the bottom of the sky. */
/** هيز أفقي فوق خط المسجد + غيوم رقيقة، الاتنين بتدرّج ناعم من غير حواف */
private fun DrawScope.haze(paint: SkyPaint, size: Size) {
    drawRect(
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.55f to paint.glow.copy(alpha = 0.10f),
            0.80f to paint.glow.copy(alpha = 0.16f),
            1f to Color.Transparent,
            startY = size.height * 0.30f,
            endY = size.height * 0.74f,
        ),
    )
}

private fun DrawScope.clouds(paint: SkyPaint, size: Size) {
    // (x, y, نصف العرض, نصف الارتفاع, الشفافية) بنسب من الشاشة
    val bands = listOf(
        floatArrayOf(0.20f, 0.26f, 0.30f, 0.018f, 0.085f),
        floatArrayOf(0.62f, 0.20f, 0.34f, 0.014f, 0.060f),
        floatArrayOf(0.84f, 0.34f, 0.26f, 0.020f, 0.075f),
        floatArrayOf(0.36f, 0.42f, 0.42f, 0.024f, 0.070f),
        floatArrayOf(0.72f, 0.52f, 0.36f, 0.022f, 0.055f),
        floatArrayOf(0.10f, 0.56f, 0.30f, 0.018f, 0.045f),
    )
    bands.forEach { b ->
        val cx = size.width * b[0]
        val cy = size.height * b[1]
        val rx = size.width * b[2]
        val ry = size.height * b[3]
        val a = b[4]
        withTransform({ scale(1f, ry / rx, pivot = Offset(cx, cy)) }) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(paint.glow.copy(alpha = a), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = rx,
                ),
                radius = rx,
                center = Offset(cx, cy),
            )
        }
    }
}

private fun DrawScope.skyline(color: Color) {
    val w = size.width
    val h = size.height
    // يغطي لآخر بكسل، عشان مفيش شريط سما يبان تحت الشريط العائم
    val base = h * 1.0f
    // السيلويت مضغوط ناحية القاع، عشان الشريط العائم يفضل على سما والمآذن تبان من فوقه
    fun y(f: Float) = h - (h - h * f) * 0.78f
    val path = Path().apply {
        moveTo(0f, base)
        // left low roofs
        lineTo(0f, y(0.90f))
        lineTo(w * 0.10f, y(0.90f))
        lineTo(w * 0.10f, y(0.88f))
        lineTo(w * 0.17f, y(0.88f))
        // minaret
        lineTo(w * 0.17f, y(0.78f))
        lineTo(w * 0.185f, y(0.745f))
        lineTo(w * 0.20f, y(0.78f))
        lineTo(w * 0.20f, y(0.88f))
        // big dome
        lineTo(w * 0.26f, y(0.88f))
        cubicTo(w * 0.28f, y(0.81f), w * 0.40f, y(0.81f), w * 0.42f, y(0.88f))
        // small dome
        lineTo(w * 0.50f, y(0.88f))
        cubicTo(w * 0.51f, y(0.855f), w * 0.58f, y(0.855f), w * 0.59f, y(0.88f))
        // second minaret
        lineTo(w * 0.64f, y(0.88f))
        lineTo(w * 0.64f, y(0.775f))
        lineTo(w * 0.655f, y(0.735f))
        lineTo(w * 0.67f, y(0.775f))
        lineTo(w * 0.67f, y(0.88f))
        // wide dome
        lineTo(w * 0.72f, y(0.88f))
        cubicTo(w * 0.74f, y(0.79f), w * 0.90f, y(0.79f), w * 0.92f, y(0.88f))
        lineTo(w, y(0.88f))
        lineTo(w, base)
        close()
    }
    drawPath(path, color)
    // a second, lighter row of roofs in front for depth
    val front = Path().apply {
        moveTo(0f, base)
        lineTo(0f, y(0.96f))
        lineTo(w * 0.22f, y(0.96f))
        lineTo(w * 0.22f, y(0.945f))
        lineTo(w * 0.44f, y(0.945f))
        lineTo(w * 0.44f, y(0.97f))
        lineTo(w * 0.70f, y(0.97f))
        lineTo(w * 0.70f, y(0.955f))
        lineTo(w, y(0.955f))
        lineTo(w, base)
        close()
    }
    drawPath(front, color.copy(alpha = 0.55f))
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
internal fun skyTint(sky: Sky): Color = when (sky) {
    Sky.FAJR -> Color(0xFF2C1B4E)
    Sky.SUNRISE -> Color(0xFF6A2A22)
    Sky.DAY -> Color(0xFF133A61)
    Sky.SUNSET -> Color(0xFF5A1B3C)
    Sky.NIGHT -> Color(0xFF12102E)
}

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
    val sheetTint = skyTint(sky)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val totalW = maxWidth
        val totalH = maxHeight
        // the whole screen is sky; the list floats over it on frosted glass
        SkyBackdrop(sky)
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                        .clickable { onOpenTimes() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(17.dp))
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                        .clickable { onOpenSettings() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(17.dp))
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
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
                Spacer(Modifier.height(6.dp))
                // Forced left-to-right: HH:MM:SS must read hours, minutes, seconds, never reversed.
                Text(
                    shown,
                    color = Color.White,
                    fontFamily = Naskh,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(textDirection = TextDirection.Ltr),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "اليوم · ${day?.hijri ?: ""}".arabicDigits(),
                    color = Color.White.copy(alpha = 0.85f),
                    fontFamily = Plex,
                    fontSize = 12.sp,
                )
            }

            Spacer(Modifier.weight(1f))

            // ---- the list: frosted glass, so the times stay sharp and the mosque stays behind ----
            // the gap under the sheet is padding on the wrapper, so the list keeps its full height
            Box(Modifier.fillMaxWidth()) {
              Box(
                  Modifier
                      .fillMaxWidth()
                      .padding(start = 14.dp, end = 14.dp)
                      .padding(bottom = if (sheetBottomGap > 0.dp) sheetBottomGap else 10.dp),
              ) {
                Box(Modifier.fillMaxWidth().onSizeChanged { sheetHeight = it.height }) {
                Box(
                    Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                0f to sheetTint.copy(alpha = 0.96f),
                                0.55f to sheetTint.copy(alpha = 0.985f),
                                1f to sheetTint.copy(alpha = 1f),
                            ),
                        ),
                )
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.10f)),
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 6.dp),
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
                        Text("القاهرة", color = Color.White.copy(alpha = 0.55f), fontFamily = Plex, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(2.dp))
                    val rows = day?.times ?: emptyList()
                    rows.forEachIndexed { index, prayer ->
                        val isNext = (previewNextKey ?: next?.prayer?.key) == prayer.key
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isNext) Color.White.copy(alpha = 0.13f) else Color.Transparent)
                                .height(36.dp)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isNext) Pink else Color.White.copy(alpha = 0.16f)),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                prayer.name,
                                color = if (isNext) Color.White else Color.White.copy(alpha = 0.78f),
                                fontFamily = Plex,
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            Spacer(Modifier.weight(1f))
                            if (isNext) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = Pink,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(7.dp))
                            }
                            // Large enough and spaced out that ٥ can never be read as ٠ at a glance.
                            Text(
                                formatClock(prayer.time),
                                color = if (isNext) Color.White else Color.White.copy(alpha = 0.86f),
                                fontFamily = Naskh,
                                fontSize = 17.sp,
                                lineHeight = 20.sp,
                                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                letterSpacing = 1.5.sp,
                            )
                        }
                        if (index != rows.lastIndex) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 28.dp)
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.07f)),
                            )
                        }
                    }
                    Spacer(Modifier.height(bottomInset))
                }
              }
            }
            }
        }
    }
}
