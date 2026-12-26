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
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.AppState
import com.qafost.nabd.data.Iqama
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Plex
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.SpiritBackground
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * «المواقيت»: the day's five times with the iqama beside each one, the prayer that is running
 * highlighted, the sunrise row without an iqama, and the masjid card on top.
 */
@Composable
fun TimesScreen(state: AppState, onBack: () -> Unit, onEditIqama: () -> Unit) {
    val c = NabdTheme.colors
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    tick.let { }

    val now = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
    val day = state.prayer
    val rules = remember(state.prefs.revision) { Iqama.read(state.prefs) }
    val next = day?.next()
    val current = day?.times?.filter { it.key != "sunrise" }?.lastOrNull { minutesOf(it.time) <= now }

    SpiritBackground(dark = true) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("المواقيت", color = c.text, fontFamily = Plex, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.size(34.dp).clip(CircleShape).border(1.dp, c.line, CircleShape).clickable { onBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("‹", color = c.dim, fontFamily = Plex, fontSize = 18.sp)
                }
            }
            Spacer(Modifier.height(4.dp))
            if (next != null) {
                Text(
                    "باقي ${next.minutesLeft} دقيقة لـ${next.prayer.name} · إقامتك ${Iqama.at(next.prayer.time, rules[next.prayer.key] ?: Iqama.Rule())?.let { formatClock(it) } ?: "—"}".arabicDigits(),
                    color = c.dim,
                    fontFamily = Plex,
                    fontSize = 12.sp,
                )
            }

            Spacer(Modifier.height(14.dp))
            // مسجدك
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.card.copy(alpha = 0.8f))
                    .border(1.dp, c.line, RoundedCornerShape(18.dp))
                    .clickable { onEditIqama() }
                    .padding(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).border(1.dp, Pink.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = Pink, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                        Text("مسجدك", color = c.dim, fontFamily = Plex, fontSize = 10.sp)
                        Text(
                            state.prefs.masjid.ifBlank { "حدّد مسجدك" },
                            color = c.text,
                            fontFamily = Plex,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        val rule = rules["fajr"] ?: Iqama.Rule()
                        Text(
                            when (rule.mode) {
                                Iqama.OFFSET -> "إقامة ${rule.minutes} دقيقة بعد الأذان".arabicDigits()
                                Iqama.FIXED -> "إقامة ${rule.fixed}".arabicDigits()
                                else -> "لسه ما حددتش الإقامة".arabicDigits()
                            },
                            color = Pink,
                            fontFamily = Plex,
                            fontSize = 11.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            // the table
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.card.copy(alpha = 0.55f))
                    .border(1.dp, c.line, RoundedCornerShape(20.dp))
                    .padding(vertical = 4.dp),
            ) {
                day?.times?.forEach { prayer ->
                    val isSunrise = prayer.key == "sunrise"
                    val running = current?.key == prayer.key
                    val rule = rules[prayer.key] ?: Iqama.Rule()
                    val iqamaTime = if (isSunrise) null else Iqama.at(prayer.time, rule)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (running) Pink.copy(alpha = 0.10f) else Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // name at the right edge, the adhan time beside it, the iqama at the far left
                        Text(
                            prayer.name,
                            color = if (running) Pink else c.text,
                            fontFamily = Plex,
                            fontSize = 19.sp,
                            fontWeight = if (running) FontWeight.Bold else FontWeight.Medium,
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(formatClock(prayer.time), color = c.dim, fontFamily = Plex, fontSize = 15.sp)
                        Spacer(Modifier.weight(1f))
                        Column(horizontalAlignment = Alignment.Start) {
                            if (!isSunrise) {
                                Text("الإقامة", color = c.dim, fontFamily = Plex, fontSize = 9.sp)
                                Text(
                                    iqamaTime?.let { formatClock(it) } ?: "—",
                                    color = if (running) Pink else Pink.copy(alpha = 0.85f),
                                    fontFamily = Plex,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            } else {
                                Text("—", color = c.dim, fontFamily = Plex, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "التوقيت حسب ${
                    when (state.prefs.calcMethod) {
                        5 -> "الهيئة المصرية العامة للمساحة"
                        3 -> "رابطة العالم الإسلامي"
                        4 -> "أم القرى"
                        1 -> "جامعة العلوم الإسلامية بكراتشي"
                        else -> "طريقة ${state.prefs.calcMethod}"
                    }
                } · ${state.prayer?.city ?: "القاهرة"}",
                color = c.dim.copy(alpha = 0.7f),
                fontFamily = Plex,
                fontSize = 10.sp,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun minutesOf(time: String): Int {
    val parts = time.split(":")
    return (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
}
