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
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.qafost.nabd.data.computeRing
import com.qafost.nabd.data.durationLabel
import com.qafost.nabd.data.formatClock
import com.qafost.nabd.data.todayStamp
import com.qafost.nabd.player.Playback
import com.qafost.nabd.ui.Mono
import com.qafost.nabd.ui.NabdCard
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.RoundIconButton
import com.qafost.nabd.ui.WaveMark

@Composable
fun HomeScreen(state: AppState, onOpenReader: (Int) -> Unit, onNavigate: (Route) -> Unit) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val day = todayStamp()
    val ring = computeRing(state.prefs, day, state.adhkar, state.prayer)
    val current = Playback.surah ?: 67
    val chapter = state.quran.chapter(current)
    val total = state.quran.durationOf(current) ?: 0
    val elapsed = Playback.elapsedSeconds()
    val progress = if (Playback.surah == null) 0f else Playback.progress()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            WaveMark(Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Text("نبض", color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(c.card)
                    .border(1.dp, if (ring.streak > 0) Pink else c.line, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = "سلسلة ${ring.streak} يوم",
                    color = if (ring.streak > 0) Pink else c.dim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            RoundIconButton(Icons.Rounded.MoreHoriz, size = 38.dp, tint = c.dim) { menu = true }
        }

        Text(
            text = "حلقة اليوم",
            color = c.text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
        )
        Mono("أطول سلسلة ${ring.best} يوم", c.dim, 11)

        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Ring(fraction = ring.percent, size = 250.dp, stroke = 14.dp, onClick = { }) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(ring.percent * 100).toInt()}%", color = c.text, fontSize = 54.sp, fontWeight = FontWeight.Bold)
                    Mono("من حلقة اليوم", c.dim, 11)
                    Spacer(Modifier.height(4.dp))
                    Mono("${ring.tasks.count { it.fraction >= 0.999f }} من ${ring.tasks.size} مهام", c.dim, 10)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        ring.tasks.forEach { task ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(22.dp).clip(CircleShape)
                        .background(if (task.fraction >= 0.999f) Pink else Color.Transparent)
                        .border(1.dp, if (task.fraction >= 0.999f) Pink else c.line, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (task.fraction >= 0.999f) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF08080A), modifier = Modifier.size(12.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(task.title, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Mono(task.detail, c.dim, 10)
                }
                Box(Modifier.width(64.dp).height(3.dp).background(c.line)) {
                    Box(Modifier.fillMaxWidth(task.fraction.coerceIn(0f, 1f)).height(3.dp).background(Pink))
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        NabdCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("مخطِّط الورد", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Mono("${state.prefs.wirdDays} يوم", Pink, 11)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "فاضل ${ring.pagesLeftToday} صفحة النهاردة · ${ring.pagesPerDay} صفحة في اليوم",
                    color = c.dim,
                    fontSize = 12.sp,
                )
                Mono("حوالي ${"%.1f".format(ring.pagesPerDay / 5f)} صفحة بعد كل صلاة", c.dim, 10)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60, 90).forEach { d ->
                        val selected = state.prefs.wirdDays == d
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, if (selected) Pink else c.line, RoundedCornerShape(50))
                                .clickable { state.prefs.wirdDays = d }
                                .padding(horizontal = 16.dp, vertical = 7.dp),
                        ) {
                            Text("$d يوم", color = if (selected) Pink else c.dim, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(c.card)
                .border(1.dp, c.line, RoundedCornerShape(20.dp))
                .clickable { onOpenReader(current) }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(46.dp).clip(CircleShape).background(Pink).clickable {
                    if (Playback.surah == null) Playback.play(context, current) else Playback.toggle()
                },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (Playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF08080A),
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(chapter.name, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Mono("${Playback.reciter.name} · ${formatClock(elapsed)} / ${durationLabel(total)}", c.dim, 10)
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(2.dp).background(c.line)) {
            Box(Modifier.fillMaxWidth(progress).height(2.dp).background(Pink))
        }

        Spacer(Modifier.height(24.dp))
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

@Composable
private fun MenuRow(text: String, onClick: () -> Unit) {
    val c = NabdTheme.colors
    Box(Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(text, color = c.text, fontSize = 15.sp, textAlign = TextAlign.Start)
    }
}
