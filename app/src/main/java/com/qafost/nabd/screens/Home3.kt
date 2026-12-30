package com.qafost.nabd.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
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
    val t = Tok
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

    Column(Modifier.fillMaxSize().background(t.bg).padding(horizontal = 24.dp)) {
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

        Spacer(Modifier.height(20.dp))
        Text("الصلاة القادمة", color = t.dim, fontFamily = Plex, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Text(
            next?.prayer?.name ?: "—",
            color = t.fg, fontFamily = Kufi, fontSize = 50.sp, lineHeight = 56.sp,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(countdown(left), color = t.accent, fontFamily = Kufi, fontSize = 29.sp)
            Spacer(Modifier.width(10.dp))
            Text("باقي على الأذان", color = t.dim, fontFamily = Plex, fontSize = 12.sp, modifier = Modifier.padding(bottom = 5.dp))
        }

        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AccentButton("تشغيل الأذان", Modifier.weight(1f), onClick = onPlayAdhan)
            GhostButton("اتجاه القبلة", Modifier.weight(1f), onClick = onOpenQibla)
        }

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val iq = next?.let { Iqama.at(it.prayer.time, rules[it.prayer.key] ?: Iqama.Rule()) }
            Text(
                if (iq != null) "الإقامة ${formatClock(iq)}" else "اضبط وقت الإقامة",
                color = if (iq != null) t.dim2 else t.dim,
                fontFamily = Plex, fontSize = 11.sp,
                modifier = Modifier.clickable { onEditIqama() },
            )
            Spacer(Modifier.weight(1f))
            Text(methodName(state.prefs.calcMethod), color = t.dim2, fontFamily = Plex, fontSize = 11.sp)
        }

        Spacer(Modifier.height(14.dp))
        Rule()
        Column(Modifier.fillMaxWidth().weight(1f)) {
            val times = day?.times.orEmpty()
            times.forEachIndexed { i, p ->
                val on = next?.prayer?.key == p.key
                Row(
                    Modifier.fillMaxWidth().weight(1f),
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
                        clock12(p.time),
                        color = if (on) t.accent else t.dim,
                        fontFamily = Kufi, fontSize = 14.sp,
                    )
                }
                Rule()
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

private fun secOfDay(): Int {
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
