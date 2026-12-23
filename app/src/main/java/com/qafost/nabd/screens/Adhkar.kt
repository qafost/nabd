package com.qafost.nabd.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurCircular
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.AppState
import com.qafost.nabd.data.todayStamp
import com.qafost.nabd.ui.Divider
import com.qafost.nabd.ui.Mono
import com.qafost.nabd.ui.NabdCard
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.PillTab
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.RoundIconButton
import com.qafost.nabd.ui.TopBar

private fun buzz(context: Context, enabled: Boolean) {
    if (!enabled) return
    val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        v.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        @Suppress("DEPRECATION") v.vibrate(18)
    }
}

@Composable
fun Ring(
    fraction: Float,
    size: androidx.compose.ui.unit.Dp,
    stroke: androidx.compose.ui.unit.Dp = 10.dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val c = NabdTheme.colors
    Box(Modifier.size(size).clip(CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val inset = w / 2
            drawArc(
                color = c.line,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - w, this.size.height - w),
                style = Stroke(width = w, cap = StrokeCap.Round),
            )
            drawArc(
                color = Pink,
                startAngle = -90f,
                sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - w, this.size.height - w),
                style = Stroke(width = w, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

@Composable
fun AdhkarScreen(state: AppState, onOpenTasbih: () -> Unit, onBack: (() -> Unit)? = null) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    val items = state.adhkar
    var evening by remember { mutableStateOf(false) }
    var index by remember { mutableIntStateOf(0) }
    val day = todayStamp()
    val period = if (evening) "evening" else "morning"
    var counts by remember(evening) {
        val saved = state.prefs.adhkarCounts(day, period)
        mutableStateOf(IntArray(items.size) { saved.getOrElse(it) { 0 } })
    }

    val item = items[index.coerceIn(0, items.lastIndex)]
    val done = counts.getOrElse(index) { 0 }
    val fraction = if (item.repeat > 0) done.toFloat() / item.repeat else 0f

    fun bump() {
        if (done < item.repeat) {
            counts = counts.copyOf().also { it[index] = done + 1 }
            state.prefs.saveAdhkarCounts(day, period, counts)
            buzz(context, state.prefs.vibration)
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = "الأذكار",
            actions = {
                RoundIconButton(Icons.Rounded.BlurCircular, size = 38.dp, tint = c.dim) { onOpenTasbih() }
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Mono("%02d / %02d".format(index + 1, items.size), c.dim, 11)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillTab("الصباح", !evening) { evening = false }
                PillTab("المساء", evening) { evening = true }
            }
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(c.line)) {
                Box(Modifier.fillMaxWidth((index + 1).toFloat() / items.size).height(2.dp).background(Pink))
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            NabdCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("×${item.repeat}", color = c.dim, fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        Mono("DHIKR %02d".format(index + 1), Pink, 10)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = item.text,
                        color = c.text,
                        fontSize = 19.sp,
                        lineHeight = 36.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(26.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Ring(fraction = fraction, size = 168.dp, onClick = { bump() }) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$done", color = c.text, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                        Mono("من ${item.repeat}", c.dim, 11)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "اضغط الدائرة للعدّ",
                color = c.dim,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "السابق",
                    color = c.dim,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { index = (index - 1 + items.size) % items.size },
                )
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    items.indices.take(7).forEach { i ->
                        Box(
                            Modifier.size(if (i == index) 6.dp else 4.dp).clip(CircleShape)
                                .background(if (i == index) Pink else c.line),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "التالي",
                    color = c.text,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { index = (index + 1) % items.size },
                )
            }
        }

        val next = items.getOrNull(index + 1)
        if (next != null) {
            Divider(Modifier.padding(horizontal = 20.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Mono("التالي · %02d".format(index + 2), c.dim, 10)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        next.text,
                        color = c.dim,
                        fontSize = 13.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Mono("${next.repeat}×", c.dim, 10)
            }
        }
    }
}

@Composable
fun TasbihScreen(state: AppState, onBack: () -> Unit) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    var count by remember { mutableIntStateOf(state.prefs.tasbihCount) }
    var target by remember { mutableIntStateOf(state.prefs.tasbihTarget) }

    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = "السبحة",
            onBack = onBack,
            actions = {
                RoundIconButton(Icons.Rounded.Refresh, size = 38.dp, tint = c.dim) {
                    count = 0
                    state.prefs.tasbihCount = 0
                }
            },
        )

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Ring(fraction = count.toFloat() / target, size = 280.dp, stroke = 12.dp, onClick = {
                count += 1
                state.prefs.tasbihCount = count
                state.prefs.tasbihToday = state.prefs.tasbihToday + 1
                buzz(context, state.prefs.vibration)
                if (count >= target) {
                    BlobState.celebrate = true
                    state.prefs.tasbihTotal = state.prefs.tasbihTotal + target
                }
            }) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$count", color = c.text, fontSize = 64.sp, fontWeight = FontWeight.Bold)
                    Mono("من $target", c.dim, 12)
                }
            }

            Spacer(Modifier.height(34.dp))
            Text(
                "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                color = c.text,
                fontSize = 24.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(26.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(1000, 100, 33).forEach { t ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .border(1.dp, if (t == target) Pink else c.line, RoundedCornerShape(50))
                            .clickable {
                                target = t
                                state.prefs.tasbihTarget = t
                            }
                            .padding(horizontal = 22.dp, vertical = 10.dp),
                    ) {
                        Text("$t", color = if (t == target) Pink else c.dim, fontSize = 13.sp)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .height(56.dp)
                .clip(RoundedCornerShape(50))
                .background(Pink)
                .clickable {
                    state.prefs.tasbihTotal = state.prefs.tasbihTotal + count
                    count = 0
                    state.prefs.tasbihCount = 0
                },
            contentAlignment = Alignment.Center,
        ) {
            Text("أكمل", color = Color(0xFF08080A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}
