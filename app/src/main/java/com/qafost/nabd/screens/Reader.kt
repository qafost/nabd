package com.qafost.nabd.screens

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import com.qafost.nabd.ui.Plex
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.qafost.nabd.AppState
import com.qafost.nabd.data.Downloads
import com.qafost.nabd.data.durationLabel
import com.qafost.nabd.data.formatClock
import com.qafost.nabd.player.Playback
import com.qafost.nabd.ui.Mono
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Naskh
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.RoundIconButton
import com.qafost.nabd.ui.TopBar

@Composable
fun ReaderScreen(state: AppState, surah: Int, onBack: () -> Unit) {
    LaunchedEffect(surah) { state.prefs.lastSurah = surah }

    val c = NabdTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chapter = state.quran.chapter(surah)
    val verses = state.quran.versesOf(surah)
    val listState = rememberLazyListState()
    val playingHere = Playback.surah == surah
    val current = if (playingHere) Playback.ayah.coerceIn(1, verses.size.coerceAtLeast(1)) else 1
    val total = state.quran.durationOf(surah) ?: 0
    val elapsed = if (playingHere) Playback.elapsedSeconds() else 0
    val progress = if (playingHere) Playback.progress() else 0f
    var speedOpen by remember { mutableStateOf(false) }

    LaunchedEffect(current, playingHere) {
        if (playingHere) {
            runCatching { listState.animateScrollToItem((current - 1).coerceIn(0, (verses.size - 1).coerceAtLeast(0))) }
        }
    }

    Column(Modifier.fillMaxSize()) {
        // ---- رأس المصحف (رسم ٢): «المصحف» صغير، اسم السورة كبير، مكية/مدنية · عدد الآيات، وخط وردي ----
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    Text("المصحف", color = c.dim, fontFamily = Plex, fontSize = 11.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        chapter.name,
                        color = c.text,
                        fontFamily = Plex,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${if (chapter.makki) "مكية" else "مدنية"} · ${chapter.ayat} آية".arabicDigits(),
                        color = c.dim,
                        fontFamily = Plex,
                        fontSize = 11.sp,
                    )
                }
                // وردك
                val wirdTarget = if (state.prefs.wirdDays > 0) com.qafost.nabd.data.DayMath.pagesPerDay(state.prefs.wirdDays) else 20
                Box(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.card.copy(alpha = 0.8f))
                        .border(1.dp, c.line, RoundedCornerShape(14.dp))
                        .clickable { onBack() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text("وردك", color = c.dim, fontFamily = Plex, fontSize = 10.sp)
                        Text(
                            "${state.prefs.quranPagesToday} من $wirdTarget".arabicDigits(),
                            color = Pink,
                            fontFamily = Plex,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(c.line, Pink, Color(0xFF8B3BD6)))),
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("‹ رجوع", color = c.dim, fontFamily = Plex, fontSize = 11.sp, modifier = Modifier.clickable { onBack() })
                Spacer(Modifier.weight(1f))
                Mono(formatClock(elapsed), c.dim, 11)
            }
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Mono(formatClock(elapsed), c.text, 11)
                Spacer(Modifier.weight(1f))
                Mono(durationLabel(total), c.dim, 11)
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(c.line)) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(2.dp).background(Pink))
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        ) {
            if (chapter.bismillah) {
                item {
                    Text(
                        text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
                        fontFamily = Naskh,
                        fontSize = 21.sp,
                        color = c.dim,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                    )
                }
            }
            itemsIndexed(verses) { index, text ->
                val isCurrent = playingHere && index == current - 1
                if (isCurrent) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.card)
                            .border(1.5.dp, Pink, RoundedCornerShape(18.dp))
                            .padding(16.dp),
                    ) {
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(Pink))
                                Spacer(Modifier.width(6.dp))
                                Text("يُتلى الآن", color = Pink, fontSize = 11.sp)
                            }
                            Spacer(Modifier.height(8.dp))
                            AyahText(text, index + 1, true)
                        }
                    }
                } else {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable {
                        Playback.play(context, surah, index)
                    }) {
                        AyahText(text, index + 1, false)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .background(c.card)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(chapter.name, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Mono("آية $current من ${verses.size} · ${Playback.speed}x", c.dim, 10)
            }
            Spacer(Modifier.width(8.dp))
            RoundIconButton(
                if (state.prefs.isFavorite(surah)) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                size = 38.dp,
                tint = if (state.prefs.isFavorite(surah)) Pink else c.dim,
            ) { state.prefs.toggleFavorite(surah) }
            RoundIconButton(Icons.Rounded.MoreHoriz, size = 38.dp, tint = c.dim) { speedOpen = !speedOpen }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier.size(46.dp).clip(CircleShape).background(Pink).clickable {
                    if (playingHere) Playback.toggle() else Playback.play(context, surah, 0)
                },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (playingHere && Playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF08080A),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }

    if (speedOpen) {
        Dialog(onDismissRequest = { speedOpen = false }) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.card).padding(18.dp),
            ) {
                Text("سرعة التلاوة", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { s ->
                    Text(
                        text = "${s}x",
                        color = if (Playback.speed == s) Pink else c.text,
                        fontSize = 15.sp,
                        modifier = Modifier.fillMaxWidth().clickable {
                            Playback.updateSpeed(s); speedOpen = false
                        }.padding(vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AyahText(text: String, number: Int, highlight: Boolean) {
    val c = NabdTheme.colors
    val annotated = buildAnnotatedString {
        append(text)
        append(" ")
        withStyle(
            SpanStyle(color = if (highlight) Pink else c.dim, fontSize = 13.sp, fontFamily = com.qafost.nabd.ui.Mono),
        ) { append("﴿$number﴾") }
    }
    Text(
        text = annotated,
        fontFamily = Naskh,
        fontSize = 23.sp,
        lineHeight = 46.sp,
        color = c.text,
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth(),
    )
}
