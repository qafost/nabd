package com.qafost.nabd.screens

import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.AppState
import com.qafost.nabd.data.Iqama
import com.qafost.nabd.ui.AccentButton
import com.qafost.nabd.ui.GhostButton
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.Plex
import com.qafost.nabd.ui.Rule
import com.qafost.nabd.ui.Tok
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * «المواقيت» — the v3 home. The next prayer large, the countdown under it, then the whole day as
 * one hairline timeline. Layout, spacing and type come straight from the approved 360 renders.
 */
@Composable
fun HomeTimes(
    state: AppState,
    onOpenQibla: () -> Unit,
    onPlayAdhan: () -> Unit,
    onEditIqama: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val base = Tok
    // حالة «الأذان دلوقتي»: نفس الشاشة بالحرف، بس الخلفية بتبقى أخضر غامق والقوس أبيض
    // والعدّاد بيتحول لإقامة، والقايمة بتفضل زي ما هي.
    val adhanKey = com.qafost.nabd.notify.AdhanService.active
    val t = if (adhanKey == null) base else base.copy(
        bg = androidx.compose.ui.graphics.Color.Transparent,
        fg = androidx.compose.ui.graphics.Color.White,
        fg2 = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f),
        dim = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f),
        dim2 = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.66f),
        line = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f),
        line2 = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.32f),
        accent = androidx.compose.ui.graphics.Color.White,
        onAccent = base.accent,
        btnBorder = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f),
    )
    var sec by remember { mutableIntStateOf(secOfDay()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            sec = secOfDay()
        }
    }

    val day = state.prayer
    val rules = remember(state.prefs.revision) { Iqama.read(state.prefs) }
    val next = day?.next(sec / 60)
    val left = if (next == null) 0 else {
        val target = day.minutesOf(next.prayer.time) * 60 + (if (next.tomorrow) 24 * 3600 else 0)
        (target - sec).coerceAtLeast(0)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                if (adhanKey == null) {
                    // في وضع الخلفية المشهد هو مصدر النور الوحيد — نشيل التوهّج الأخضر
                    // الدارك أسود بجد: مفيش تلوين أخضر للصفحة، والأخضر أكسنت بس
                    val glow = when {
                        base.bg == androidx.compose.ui.graphics.Color(0xFF000000) -> 0f
                        sceneStyleOverride == 0 -> 0.16f
                        else -> 0.05f
                    }
                    Brush.verticalGradient(
                        listOf(base.accent.copy(alpha = glow), base.accent.copy(alpha = glow * 0.3f), androidx.compose.ui.graphics.Color.Transparent),
                        startY = 0f,
                        endY = 900f,
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(base.accent, androidx.compose.ui.graphics.Color(0xFF095C30), androidx.compose.ui.graphics.Color(0xFF0A6236)),
                    )
                },
            ),
    ) {
        // شبكة النقط: في أعلى الشاشة بس وبتتلاشى قبل الاسم
        Canvas(Modifier.fillMaxWidth().height(132.dp)) {
            val step = 46f * density
            val r = 2.6f * density
            val dotColor = if (adhanKey == null && base.bg != androidx.compose.ui.graphics.Color(0xFF000000)) base.accent else androidx.compose.ui.graphics.Color.White
            var y = 8f
            while (y < size.height) {
                val fade = (1f - y / size.height).coerceIn(0f, 1f)
                var x = step / 2f
                while (x < size.width) {
                    drawCircle(dotColor.copy(alpha = 0.16f * fade * fade), r, androidx.compose.ui.geometry.Offset(x, y))
                    x += step
                }
                y += step
            }
        }
        androidx.compose.runtime.CompositionLocalProvider(com.qafost.nabd.ui.LocalTok provides t) {
            HomeColumn(
                t = t, base = base, adhanKey = adhanKey, day = day, next = next, left = left,
                state = state, onOpenQibla = onOpenQibla, onPlayAdhan = onPlayAdhan,
                onEditIqama = onEditIqama, onOpenSettings = onOpenSettings, sec = sec,
            )
        }
    }
}

