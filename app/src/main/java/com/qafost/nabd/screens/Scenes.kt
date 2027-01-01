package com.qafost.nabd.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath

/**
 * منظر الصلاة: القوس بقى شباك على سما حقيقية — تدرّج بأربع وقفات، قرص شمس/قمر بهالة،
 * شريطين سحاب بحواف ناعمة، وأفق بخط أفق وظل بيوت ومآذن. كله مرسوم بالكود، مفيش صور.
 */
internal data class PrayerSky(
    val stops: List<Color>,
    val disc: Color,
    val bloom: Color,
    val cloud: Color,
    val silhouette: Color,
    val horizonGlow: Color,
    val onSky: Color,
    val countdown: Color,
    val scrim: Color,
    val night: Boolean = false,
    val crescent: Boolean = false,
    val stars: Int = 0,
)

/** بالِت كل صلاة. variant 0 و1 فرقهم في التكوين (مكان القرص والسحاب وظل البيوت). */
internal fun prayerSkyFor(key: String?, dark: Boolean, variant: Int = 0): PrayerSky {
    val k = key ?: "fajr"
    return when (k) {
        "fajr" -> if (variant == 0) PrayerSky(
            stops = listOf(Color(0xFF1B2350), Color(0xFF3A3D74), Color(0xFF8A6E93), Color(0xFFE9A184), Color(0xFFF7CBA0)),
            disc = Color(0xFFFDF3DC), bloom = Color(0xFFFFE3BC), cloud = Color(0xFFF3C9C0),
            silhouette = Color(0xFF2A2B4A), horizonGlow = Color(0xFFFFD9A8),
            onSky = Color(0xFF171A2E), countdown = Color(0xFF0B6B3A), scrim = Color(0x66FFFFFF),
            crescent = true, stars = 7,
        ) else PrayerSky(
            stops = listOf(Color(0xFF232A57), Color(0xFF4E4677), Color(0xFFB77E86), Color(0xFFF0A97F), Color(0xFFFFD7A6)),
            disc = Color(0xFFFFF1D2), bloom = Color(0xFFFFD2A0), cloud = Color(0xFFFFE0CF),
            silhouette = Color(0xFF312C4C), horizonGlow = Color(0xFFFFC98E),
            onSky = Color(0xFF1A1B30), countdown = Color(0xFF0B6B3A), scrim = Color(0x59FFFFFF),
        )
        "sunrise" -> PrayerSky(
            stops = listOf(Color(0xFF3B2A5E), Color(0xFF8E4E72), Color(0xFFD9746E), Color(0xFFF5A374), Color(0xFFFFD2A0)),
            disc = Color(0xFFFFF0D0), bloom = Color(0xFFFFC08A), cloud = Color(0xFFFFD9C2),
            silhouette = Color(0xFF3A2C4A), horizonGlow = Color(0xFFFFB07A),
            onSky = Color(0xFF1E1830), countdown = Color(0xFF0B6B3A), scrim = Color(0x59FFFFFF),
        )
        "dhuhr" -> PrayerSky(
            stops = listOf(Color(0xFF2E8FD0), Color(0xFF6FB6E6), Color(0xFFA9D8F2), Color(0xFFD9EEFA), Color(0xFFF2FAFF)),
            disc = Color(0xFFFFFDF0), bloom = Color(0xFFFFF6CE), cloud = Color(0xFFFFFFFF),
            silhouette = Color(0xFF7A8FA6), horizonGlow = Color(0xFFFFF8DA),
            onSky = Color(0xFF0E2438), countdown = Color(0xFF0B6B3A), scrim = Color(0x40FFFFFF),
        )
        "asr" -> PrayerSky(
            stops = listOf(Color(0xFF9A6B2E), Color(0xFFC8913F), Color(0xFFE5B969), Color(0xFFF3DCA4), Color(0xFFFBEECB)),
            disc = Color(0xFFFFF8E2), bloom = Color(0xFFFFE2A8), cloud = Color(0xFFFFF1D6),
            silhouette = Color(0xFF6B5330), horizonGlow = Color(0xFFFFE7B0),
            onSky = Color(0xFF2A1E0C), countdown = Color(0xFF0B6B3A), scrim = Color(0x40FFFFFF),
        )
        "maghrib" -> PrayerSky(
            stops = listOf(Color(0xFF2A1B47), Color(0xFF5B2A54), Color(0xFFA5453F), Color(0xFFE0713C), Color(0xFFFFB073)),
            disc = Color(0xFFFFE9C0), bloom = Color(0xFFFFA35E), cloud = Color(0xFFFFC1A0),
            silhouette = Color(0xFF251C36), horizonGlow = Color(0xFFFF9A55),
            onSky = Color(0xFFFDF6EC), countdown = Color(0xFFFFF3DC), scrim = Color(0x4D000000),
        )
        else -> PrayerSky( // isha
            stops = listOf(Color(0xFF060B1E), Color(0xFF0D1738), Color(0xFF16234E), Color(0xFF223464), Color(0xFF324B7E)),
            disc = Color(0xFFF4F7FF), bloom = Color(0xFFBFD4FF), cloud = Color(0xFF2C3E6E),
            silhouette = Color(0xFF070C1C), horizonGlow = Color(0xFF6E8BC4),
            onSky = Color(0xFFF7FAFF), countdown = Color(0xFFBFE6C9), scrim = Color(0x40000000),
            night = true, crescent = true, stars = 22,
        )
    }.let { s ->
        if (!dark) s else s.copy(
            stops = s.stops.map { it.copy(alpha = 1f) },
            scrim = Color(0x44000000),
            onSky = if (s.night) Color(0xFFF7FAFF) else Color(0xFF101318),
        )
    }
}

