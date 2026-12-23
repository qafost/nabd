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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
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
import com.qafost.nabd.data.formatClock
import com.qafost.nabd.player.Playback
import com.qafost.nabd.ui.Divider
import com.qafost.nabd.ui.Mono
import com.qafost.nabd.ui.NabdCard
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.RoundIconButton
import com.qafost.nabd.ui.WaveBars
import com.qafost.nabd.ui.WaveMark
import java.util.Calendar

private val dayList = listOf(67, 68, 69, 70)

@Composable
fun HomeScreen(state: AppState, onOpenReader: (Int) -> Unit, onNavigate: (Route) -> Unit) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val current = Playback.surah ?: dayList.first()
    val chapter = state.quran.chapter(current)
    val total = state.quran.durationOf(current) ?: 0
    val elapsed = Playback.elapsedSeconds()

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
            RoundIconButton(Icons.Rounded.VolumeUp, size = 38.dp, tint = c.dim) {}
            RoundIconButton(Icons.Rounded.MoreHoriz, size = 38.dp, tint = c.dim) { menu = true }
        }

        Row(Modifier.fillMaxWidth().padding(top = 26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
            Mono("NOW PLAYING", Pink, 10)
            Spacer(Modifier.width(8.dp))
            Mono("· $current", c.dim, 10)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(6.dp).clip(CircleShape).background(Pink))
        }

        Text(
            text = chapter.name,
            color = c.text,
            fontSize = 46.sp,
            lineHeight = 58.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )
        Text(
            text = "${Playback.reciter.name} · حفص عن عاصم",
            color = c.dim,
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )

        WaveBars(
            progress = if (Playback.surah == null) 0f else Playback.progress(),
            modifier = Modifier.fillMaxWidth().height(92.dp).padding(top = 20.dp),
        )

        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Mono(formatClock(elapsed), c.text, 11)
            Spacer(Modifier.weight(1f))
            Mono("-" + formatClock((total - elapsed).coerceAtLeast(0)), c.dim, 11)
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RoundIconButton(Icons.Rounded.Repeat, size = 42.dp, tint = if (Playback.repeatSurah) Pink else c.dim) { Playback.toggleRepeat() }
            RoundIconButton(Icons.Rounded.SkipNext, size = 42.dp, tint = c.text) { Playback.next() }
            Box(
                modifier = Modifier.size(66.dp).clip(CircleShape).background(Pink).clickable {
                    if (Playback.surah == null) Playback.play(context, current) else Playback.toggle()
                },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (Playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF08080A),
                    modifier = Modifier.size(32.dp),
                )
            }
            RoundIconButton(Icons.Rounded.SkipPrevious, size = 42.dp, tint = c.text) { Playback.previous() }
            RoundIconButton(Icons.Rounded.Download, size = 42.dp, tint = c.dim) { onNavigate(Route.Settings) }
        }

        Divider(Modifier.padding(top = 26.dp))

        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("قائمة اليوم", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Mono(totalSecondsLabel(state, dayList), c.dim, 11)
        }

        var offset = 0
        dayList.forEachIndexed { index, surah ->
            val ch = state.quran.chapter(surah)
            val dur = state.quran.durationOf(surah) ?: 0
            val isCurrent = surah == current
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onOpenReader(surah) }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(16.dp).height(52.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(1.dp).height(52.dp).background(c.line))
                    Box(
                        Modifier.size(if (isCurrent) 10.dp else 8.dp).clip(CircleShape)
                            .background(if (isCurrent) Pink else c.card)
                            .then(if (isCurrent) Modifier else Modifier),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(ch.name, color = c.text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Mono("${formatClock(dur)} · آية ${ch.ayat}", c.dim, 10)
                }
                Spacer(Modifier.width(12.dp))
                if (isCurrent) {
                    Mono("قيد التشغيل", Pink, 11)
                } else {
                    Mono("بعد ${formatClock(offset)}", c.dim, 11)
                }
            }
            offset += dur
        }

        val fajr = state.prayer?.times?.firstOrNull { it.key == "fajr" }
        if (fajr != null) {
            Divider()
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Mono("الفجر ${fajr.time}", c.dim, 11)
                Spacer(Modifier.weight(1f))
                Mono("بعد ${formatClock(minutesTo(fajr.time) * 60)}", c.dim, 11)
            }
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
    Box(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(text, color = c.text, fontSize = 15.sp)
    }
}

private fun totalSecondsLabel(state: AppState, list: List<Int>): String {
    val total = list.sumOf { state.quran.durationOf(it) ?: 0 }
    return formatClock(total)
}

private fun minutesTo(time: String): Int {
    val parts = time.split(":")
    val target = parts[0].toInt() * 60 + parts[1].toInt()
    val cal = Calendar.getInstance()
    val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    return (target - now + 24 * 60) % (24 * 60)
}
