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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.qafost.nabd.AppState
import com.qafost.nabd.player.Playback
import com.qafost.nabd.ui.Mono
import com.qafost.nabd.ui.NabdCard
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Naskh
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.RoundIconButton
import com.qafost.nabd.ui.TopBar

private val duaRefs = listOf(
    Triple(2, 201, "البقرة"),
    Triple(2, 286, "البقرة"),
    Triple(25, 74, "الفرقان"),
    Triple(3, 8, "آل عمران"),
)

@Composable
fun DuaScreen(state: AppState, onBack: () -> Unit) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    var page by remember { mutableIntStateOf(state.prefs.khatmaPage) }

    Column(Modifier.fillMaxSize()) {
        TopBar(title = "الأدعية", onBack = onBack)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
        ) {
            NabdCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("ختمتك", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Mono("$page / ٦٠٤".arabicDigits(), Pink, 11)
                    }
                    Spacer(Modifier.height(14.dp))
                    Box(Modifier.fillMaxWidth().height(4.dp).background(c.line)) {
                        Box(Modifier.fillMaxWidth((page.toFloat() / 604f).coerceIn(0f, 1f)).height(4.dp).background(Pink))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("صفحة $page من ٦٠٤".arabicDigits(), color = c.dim, fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Pink)
                                .clickable {
                                    page = (page + 1).coerceAtMost(604)
                                    state.prefs.khatmaPage = page
                                    state.prefs.quranPagesToday = state.prefs.quranPagesToday + 1
                                }
                                .padding(horizontal = 18.dp, vertical = 8.dp),
                        ) {
                            Text("متابعة الختمة", color = Color(0xFF08080A), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.card)
                    .border(1.dp, c.line, RoundedCornerShape(18.dp))
                    .clickable { Playback.play(context, 67, 0) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.bg), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = Pink, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("ورد اليوم", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Mono("الملك · ٣ من ١٠ آيات", c.dim, 10)
                }
                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = c.dim, modifier = Modifier.size(18.dp))
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.card)
                    .border(1.dp, if (state.prefs.duaToday) Pink else c.line, RoundedCornerShape(18.dp))
                    .clickable { state.prefs.duaToday = !state.prefs.duaToday }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (state.prefs.duaToday) "تم — دعوت اليوم" else "تم — دعوت النهاردة",
                    color = if (state.prefs.duaToday) Pink else c.text,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.weight(1f))
                Mono(if (state.prefs.duaToday) "✓" else "○", if (state.prefs.duaToday) Pink else c.dim, 12)
            }

            Spacer(Modifier.height(20.dp))
            Text("دعاء اليوم", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            DuaCard(state, 2, 201, "البقرة")

            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("أدعية من القرآن", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Mono("%02d".format(duaRefs.size - 1), c.dim, 10)
            }
            Spacer(Modifier.height(10.dp))
            duaRefs.drop(1).forEach { (surah, ayah, name) ->
                DuaCard(state, surah, ayah, name)
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun DuaCard(state: AppState, surah: Int, ayah: Int, name: String) {
    val c = NabdTheme.colors
    val text = state.quran.versesOf(surah).getOrNull(ayah - 1) ?: return
    NabdCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Text(
                text = text,
                color = c.text,
                fontFamily = Naskh,
                fontSize = 19.sp,
                lineHeight = 38.sp,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Mono("$name · $ayah", c.dim, 10)
                Spacer(Modifier.weight(1f))
                RoundIconButton(Icons.Rounded.BookmarkBorder, size = 30.dp, tint = c.dim) {}
                RoundIconButton(Icons.Rounded.Download, size = 30.dp, tint = c.dim) {}
            }
        }
    }
}