@Composable
private fun HomeColumn(
    t: com.qafost.nabd.ui.Tokens,
    base: com.qafost.nabd.ui.Tokens,
    adhanKey: String?,
    day: com.qafost.nabd.data.PrayerDay?,
    next: com.qafost.nabd.data.NextPrayer?,
    left: Int,
    state: AppState,
    onOpenQibla: () -> Unit,
    onPlayAdhan: () -> Unit,
    onEditIqama: () -> Unit,
    onOpenSettings: () -> Unit,
    sec: Int,
) {
    val rules = remember(state.prefs.revision) { Iqama.read(state.prefs) }
    // الشاشات القصيرة كانت بتضغط الليستة لصفر (خطوط فاضية بس). الحل إن القوس بيتصغّر
    // مع الشاشة والليستة تاخد الباقي، مش إن الليستة تتصغّر لحد ما تختفي.
    BoxWithConstraints(Modifier.fillMaxSize()) {
    // شاشة قصيرة؟ بنسكرول بدل ما نضغط كل حاجة لحد ما تتلخبط.
    // بنقيس من شاشة الجهاز نفسها، مش من قيد التخطيط (اللي بيطلع غلط جوه ComposeView)
    val screenH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
    val compact = screenH < 700.dp
    val sceneOn = sceneStyleOverride != 0
    val compactHero = prayerCardsOverride && compactHeroOverride
    val heroH = if (compactHero) 152.dp else if (compact) 250.dp else (maxHeight * if (sceneOn) 0.31f else 0.29f).coerceIn(200.dp, 248.dp)
    Column(
        Modifier.fillMaxSize()
            .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                (day?.city ?: "القاهرة") + " · " + gregorianToday(),
                color = t.dim, fontFamily = Plex, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.weight(1f))
            Text(day?.hijri ?: "", color = t.dim2, fontFamily = Plex, fontSize = 11.sp)
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(30.dp).clip(CircleShape).clickable { onOpenSettings() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = "الإعدادات",
                    tint = t.dim,
                    modifier = Modifier.size(17.dp),
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        // الهيرو: القوس بيأطّر اسم الصلاة والعدّاد بس، ورجليه بتوقف فوق الأزرار
        Box(Modifier.fillMaxWidth().height(heroH)) {
            val sceneKey = next?.prayer?.key ?: day?.times?.firstOrNull()?.key
            val sceneDark = base.bg == androidx.compose.ui.graphics.Color(0xFF000000)
            val darkPage = sceneDark
            val scene = if (sceneStyleOverride != 0) prayerSkyFor(sceneKey, sceneDark, sceneStyleOverride - 1) else null
            if (scene != null && !compactHero) {
                PrayerScene(sceneStyleOverride - 1, sceneKey, sceneDark, Modifier.fillMaxSize())
            }
            Canvas(if (compactHero) Modifier.size(0.dp) else Modifier.fillMaxSize()) {
                val stroke = 1.2f * density
                val top = 10f * density
                val bottom = size.height - 2f * density
                val inset = 42f * density
                val archColor = if (adhanKey == null) base.accent.copy(alpha = 0.26f) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.34f)
                val shoulder = size.height * 0.54f
                val pull = shoulder - (shoulder - top) * 0.86f
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(inset, bottom)
                    lineTo(inset, shoulder)
                    cubicTo(inset, pull, size.width * 0.37f, top, size.width / 2f, top)
                    cubicTo(size.width * 0.63f, top, size.width - inset, pull, size.width - inset, shoulder)
                    lineTo(size.width - inset, bottom)
                }
                drawPath(
                    path,
                    archColor,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
                )
                // تظليل خفيف جوه القوس بيدي عمق من غير أي ظل
                // الدارك أسود: جوه القوس شعرة أفتح من الصفحة، مش أخضر مغسول
                val fill = when {
                    scene != null -> androidx.compose.ui.graphics.Color.Transparent
                    adhanKey != null -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.06f)
                    darkPage -> androidx.compose.ui.graphics.Color(0xFF0C0C0E)
                    else -> base.accent.copy(alpha = 0.05f)
                }
                drawPath(path, fill)
            }
            Column(
                Modifier.align(if (scene != null && !compactHero) Alignment.TopCenter else Alignment.Center)
                    .padding(top = if (scene != null) 20.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (adhanKey == null) "الصلاة القادمة" else "حان الآن",
                    color = scene?.onSky?.copy(alpha = 0.72f) ?: t.dim,
                    fontFamily = Plex, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    next?.prayer?.name ?: "—",
                    color = scene?.onSky ?: t.fg, fontFamily = Kufi,
                    fontSize = if (compactHero) 34.sp else if (scene != null) 44.sp else 50.sp,
                    lineHeight = if (compactHero) 40.sp else if (scene != null) 50.sp else 56.sp,
                )
                Spacer(Modifier.height(6.dp))
                if (adhanKey == null) {
                    Text(
                        countdown(left), color = scene?.countdown ?: t.accent, fontFamily = Kufi,
                        fontSize = if (compactHero) 22.sp else if (scene != null) 27.sp else 30.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "باقي على الأذان",
                        color = scene?.onSky?.copy(alpha = if (scene.night) 1f else 0.85f) ?: t.dim,
                        fontFamily = Plex, fontSize = 12.sp,
                    )
                } else {
                    // الإقامة بعد كام — والوقت الأصلي للأذان تحته
                    val prayer = next?.prayer
                    val iq = prayer?.let { Iqama.at(it.time, rules[it.key] ?: Iqama.Rule()) }
                    val mins = if (iq != null && prayer != null) Iqama.minutesBetween(prayer.time, iq) else null
                    // عدّاد الإقامة الحي — نفس صيغة العدّاد التاني
                    val iqLeft = if (mins != null && prayer != null && next != null && day != null) {
                        val target = (day.minutesOf(prayer.time) + mins) * 60 +
                            (if (next.tomorrow) 24 * 3600 else 0)
                        (target - sec).let { if (it < 0 || it > mins * 60) mins * 60 else it }
                    } else null
                    Text(
                        when {
                            iqLeft != null -> "الإقامة بعد ${countdown(iqLeft)}"
                            iq != null -> "الإقامة ${formatClock(iq)}"
                            else -> "حان الآن وقت الصلاة"
                        },
                        color = t.fg, fontFamily = Kufi, fontSize = 22.sp,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "الأذان ${prayer?.let { formatClock(it.time) } ?: ""}",
                        color = t.dim, fontFamily = Plex, fontSize = 12.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AccentButton("تشغيل الأذان", Modifier.weight(1f), onClick = onPlayAdhan)
            GhostButton("اتجاه القبلة", Modifier.weight(1f), onClick = onOpenQibla)
        }

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val iq = next?.let { Iqama.at(it.prayer.time, rules[it.prayer.key] ?: Iqama.Rule()) }
            // لسه زرار — السهم بيوضّح إنه بيتظبط منه وقت الإقامة
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onEditIqama() }
                    .padding(horizontal = 2.dp, vertical = 2.dp),
            ) {
                Text(
                    if (iq != null) "الإقامة ${formatClock(iq)}" else "اضبط وقت الإقامة",
                    color = if (iq != null) t.dim else t.dim2,
                    fontFamily = Plex, fontSize = 11.sp,
                )
                Text("‹", color = if (iq != null) t.dim else t.dim2, fontFamily = Plex, fontSize = 13.sp)
            }
            Spacer(Modifier.weight(1f))
            Text(methodName(state.prefs.calcMethod), color = t.dim2, fontFamily = Plex, fontSize = 11.sp)
        }

        Spacer(Modifier.height(14.dp))
        Rule()
        // ارتفاع الصف بيتحسب من المساحة الحقيقية ÷ ٦ — كده الستة بيدخلوا دايماً
        // ومستحيل صف يوصل صفر زي ما حصل على جهاز محمد.
        BoxWithConstraints(
            Modifier.fillMaxWidth()
                .then(if (compact) Modifier else Modifier.weight(1f))
                .padding(bottom = if (compact) 0.dp else 70.dp),
        ) {
            val rowH = if (compact) 46.dp else maxHeight / 6
            // اتجاه بديل (مش منشور): كل صلاة كارت لوحده بمنظرها، في صف أفقي
            if (prayerCardsOverride) {
                val cards = day?.times.orEmpty()
                // الصف بيدور على الصلاة الجاية، فهي أول كارت من الأول
                val cardsState = androidx.compose.foundation.lazy.rememberLazyListState()
                androidx.compose.foundation.lazy.LazyRow(
                    Modifier.fillMaxWidth(),
                    state = cardsState,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val curIdx = cards.indexOfFirst { it.key == next?.prayer?.key }.coerceAtLeast(0)
                    val ordered = cards.drop(curIdx) + cards.take(curIdx)
                    items(ordered.size) { i ->
                        val p = ordered[i]
                        val on = next?.prayer?.key == p.key
                        val cardsDark = base.bg == androidx.compose.ui.graphics.Color(0xFF000000)
                        val sky = prayerSkyFor(p.key, cardsDark, 0)
                        Box(
                            Modifier.width(122.dp).height(212.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(t.bg)
                                .border(1.dp, if (on) t.accent else t.line, RoundedCornerShape(18.dp)),
                        ) {
                            Column(Modifier.fillMaxSize()) {
                                Box(Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(16.dp))) {
                                    PrayerScene(0, p.key, cardsDark, Modifier.fillMaxSize(), arch = false)
                                    // المشهد بيدوب في لون الكارت بدل ما يقف على خط
                                    Box(
                                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(26.dp)
                                            .background(
                                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                                    listOf(androidx.compose.ui.graphics.Color.Transparent, t.bg),
                                                ),
                                            ),
                                    )
                                }
                                Column(
                                    Modifier.fillMaxWidth().padding(vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        p.name,
                                        color = if (on) t.accent else t.fg,
                                        fontFamily = Kufi,
                                        fontSize = 14.sp,
                                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        formatClock(p.time),
                                        color = t.dim,
                                        fontFamily = Kufi,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (!prayerCardsOverride) Column(Modifier.fillMaxSize()) {
            val times = day?.times.orEmpty()
            times.forEachIndexed { i, p ->
                val on = next?.prayer?.key == p.key
                Row(
                    Modifier.fillMaxWidth().height(rowH),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (on) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(t.accent))
                        Spacer(Modifier.width(9.dp))
                    }
                    Text(
                        p.name,
                        color = if (on) t.accent else t.fg2,
                        fontFamily = Kufi, fontSize = 15.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        formatClock(p.time),
                        color = if (on) t.accent else t.dim,
                        fontFamily = Kufi, fontSize = 14.sp,
                    )
                }
                Rule()
            }
            Spacer(Modifier.height(6.dp))
            }
        }
        if (compact) Spacer(Modifier.height(92.dp)) // البار العايم
    }
    }
}

/** Test hook: fixes the wall clock so renders are deterministic. Never set in the app. */
internal var clockOverride: (() -> Int)? = null

/** Test hook: يختار ستايل الخلفية في الرندر. 0 = من غير خلفية (الافتراضي لحد ما يتختار). */
internal var sceneStyleOverride: Int = 0

/** اتجاه الكروت الأفقية — رندر تجريبي بس، مش منشور. */
internal var prayerCardsOverride: Boolean = false

/** نسخة تانية: الكروت هي العنصر الأساسي والهيرو بقى هيدر صغير. */
internal var compactHeroOverride: Boolean = false

private fun secOfDay(): Int {
    clockOverride?.let { return it() }
    val c = Calendar.getInstance()
    return c.get(Calendar.HOUR_OF_DAY) * 3600 + c.get(Calendar.MINUTE) * 60 + c.get(Calendar.SECOND)
}

/** 01:24:36 — hours without a leading zero, the way the approved render shows it. */
private fun countdown(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "$h:${"%02d".format(m)}:${"%02d".format(s)}" else "$m:${"%02d".format(s)}"
}

/** "05:12" -> "5:12" — 12-hour clock without the suffix, as the design shows it. */
private fun clock12(time: String): String {
    val parts = time.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: return time
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val display = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return "$display:${"%02d".format(minute)}"
}

private fun gregorianToday(): String {
    val c = Calendar.getInstance()
    val weekday = when (c.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SATURDAY -> "السبت"
        Calendar.SUNDAY -> "الأحد"
        Calendar.MONDAY -> "الاثنين"
        Calendar.TUESDAY -> "الثلاثاء"
        Calendar.WEDNESDAY -> "الأربعاء"
        Calendar.THURSDAY -> "الخميس"
        else -> "الجمعة"
    }
    val months = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
    )
    val month = months.getOrElse(c.get(Calendar.MONTH)) { "" }
    return "$weekday ${c.get(Calendar.DAY_OF_MONTH)} $month".arabicDigits()
}

private fun methodName(method: Int): String = when (method) {
    4 -> "أم القرى"
    3 -> "رابطة العالم الإسلامي"
    2 -> "ISNA"
    5 -> "الهيئة المصرية"
    else -> "الهيئة المصرية"
}
