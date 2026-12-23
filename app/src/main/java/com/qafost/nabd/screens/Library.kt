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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.qafost.nabd.AppState
import com.qafost.nabd.data.Chapter
import com.qafost.nabd.data.Downloads
import com.qafost.nabd.data.Reciter
import com.qafost.nabd.data.durationLabel
import com.qafost.nabd.data.formatClock
import com.qafost.nabd.data.Reciters
import com.qafost.nabd.player.Playback
import com.qafost.nabd.ui.Divider
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.Mono
import com.qafost.nabd.ui.NabdCard
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.PillTab
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.RoundIconButton
import com.qafost.nabd.ui.TopBar

@Composable
fun LibraryScreen(
    state: AppState,
    onOpenReader: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    startTab: Int = 0,
) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(startTab) }
    var search by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var pickReciter by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val chapters: List<Chapter> = when (tab) {
        1 -> state.quran.chapters.filter { state.prefs.isFavorite(it.n) }
        2 -> Downloads.downloadedSurahs(context, Playback.reciter).mapNotNull { n ->
            state.quran.chapters.firstOrNull { it.n == n }
        }
        else -> state.quran.chapters
    }.filter { query.isBlank() || it.name.contains(query.trim()) }

    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = "المكتبة",
            actions = {
                RoundIconButton(if (search) Icons.Rounded.Close else Icons.Rounded.Search, size = 38.dp, tint = c.dim) {
                    search = !search
                    if (!search) query = ""
                }
            },
        )

        if (search) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(c.card)
                    .border(1.dp, c.line, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    textStyle = TextStyle(color = c.text, fontSize = 14.sp, fontFamily = Kufi, textAlign = TextAlign.Start),
                    cursorBrush = SolidColor(Pink),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (query.isBlank()) Text("ابحث عن سورة", color = c.dim, fontSize = 14.sp)
                        inner()
                    },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(c.card)
                .border(1.dp, c.line, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(c.bg), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = Pink, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(Playback.reciter.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.clip(RoundedCornerShape(50)).border(1.dp, c.line, RoundedCornerShape(50))
                    .clickable { pickReciter = true }.padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text("تغيير", color = c.dim, fontSize = 12.sp)
            }
        }

        val dayList = listOf(67, 68, 69, 70)
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("قائمة اليوم", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Mono(durationLabel(dayList.mapNotNull { state.quran.durationOf(it) }.takeIf { it.isNotEmpty() }?.sum()), c.dim, 10)
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            dayList.forEach { n ->
                val ch = state.quran.chapter(n)
                val playing = Playback.surah == n
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenReader(n) }.padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (playing) Pink else c.line))
                    Spacer(Modifier.width(10.dp))
                    Text(ch.name, color = c.text, fontSize = 14.sp, fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Normal)
                    Spacer(Modifier.weight(1f))
                    Mono(durationLabel(state.quran.durationOf(n)), c.dim, 10)
                    Spacer(Modifier.width(10.dp))
                    RoundIconButton(Icons.Rounded.PlayArrow, size = 30.dp, tint = if (playing) Pink else c.dim) {
                        Playback.play(context, n, 0)
                    }
                }
                Divider(Modifier.padding(start = 17.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            PillTab("السور", tab == 0) { tab = 0 }
            PillTab("المفضلة", tab == 1) { tab = 1 }
            PillTab("المحمّلة", tab == 2) { tab = 2 }
        }

        if (chapters.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(30.dp), contentAlignment = Alignment.TopCenter) {
                Mono(
                    when (tab) {
                        1 -> "لا توجد سور في المفضلة بعد — اضغط علامة الحفظ في القارئ"
                        2 -> "لا توجد سور محمّلة — اضغط أيقونة التحميل في القارئ"
                        else -> "لا نتائج"
                    },
                    c.dim, 11,
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(chapters, key = { it.n }) { chapter ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenReader(chapter.n) }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Mono("${chapter.n}", c.dim, 12)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text(chapter.name, color = c.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            Mono(
                                "${chapter.ayat} آية · صفحة ${chapter.page} · ${if (chapter.makki) "مكية" else "مدنية"}",
                                c.dim, 10,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        val progress = Downloads.progress[chapter.n]
                        if (progress != null && progress < 1f) {
                            Mono("${(progress * 100).toInt()}%", Pink, 10)
                        } else {
                            RoundIconButton(
                                Icons.Rounded.Download,
                                size = 32.dp,
                                tint = if (Downloads.isDownloaded(context, Playback.reciter, chapter.n)) Pink else c.dim,
                            ) {
                                Downloads.start(context, Playback.reciter, chapter.n, chapter.ayat)
                            }
                            RoundIconButton(Icons.Rounded.PlayArrow, size = 34.dp, tint = c.dim) {
                                Playback.play(context, chapter.n, 0)
                            }
                        }
                    }
                    Divider(Modifier.padding(horizontal = 20.dp))
                }
            }
        }
    }

    if (pickReciter) {
        ReciterPicker(
            current = Playback.reciter,
            onPick = { r ->
                state.prefs.reciterId = r.id
                Playback.setReciter(context, r)
                pickReciter = false
            },
            onDismiss = { pickReciter = false },
        )
    }
}

@Composable
fun ReciterPicker(current: Reciter, onPick: (Reciter) -> Unit, onDismiss: () -> Unit) {
    val c = NabdTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        NabdCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 10.dp)) {
                Text(
                    "القرّاء · تلاوة مرتّلة",
                    color = c.dim,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )
                LazyColumn(Modifier.heightIn(max = 430.dp)) {
                    items(Reciters.all, key = { it.id }) { r ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(r) }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                r.name,
                                color = if (r.id == current.id) Pink else c.text,
                                fontSize = 15.sp,
                                fontWeight = if (r.id == current.id) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                            )
                            if (r.id == current.id) {
                                Mono("✓", Pink, 12)
                            }
                        }
                    }
                }
            }
        }
    }
}
