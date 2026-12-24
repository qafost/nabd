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
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.qafost.nabd.AppState
import com.qafost.nabd.Route
import com.qafost.nabd.data.RingTask
import com.qafost.nabd.data.computeRing
import com.qafost.nabd.data.todayStamp
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.Mono
import com.qafost.nabd.ui.NabdCard
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.SpiritBackground
import java.util.Calendar

/**
 * The first screen: the prayer counter and the next prayer sit at the very top, so the two things
 * he opens the app for never need a scroll. Behind everything runs the spirit background with its
 * translucent pink veil.
 */
@Composable
fun HomeScreen(
    state: AppState,
    onOpenReader: (Int) -> Unit,
    onNavigate: (Route) -> Unit,
    onOpenAdhkar: () -> Unit = {},
) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val day = todayStamp()
    val ring = computeRing(state.prefs, day, state.adhkar, state.prayer)
    val done = ring.tasks.count { it.fraction >= 0.999f }

    val prayers = state.prayer?.times?.filter { it.key != "sunrise" }.orEmpty()
    val nowMinutes = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
    fun minutesOf(time: String): Int {
        val parts = time.split(":")
        return (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
    }
    val prayed = prayers.count { minutesOf(it.time) <= nowMinutes }
    val next = state.prayer?.next()
    val dark = c.bg.luminance() < 0.4f

    SpiritBackground(dark = dark) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("نبض", color = c.dim, fontFamily = Kufi, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(34.dp).clip(CircleShape).border(1.dp, c.line, CircleShape)
                        .clickable { onNavigate(Route.Settings) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = null,
                        tint = c.dim,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("صلّيت النهاردة", color = c.dim, fontFamily = Kufi, fontSize = 12.sp)
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "$prayed".arabicDigits(),
                            color = c.text,
                            fontFamily = Kufi,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            "من ${prayers.size.coerceAtLeast(5)}".arabicDigits(),
                            color = c.dim,
                            fontFamily = Kufi,
                            fontSize = 15.sp,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("باقي", color = c.dim, fontFamily = Kufi, fontSize = 12.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${(prayers.size.coerceAtLeast(5) - prayed).coerceAtLeast(0)} صلوات".arabicDigits(),
                        color = Pink,
                        fontFamily = Kufi,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                prayers.forEach { prayer ->
                    val isNext = next?.prayer?.key == prayer.key
                    val passed = minutesOf(prayer.time) <= nowMinutes
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    when {
                                        passed -> Pink
                                        isNext -> Pink.copy(alpha = 0.35f)
                                        else -> c.line
                                    },
                                ),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            prayer.name,
                            color = if (isNext) Pink else if (passed) c.text else c.dim,
                            fontFamily = Kufi,
                            fontSize = 10.sp,
                            fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.card.copy(alpha = 0.72f))
                    .border(1.dp, Pink.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("الصلاة الجاية", color = c.dim, fontFamily = Kufi, fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Text("باقي", color = c.dim, fontFamily = Kufi, fontSize = 11.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            clockLeft(next?.minutesLeft ?: 0).arabicDigits(),
                            color = Pink,
                            fontFamily = Mono,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            next?.prayer?.name ?: "—",
                            color = c.text,
                            fontFamily = Kufi,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "الأذان ${next?.prayer?.time ?: ""}".arabicDigits(),
                            color = c.dim,
                            fontFamily = Mono,
                            fontSize = 11.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("مهام النهاردة", color = c.text, fontFamily = Kufi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Mono("$done من ${ring.tasks.size}".arabicDigits(), c.dim, 11)
            }
            Spacer(Modifier.height(6.dp))
            ring.tasks.forEach { task ->
                TaskRow(task = task) {
                    when (task.key) {
                        "quran" -> onOpenReader(state.prefs.khatmaPage.coerceIn(1, 604))
                        "tasbih" -> onNavigate(Route.Tasbih)
                        "adhkar_morning", "adhkar_evening" -> onOpenAdhkar()
                        "listen" -> com.qafost.nabd.player.Playback.play(context, com.qafost.nabd.player.Playback.surah ?: 67)
                        else -> onNavigate(Route.Tabs)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (menu) {
        Dialog(onDismissRequest = { menu = false }) {
            NabdCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    MenuRow("الأدعية والختمة") { menu = false; onNavigate(Route.Dua) }
                    MenuRow("السبحة") { menu = false; onNavigate(Route.Tasbih) }
                    MenuRow("القبلة") { menu = false; onNavigate(Route.Qibla) }
                    MenuRow("الإعدادات") { menu = false; onNavigate(Route.Settings) }
                }
            }
        }
    }
}

/** One task line: title and detail on the right, its action and its tick on the left. */
@Composable
private fun TaskRow(task: RingTask, onClick: () -> Unit) {
    val c = NabdTheme.colors
    val finished = task.fraction >= 0.999f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.card.copy(alpha = 0.62f))
            .border(1.dp, if (finished) Pink.copy(alpha = 0.35f) else c.line.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).clip(CircleShape)
                .background(if (finished) Pink else Color.Transparent)
                .border(1.dp, if (finished) Pink else c.line, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (finished) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF0B0710), modifier = Modifier.size(13.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            if (finished) "خلص" else "ابدأ",
            color = if (finished) Pink else c.dim,
            fontFamily = Kufi,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .border(1.dp, if (finished) Pink.copy(alpha = 0.4f) else c.line, RoundedCornerShape(50))
                .padding(horizontal = 11.dp, vertical = 5.dp),
        )
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(task.title.arabicDigits(), color = c.text, fontFamily = Kufi, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
            Text(task.detail.arabicDigits(), color = c.dim, fontFamily = Kufi, fontSize = 10.sp, textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun MenuRow(text: String, onClick: () -> Unit) {
    val c = NabdTheme.colors
    Box(Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(text, color = c.text, fontSize = 15.sp, textAlign = TextAlign.Start)
    }
}

private fun clockLeft(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)

/** The home writes its numbers in Arabic-Indic digits, like the rest of the screen's text. */
internal fun String.arabicDigits(): String = map { ch ->
    if (ch in '0'..'9') '\u0660' + (ch - '0') else ch
}.joinToString("")

private fun Color.luminance(): Float = red * 0.299f + green * 0.587f + blue * 0.114f
