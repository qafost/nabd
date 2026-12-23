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
import com.qafost.nabd.ui.dotGrid

/**
 * «يومك» — the home of the «الروح» design: the day's five tasks as one list, the ring that fills
 * as they close, and the next prayer underneath. Numbers are the reference screens'.
 */
@Composable
fun HomeScreen(
    state: AppState,
    onOpenReader: (Int) -> Unit,
    onNavigate: (Route) -> Unit,
    onOpenAdhkar: () -> Unit = {},
) {
    val c = NabdTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val day = todayStamp()
    val ring = computeRing(state.prefs, day, state.adhkar, state.prayer)
    val done = ring.tasks.count { it.fraction >= 0.999f }
    val next = state.prayer?.next()

    Box(Modifier.fillMaxSize().dotGrid(c.text)) {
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
                    imageVector = if (c.bg.luminanceIsDark()) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = null,
                    tint = c.dim,
                    modifier = Modifier.size(17.dp),
                )
            }
        }

        Text(
            "يومك",
            color = c.text,
            fontFamily = Kufi,
            fontSize = 32.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        Text(
            "٥ مهام بسيطة، اخلّصها إمتى ما تحب.".arabicDigits(),
            color = c.dim,
            fontFamily = Kufi,
            fontSize = 13.sp,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )

        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.card)
                .border(1.dp, c.line, RoundedCornerShape(24.dp)).padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    Text(
                        if (done == 0) "ابدأ يومك" else "كلّمت $done من ${ring.tasks.size} النهاردة".arabicDigits(),
                        color = c.text,
                        fontFamily = Kufi,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Start,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (done == ring.tasks.size) "خلّصت كل حاجة النهاردة — ما شاء الله."
                        else "فاضل ${ring.tasks.size - done} بس، ولسه في وقت.".arabicDigits(),
                        color = c.dim,
                        fontFamily = Kufi,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Start,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Box(contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.size(78.dp)) {
                        val stroke = 7.dp.toPx()
                        drawArc(
                            color = androidx.compose.ui.graphics.Color(0xFF2A2A31),
                            startAngle = 0f, sweepAngle = 360f, useCenter = false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                            topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
                            size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                        )
                        drawArc(
                            color = Pink,
                            startAngle = -90f,
                            sweepAngle = 360f * ring.percent.coerceIn(0f, 1f),
                            useCenter = false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                            topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
                            size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$done من ${ring.tasks.size}".arabicDigits(), color = c.text, fontFamily = Kufi, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text("النهاردة", color = c.dim, fontFamily = Kufi, fontSize = 9.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Mono("$done من ${ring.tasks.size}".arabicDigits(), c.dim, 11)
            Spacer(Modifier.weight(1f))
            Text("مهام النهاردة", color = c.text, fontFamily = Kufi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(4.dp))
        ring.tasks.forEach { task ->
            TaskRow(task = task) {
                when (task.key) {
                    "quran" -> onOpenReader(state.prefs.khatmaPage.coerceIn(1, 604))
                    "tasbih" -> onNavigate(Route.Tasbih)
                    "adhkar_morning", "adhkar_evening" -> onOpenAdhkar()
                    "listen" -> com.qafost.nabd.player.Playback.play(
                        context,
                        com.qafost.nabd.player.Playback.surah ?: 67,
                    )
                    else -> onNavigate(Route.Tabs)
                }
            }
        }

        if (next != null) {
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("بعد ${clockLeft(next.second)}", color = Pink, fontFamily = Mono, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("الأذان ${next.first.time}".arabicDigits(), color = c.dim, fontFamily = Mono, fontSize = 10.sp)
                }
                Spacer(Modifier.weight(1f))
                Text("الصلاة الجاية: ${next.first.name}", color = c.text, fontFamily = Kufi, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (finished) c.card.copy(alpha = 0.85f) else c.card)
            .border(1.dp, if (finished) Pink.copy(alpha = 0.35f) else c.line, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(24.dp).clip(CircleShape)
                .background(if (finished) Pink else Color.Transparent)
                .border(1.dp, if (finished) Pink else c.line, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (finished) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF08080A), modifier = Modifier.size(14.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            if (finished) "خلص" else "ابدأ",
            color = if (finished) Pink else c.dim,
            fontFamily = Kufi,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .border(1.dp, if (finished) Pink.copy(alpha = 0.4f) else c.line, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(task.title.arabicDigits(), color = c.text, fontFamily = Kufi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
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

private fun clockLeft(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60).arabicDigits()

/** The home writes its numbers in Arabic-Indic digits, like the rest of the screen's text. */
internal fun String.arabicDigits(): String = map { ch ->
    if (ch in '0'..'9') '\u0660' + (ch - '0') else ch
}.joinToString("")

private fun Color.luminanceIsDark(): Boolean = (red * 0.299f + green * 0.587f + blue * 0.114f) < 0.5f
