package com.qafost.nabd.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import com.qafost.nabd.ui.Plex
import com.qafost.nabd.ui.Rule
import com.qafost.nabd.ui.Tok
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
    val t = Tok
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
        Spacer(Modifier.height(18.dp))
        Text(
            "القرآن", color = t.fg, fontFamily = Kufi, fontSize = 25.sp,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "مصحف كامل · يعمل من غير إنترنت",
                color = t.dim, fontFamily = Plex, fontSize = 11.sp, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (search) "إلغاء" else "بحث",
                color = if (search) t.accent else t.dim,
                fontFamily = Plex, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable {
                    search = !search
                    if (!search) query = ""
                },
            )
        }

        val last = state.prefs.lastSurah
        if (last > 0) {
            val ch = state.quran.chapter(last)
            Spacer(Modifier.height(20.dp))
            Column(Modifier.fillMaxWidth().clickable { onOpenReader(last) }.padding(horizontal = 24.dp).padding(vertical = 6.dp)) {
                Text("كمّل من حيث وقفت", color = t.dim, fontFamily = Plex, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("سورة ${ch.name}", color = t.fg, fontFamily = Kufi, fontSize = 21.sp)
                    Spacer(Modifier.weight(1f))
                    Text("${ch.ayat} آية".arabicDigits(), color = t.accent, fontFamily = Plex, fontSize = 11.sp)
                }
            }
        }

        if (search) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(t.bar)
                    .border(1.dp, t.line, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    textStyle = TextStyle(color = t.fg, fontSize = 14.sp, fontFamily = Kufi, textAlign = TextAlign.Start),
                    cursorBrush = SolidColor(t.accent),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (query.isBlank()) Text("ابحث عن سورة", color = t.dim, fontSize = 14.sp)
                        inner()
                    },
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Rule(Modifier.padding(horizontal = 24.dp))

        // القارئ الحالي
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .clickable { pickReciter = true },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(t.bar).border(1.dp, t.line, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = t.accent, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text("القارئ", color = t.dim, fontFamily = Plex, fontSize = 11.sp)
            Spacer(Modifier.width(8.dp))
            Text(Playback.reciter.name, color = t.fg, fontFamily = Kufi, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text("تغيير", color = t.accent, fontFamily = Plex, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        Rule(Modifier.padding(horizontal = 24.dp))

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            PillTab("السور", tab == 0) { tab = 0 }
            PillTab("المفضلة", tab == 1) { tab = 1 }
            PillTab("المحمّلة", tab == 2) { tab = 2 }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("السور", color = t.fg, fontFamily = Kufi, fontSize = 17.sp)
            Spacer(Modifier.weight(1f))
            Text("${chapters.size} سورة".arabicDigits(), color = t.dim, fontFamily = Plex, fontSize = 11.sp)
        }
        Spacer(Modifier.height(6.dp))

        if (chapters.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 26.dp), contentAlignment = Alignment.Center) {
                Text(
                    when (tab) {
                        1 -> "لا توجد سور في المفضلة بعد — اضغط علامة الحفظ في القارئ"
                        2 -> "لا توجد سور محمّلة — اضغط أيقونة التحميل هنا"
                        else -> "لا نتائج"
                    },
                    color = t.dim, fontFamily = Plex, fontSize = 11.sp,
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(chapters, key = { it.n }) { chapter ->
                    val downloaded = Downloads.isDownloaded(context, Playback.reciter, chapter.n)
                    val progress = Downloads.progress[chapter.n]
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenReader(chapter.n) }
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(CircleShape).border(1.dp, t.line, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${chapter.n}".arabicDigits(),
                                    color = t.dim, fontFamily = Kufi, fontSize = 12.sp,
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                "سورة ${chapter.name}",
                                color = t.fg, fontFamily = Kufi, fontSize = 17.sp,
                                modifier = Modifier.weight(1f),
                            )
                            if (progress != null && progress < 1f) {
                                Text(
                                    "${(progress * 100).toInt()}%".arabicDigits(),
                                    color = t.accent, fontFamily = Plex, fontSize = 11.sp,
                                )
                            } else {
                                Text("${chapter.ayat} آية".arabicDigits(), color = t.dim, fontFamily = Plex, fontSize = 11.sp)
                                Spacer(Modifier.width(12.dp))
                                Box(
                                    Modifier.size(30.dp).clip(CircleShape).clickable {
                                        if (!downloaded) Downloads.start(context, Playback.reciter, chapter.n, chapter.ayat)
                                    },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = if (downloaded) t.accent else t.dim,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                        Rule(Modifier.padding(horizontal = 24.dp))
                    }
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