/** شكل المحراب: قوس نص دايري على قايمة، بنفس هندسة الهيرو. */
internal fun archPath(w: Float, h: Float, inset: Float): Path {
    val left = inset
    val right = w - inset
    val top = inset * 0.25f
    val radius = (right - left) / 2f
    return Path().apply {
        moveTo(left, h)
        lineTo(left, top + radius)
        arcTo(Rect(left, top, right, top + radius * 2f), 180f, 180f, false)
        lineTo(right, h)
        close()
    }
}

@Composable
internal fun PrayerScene(
    variant: Int,
    key: String?,
    dark: Boolean,
    modifier: Modifier = Modifier,
    insetDp: Float = 42f,
    arch: Boolean = true,
) {
    val sky = prayerSkyFor(key, dark, variant)
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val bg = if (dark) Color(0xFF000000) else Color(0xFFFFFFFF)
            if (arch) {
                val path = archPath(size.width, size.height, insetDp * density)
                clipPath(path) { paintScene(sky, variant, bg) }
            } else {
                paintScene(sky, variant, bg)
            }
        }
    }
}

private fun DrawScope.paintScene(sky: PrayerSky, variant: Int, pageBg: Color) {
    // ١) سما متدرّجة من فوق لتحت — أربع وقفات على الأقل
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = sky.stops.mapIndexed { i, c ->
                (i.toFloat() / (sky.stops.size - 1)) to c
            }.toTypedArray(),
        ),
        size = size,
    )

    // ٢) توهّج الأفق: ضوء بيطلع من ورا البيوت
    val horizon = size.height * 0.945f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(sky.horizonGlow.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(size.width / 2f, horizon),
            radius = size.width * 0.75f,
        ),
        radius = size.width * 0.75f,
        center = Offset(size.width / 2f, horizon),
    )

    // ٣) نجوم بتخف كل ما النور يزيد
    if (sky.stars > 0) {
        val rnd = java.util.Random(7L)
        repeat(sky.stars) {
            val x = rnd.nextFloat()
            val y = rnd.nextFloat() * 0.55f
            val r = 0.8f + rnd.nextFloat() * 1.6f
            val a = (1f - y * 1.4f).coerceIn(0.15f, 0.9f)
            drawCircle(Color.White.copy(alpha = a), radius = r * density, center = Offset(size.width * x, size.height * y))
        }
    }

    // ٤) القرص: شمس أو قمر بهالة ناعمة
    val discX = if (variant == 1) size.width * 0.70f else size.width * 0.705f
    val discY = when {
        sky.night -> size.height * 0.315f
        variant == 1 -> size.height * 0.62f
        else -> size.height * 0.315f
    }
    val discR = if (sky.night) size.height * 0.030f else size.height * 0.033f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(sky.bloom.copy(alpha = 0.65f), sky.bloom.copy(alpha = 0.18f), Color.Transparent),
            center = Offset(discX, discY),
            radius = discR * 3.2f,
        ),
        radius = discR * 3.2f,
        center = Offset(discX, discY),
    )
    drawCircle(sky.disc, radius = discR, center = Offset(discX, discY))
    if (sky.crescent) {
        // هلال: قرص تاني بلون السما بيقطع جزء من القمر
        drawCircle(
            sky.stops[1].copy(alpha = 0.98f),
            radius = discR * 0.92f,
            center = Offset(discX - discR * 0.55f, discY - discR * 0.35f),
        )
    }

    // ٥) سحاب: شريطين بحواف ناعمة (بيضات متراكبة بشفافية)
    val clouds = if (variant == 1) 3 else 2
    for (i in 0 until clouds) {
        val y = size.height * (0.24f + i * 0.085f)
        val w = size.width * (0.62f - i * 0.10f)
        val h = size.height * (0.035f - i * 0.006f)
        val cx = size.width * (0.34f + i * 0.22f)
        repeat(4) { k ->
            drawOval(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, sky.cloud.copy(alpha = 0.26f - k * 0.045f), Color.Transparent),
                ),
                topLeft = Offset(cx - w / 2f + k * w * 0.08f, y - h / 2f + k * h * 0.18f),
                size = Size(w * (1f - k * 0.12f), h * (1f + k * 0.25f)),
            )
        }
    }

    // ٦) أفق ناعم: طبقتين غير منتظمتين بدل صف بيوت
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, sky.silhouette.copy(alpha = 0.20f)),
            startY = horizon - size.height * 0.07f, endY = horizon,
        ),
        topLeft = Offset(0f, horizon - size.height * 0.07f),
        size = Size(size.width, size.height * 0.07f),
    )
    skylineLayer(
        color = sky.silhouette.copy(alpha = 0.20f), baseY = size.height * 0.985f, seed = 21L,
        minW = 0.10f, maxW = 0.26f, minH = 0.008f, maxH = 0.026f,
    )
    skylineLayer(
        color = sky.silhouette.copy(alpha = 0.45f), baseY = size.height, seed = 34L,
        minW = 0.13f, maxW = 0.32f, minH = 0.012f, maxH = 0.038f,
    )

    // ٧) سكريم تحت الأرقام وتحت سطر «باقي الأذان»
    drawRect(
        brush = Brush.radialGradient(
            listOf(sky.scrim, Color.Transparent),
            center = Offset(size.width / 2f, size.height * 0.52f),
            radius = size.width * 0.55f,
        ),
        size = size,
    )
    drawRect(
        brush = Brush.radialGradient(
            listOf(sky.scrim.copy(alpha = sky.scrim.alpha * 0.85f), Color.Transparent),
            center = Offset(size.width / 2f, size.height * 0.855f),
            radius = size.width * 0.58f,
        ),
        size = size,
    )

    // ٨) آخر المشهد بيدوب في لون الصفحة — مفيش قطع حاد تحت
    val fadeH = size.height * 0.115f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, pageBg.copy(alpha = 0.28f), pageBg.copy(alpha = 0.72f)),
            startY = size.height - fadeH, endY = size.height,
        ),
        topLeft = Offset(0f, size.height - fadeH),
        size = Size(size.width, fadeH),
    )
}

/** طبقة ظل ناعمة: عروض وارتفاعات متغيّرة، والجناب متدوّبة بتدرّج أفقي. مفيش نمط متكرر. */
private fun DrawScope.skylineLayer(
    color: Color,
    baseY: Float,
    seed: Long,
    minW: Float,
    maxW: Float,
    minH: Float,
    maxH: Float,
) {
    val rnd = java.util.Random(seed)
    var x = -size.width * 0.08f
    while (x < size.width * 1.04f) {
        val w = size.width * (minW + rnd.nextFloat() * (maxW - minW))
        val h = size.height * (minH + rnd.nextFloat() * (maxH - minH))
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, color, color, Color.Transparent),
                startX = x, endX = x + w,
            ),
            topLeft = Offset(x, baseY - h),
            size = Size(w, h + size.height * 0.2f),
        )
        x += w + size.width * (0.01f + rnd.nextFloat() * 0.055f)
    }
}
