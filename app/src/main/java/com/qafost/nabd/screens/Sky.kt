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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.AppState
import com.qafost.nabd.data.NextPrayer
import com.qafost.nabd.data.PrayerDay
import com.qafost.nabd.ui.Naskh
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
)

private fun paintOf(sky: Sky): SkyPaint = when (sky) {
    Sky.FAJR -> SkyPaint(
        top = Color(0xFF1B0F38), middle = Color(0xFF35205F), bottom = Color(0xFF55357C),
        glow = Color(0xFF8E5FC0), glowAt = Offset(0.66f, 0.42f), glowSize = 0.62f,
        moon = true, stars = true, silhouette = Color(0xFF0A0518),
    )
    Sky.SUNRISE -> SkyPaint(
        top = Color(0xFFEE7F44), middle = Color(0xFFF6A96E), bottom = Color(0xFFFBD9B4),
        glow = Color(0xFFFFF0B8), glowAt = Offset(0.50f, 0.42f), glowSize = 0.90f,
        moon = false, stars = false, silhouette = Color(0xFF7C3B31), scrim = true,
    )
    Sky.DAY -> SkyPaint(
        top = Color(0xFF2C93D0), middle = Color(0xFF5FBCE6), bottom = Color(0xFFA9DCF2),
        glow = Color(0xFFFFF6C8), glowAt = Offset(0.84f, 0.155f), glowSize = 0.24f,
        moon = false, stars = false, silhouette = Color(0xFF13465F), scrim = true,
    )
    Sky.SUNSET -> SkyPaint(
        top = Color(0xFFD94E7C), middle = Color(0xFF9C4183), bottom = Color(0xFF4E3277),
        glow = Color(0xFFFFC46B), glowAt = Offset(0.50f, 0.42f), glowSize = 0.85f,
        moon = false, stars = false, silhouette = Color(0xFF2A1030),
    )
    Sky.NIGHT -> SkyPaint(
        top = Color(0xFF0B1634), middle = Color(0xFF15224C), bottom = Color(0xFF243469),
        glow = Color(0xFF6C7FD0), glowAt = Offset(0.66f, 0.42f), glowSize = 0.60f,
        moon = true, stars = true, silhouette = Color(0xFF070B1C),
    )
}

/** The sky, the glow, the stars and the skyline. Draws everything; the caller stacks content on top. */
@Composable
fun SkyBackdrop(sky: Sky, modifier: Modifier = Modifier) {
    val paint = remember(sky) { paintOf(sky) }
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
        skyline(paint.silhouette)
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
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glow, glow.copy(alpha = 0.85f)),
            center = centre,
            radius = radius * 1.35f,
        ),
        radius = radius * 1.35f,
        center = centre,
    )
}

/** A drawn silhouette: domes, minarets and low roofs along the bottom of the sky. */
private fun DrawScope.skyline(color: Color) {
    val w = size.width
    val h = size.height
    val base = h * 0.995f
    val path = Path().apply {
        moveTo(0f, base)
        // left low roofs
        lineTo(0f, h * 0.90f)
        lineTo(w * 0.10f, h * 0.90f)
        lineTo(w * 0.10f, h * 0.88f)
        lineTo(w * 0.17f, h * 0.88f)
        // minaret
        lineTo(w * 0.17f, h * 0.78f)
        lineTo(w * 0.185f, h * 0.745f)
        lineTo(w * 0.20f, h * 0.78f)
        lineTo(w * 0.20f, h * 0.88f)
        // big dome
        lineTo(w * 0.26f, h * 0.88f)
        cubicTo(w * 0.28f, h * 0.81f, w * 0.40f, h * 0.81f, w * 0.42f, h * 0.88f)
        // small dome
        lineTo(w * 0.50f, h * 0.88f)
        cubicTo(w * 0.51f, h * 0.855f, w * 0.58f, h * 0.855f, w * 0.59f, h * 0.88f)
        // second minaret
        lineTo(w * 0.64f, h * 0.88f)
        lineTo(w * 0.64f, h * 0.775f)
        lineTo(w * 0.655f, h * 0.735f)
        lineTo(w * 0.67f, h * 0.775f)
        lineTo(w * 0.67f, h * 0.88f)
        // wide dome
        lineTo(w * 0.72f, h * 0.88f)
        cubicTo(w * 0.74f, h * 0.79f, w * 0.90f, h * 0.79f, w * 0.92f, h * 0.88f)
        lineTo(w, h * 0.88f)
        lineTo(w, base)
        close()
    }
    drawPath(path, color)
    // a second, lighter row of roofs in front for depth
    val front = Path().apply {
        moveTo(0f, base)
        lineTo(0f, h * 0.96f)
        lineTo(w * 0.22f, h * 0.96f)
        lineTo(w * 0.22f, h * 0.945f)
        lineTo(w * 0.44f, h * 0.945f)
        lineTo(w * 0.44f, h * 0.97f)
        lineTo(w * 0.70f, h * 0.97f)
        lineTo(w * 0.70f, h * 0.955f)
        lineTo(w, h * 0.955f)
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
            Box(Modifier.fillMaxWidth().onSizeChanged { sheetHeight = it.height }) {
                Box(
                    Modifier.matchParentSize()
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                ) {
                    // the same sky, blurred, drawn at full size so the visible slice is what is
                    // really behind this box — not a stretched copy
                    Box(
                        Modifier
                            .requiredSize(totalW, totalH)
                            .offset(y = -(totalH - with(density) { sheetHeight.toDp() }))
                            .blur(20.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded),
                    ) {
                        SkyBackdrop(sky)
                    }
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.verticalGradient(
                                0f to Color(0xFF120A1E).copy(alpha = 0.55f),
                                0.45f to Color(0xFF120A1E).copy(alpha = 0.74f),
                                1f to Color(0xFF120A1E).copy(alpha = 0.90f),
                            ),
                        ),
                    )
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp)) {
                        Text("القاهرة", color = Color.White.copy(alpha = 0.6f), fontFamily = Plex, fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Text("المواقيت", color = Color.White.copy(alpha = 0.45f), fontFamily = Plex, fontSize = 11.sp)
                    }
                    val rows = day?.times ?: emptyList()
                    rows.forEach { prayer ->
                        val isNext = (previewNextKey ?: next?.prayer?.key) == prayer.key
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isNext) Color.White.copy(alpha = 0.10f) else Color.Transparent)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                prayer.name,
                                color = if (isNext) Color.White else Color.White.copy(alpha = 0.72f),
                                fontFamily = Plex,
                                fontSize = 15.sp,
                                fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            Spacer(Modifier.weight(1f))
                            if (isNext) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.65f),
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            // Large enough and spaced out that ٥ can never be read as ٠ at a glance.
                            Text(
                                formatClock(prayer.time),
                                color = if (isNext) Color.White else Color.White.copy(alpha = 0.88f),
                                fontFamily = Naskh,
                                fontSize = 19.sp,
                                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                letterSpacing = 1.5.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(bottomInset))
                }
            }
        }
    }
}
