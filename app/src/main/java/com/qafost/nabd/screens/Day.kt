package com.qafost.nabd.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.AppState
import com.qafost.nabd.Route
import com.qafost.nabd.data.Iqama
import com.qafost.nabd.data.PrayerTime
import com.qafost.nabd.data.todayStamp
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Plex
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.SpiritBackground
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * «اليوم» — the whole app in one screen: the five prayers as a timeline with the next one open and
 * counting down, the iqama time the prayer really starts at, then «لحظتك» and «ورد النهاردة».
 */
@Composable
fun DayScreen(
    state: AppState,
    onOpenAdhkar: () -> Unit,
    onOpenIqama: () -> Unit,
    onOpenReader: (Int) -> Unit,
    onOpenTimes: () -> Unit,
) {
    val c = NabdTheme.colors
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    tick.let { }

    val now = Calendar.getInstance()
    val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val day = state.prayer
    val prayers = day?.times?.filter { it.key != "sunrise" }.orEmpty()
    val rules = remember(state.prefs.revision) { Iqama.read(state.prefs) }
    val next = day?.next()
    val prayed = prayers.count { minutesOf(it.time) <= nowMinutes }
    val weekday = weekdayName(now.get(Calendar.DAY_OF_WEEK))

    SpiritBackground(dark = true) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            // ---- header ----
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        "$weekday ${day?.hijri ?: ""}".arabicDigits(),
                        color = c.dim,
                        fontFamily = Plex,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.clickable { onOpenTimes() }, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "القاهرة",
                            color = c.text,
                            fontFamily = Plex,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, Pink.copy(alpha = 0.5f), RoundedCornerShape(50))
                                .background(Pink.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                        ) {
                            Text(
                                "$prayed من ${prayers.size.coerceAtLeast(5)}".arabicDigits(),
                                color = Pink,
                                fontFamily = Plex,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                WaveBadge()
            }

            Spacer(Modifier.height(14.dp))

            // ---- the timeline ----
            if (day == null) {
                Box(Modifier.fillMaxWidth().padding(vertical = 60.dp), contentAlignment = Alignment.Center) {
                    Text("جارٍ تحميل المواقيت…", color = c.dim, fontFamily = Plex, fontSize = 13.sp)
                }
            } else {
                prayers.forEach { prayer ->
                    PrayerRow(
                        prayer = prayer,
                        isNext = next?.first?.key == prayer.key,
                        passed = minutesOf(prayer.time) <= nowMinutes,
                        leftMinutes = if (next?.first?.key == prayer.key) next.second else 0,
                        tomorrow = next != null && minutesOf(next.first.time) <= nowMinutes,
                        rule = rules[prayer.key] ?: Iqama.Rule(),
                        onIqama = onOpenIqama,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---- لحظتك ----
            val evening = nowMinutes >= 13 * 60
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.card.copy(alpha = 0.85f))
                    .border(1.dp, Pink.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .clickable { onOpenAdhkar() }
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(Pink),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF150813), modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                        Text(
                            if (evening) "لحظتك بعد العصر" else "لحظتك بعد الفجر",
                            color = c.dim,
                            fontFamily = Plex,
                            fontSize = 11.sp,
                        )
                        Text(
                            if (evening) "أذكار المساء" else "أذكار الصباح",
                            color = c.text,
                            fontFamily = Plex,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "${state.adhkar.size} ذكر · دقايق معدودة".arabicDigits(),
                            color = c.dim,
                            fontFamily = Plex,
                            fontSize = 11.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---- ورد النهاردة ----
            val target = if (state.prefs.wirdDays > 0) com.qafost.nabd.data.DayMath.pagesPerDay(state.prefs.wirdDays) else 20
            val done = state.prefs.quranPagesToday
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.card.copy(alpha = 0.7f))
                    .border(1.dp, c.line, RoundedCornerShape(20.dp))
                    .clickable { onOpenReader(state.prefs.khatmaPage.coerceIn(1, 604)) }
                    .padding(16.dp),
            ) {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("ورد النهاردة", color = c.text, fontFamily = Plex, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        Text(
                            "$done من $target صفحة".arabicDigits(),
                            color = c.dim,
                            fontFamily = Plex,
                            fontSize = 11.sp,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        val shown = target.coerceAtMost(20)
                        repeat(shown) { i ->
                            val on = i < (done * shown / target.coerceAtLeast(1))
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (on) Pink else c.line),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/** One line of the prayer timeline: a rail on the right, the prayer, and the next one opened up. */
@Composable
private fun PrayerRow(
    prayer: PrayerTime,
    isNext: Boolean,
    passed: Boolean,
    leftMinutes: Int,
    rule: Iqama.Rule,
    onIqama: () -> Unit,
    tomorrow: Boolean = false,
) {
    val c = NabdTheme.colors
    val iqamaTime = Iqama.at(prayer.time, rule)
    Row(Modifier.fillMaxWidth().padding(vertical = if (isNext) 8.dp else 6.dp)) {
        // rail
        Column(Modifier.width(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(if (isNext) 14.dp else 9.dp)
                    .clip(CircleShape)
                    .background(if (passed) Pink else if (isNext) c.bg else c.line)
                    .border(if (isNext) 2.dp else 0.dp, if (isNext) Pink else Color.Transparent, CircleShape),
            )
            Box(
                Modifier
                    .width(1.dp)
                    .height(if (isNext) 64.dp else 34.dp)
                    .background(c.line),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            if (isNext) {
                Row(verticalAlignment = Alignment.Bottom) {
                    if (tomorrow) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, Pink.copy(alpha = 0.7f), RoundedCornerShape(50))
                                .background(Pink.copy(alpha = 0.12f))
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        ) {
                            Text("بكرة", color = Pink, fontFamily = Plex, fontSize = 11.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        prayer.name,
                        color = c.text,
                        fontFamily = Plex,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        formatClock(prayer.time).arabicDigits(),
                        color = c.dim,
                        fontFamily = Plex,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (leftMinutes >= 60) "${leftMinutes / 60} ساعة و${leftMinutes % 60} دقيقة" else "$leftMinutes دقيقة").arabicDigits(),
                        color = Pink,
                        fontFamily = Plex,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("باقي", color = c.dim, fontFamily = Plex, fontSize = 13.sp)
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(listOf(c.line, Pink, Color(0xFF8B3BD6))),
                        ),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (iqamaTime != null) "الإقامة ${formatClock(iqamaTime)} · ${ruleText(rule)}".arabicDigits() else "دوس لتحدد إقامة مسجدك",
                    color = if (iqamaTime != null) c.dim else Pink,
                    fontFamily = Plex,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { onIqama() },
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (passed) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Pink,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        formatClock(prayer.time).arabicDigits(),
                        color = if (passed) c.dim.copy(alpha = 0.7f) else c.dim,
                        fontFamily = Plex,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        prayer.name,
                        color = if (passed) c.dim.copy(alpha = 0.8f) else c.dim,
                        fontFamily = Plex,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

private fun ruleText(rule: Iqama.Rule): String = when (rule.mode) {
    Iqama.OFFSET -> "بعد الأذان بـ${rule.minutes} دقيقة".arabicDigits()
    Iqama.FIXED -> "وقت ثابت".arabicDigits()
    else -> "".arabicDigits()
}

private fun minutesOf(time: String): Int {
    val parts = time.split(":")
    return (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
}

/** 05:14 -> ٥:١٤ ص */
internal fun formatClock(time: String): String {
    val parts = time.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: return time
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val suffix = if (hour < 12) "ص" else "م"
    val display = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return "$display:${"%02d".format(minute)} $suffix".arabicDigits()
}

private fun weekdayName(day: Int): String = when (day) {
    Calendar.SATURDAY -> "السبت"
    Calendar.SUNDAY -> "الأحد"
    Calendar.MONDAY -> "الاثنين"
    Calendar.TUESDAY -> "الثلاثاء"
    Calendar.WEDNESDAY -> "الأربعاء"
    Calendar.THURSDAY -> "الخميس"
    else -> "الجمعة"
}

/** The wave mark in a soft circle, as the design puts it top-left. */
@Composable
private fun WaveBadge() {
    val c = NabdTheme.colors
    Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
        com.qafost.nabd.ui.WaveMark(Modifier.size(38.dp), bar = c.text, dot = Pink)
    }
}
