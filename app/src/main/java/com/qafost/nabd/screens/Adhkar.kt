package com.qafost.nabd.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.qafost.nabd.ui.Plex
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.Naskh
import com.qafost.nabd.ui.Tok
import com.qafost.nabd.ui.AccentButton
import com.qafost.nabd.ui.GhostButton
import com.qafost.nabd.ui.Rule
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
    val t = Tok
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

    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize().background(t.bg), contentAlignment = Alignment.Center) {
            Text("مفيش أذكار محمّلة", color = t.dim, fontFamily = Plex, fontSize = 14.sp)
        }
        return
    }

    val item = items[index.coerceIn(0, items.lastIndex)]
    val done = counts.getOrElse(index) { 0 }

    fun bump() {
        if (done < item.repeat) {
            counts = counts.copyOf().also { it[index] = done + 1 }
            state.prefs.saveAdhkarCounts(day, period, counts)
            buzz(context, state.prefs.vibration)
        }
    }

    Column(Modifier.fillMaxSize().background(t.bg).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("الأذكار", color = t.dim, fontFamily = Plex, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Text("حصن المسلم", color = t.dim2, fontFamily = Plex, fontSize = 11.sp)
        }

        Spacer(Modifier.height(18.dp))
        Text(
            if (evening) "أذكار المساء" else "أذكار الصباح",
            color = t.fg, fontFamily = Kufi, fontSize = 25.sp, lineHeight = 32.sp,
        )
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("الذكر ${index + 1} من ${items.size}".arabicDigits(), color = t.dim, fontFamily = Plex, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text(
                "الصباح",
                color = if (!evening) t.accent else t.dim2,
                fontFamily = Plex, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable { evening = false; index = 0 },
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "المساء",
                color = if (evening) t.accent else t.dim2,
                fontFamily = Plex, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable { evening = true; index = 0 },
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(
                    item.text,
                    color = t.fg, fontFamily = Naskh, fontSize = 20.sp, lineHeight = 42.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                Text("رواه مسلم", color = t.dim2, fontFamily = Plex, fontSize = 10.sp)
            }
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).border(2.dp, t.soft, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text("$done".arabicDigits(), color = t.accent, fontFamily = Kufi, fontSize = 19.sp) }
            Spacer(Modifier.width(10.dp))
            Text("من ${item.repeat}".arabicDigits(), color = t.dim, fontFamily = Plex, fontSize = 11.sp)
        }

        AccentButton("سبّحت", Modifier.fillMaxWidth(), height = 58.dp, onClick = { bump() })
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("السابق", Modifier.weight(1f), height = 48.dp) {
                index = (index - 1 + items.size) % items.size
            }
            GhostButton("التالي", Modifier.weight(1f), height = 48.dp) {
                index = (index + 1) % items.size
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
fun TasbihScreen(state: AppState, onBack: () -> Unit) {
    val t = Tok
    val context = LocalContext.current
    var count by remember { mutableIntStateOf(state.prefs.tasbihCount) }
    var target by remember { mutableIntStateOf(state.prefs.tasbihTarget) }

    Column(Modifier.fillMaxSize().background(t.bg).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("التسبيح", color = t.dim, fontFamily = Plex, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Text("اليوم ${state.prefs.tasbihToday}".arabicDigits(), color = t.dim2, fontFamily = Plex, fontSize = 11.sp)
        }

        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("سُبْحَانَ الله", color = t.fg2, fontFamily = Kufi, fontSize = 19.sp)
            Text(
                "$count".arabicDigits(),
                color = t.accent, fontFamily = Kufi, fontSize = 120.sp, lineHeight = 126.sp,
            )
            Text("مرة في الجلسة دي", color = t.dim, fontFamily = Plex, fontSize = 11.sp)
        }

        Rule()
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(33, 100, 1000).forEach { tg ->
                val on = tg == target
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {
                        target = tg
                        state.prefs.tasbihTarget = tg
                    },
                ) {
                    Text("$tg".arabicDigits(), color = if (on) t.accent else t.dim, fontFamily = Kufi, fontSize = 18.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        when (tg) { 33 -> "تسبيح"; 100 -> "الهدف"; else -> "ختام" },
                        color = if (on) t.accent else t.dim2, fontFamily = Plex, fontSize = 9.sp,
                    )
                }
            }
        }

        AccentButton("سبّح", Modifier.fillMaxWidth(), height = 60.dp) {
            count += 1
            state.prefs.tasbihCount = count
            state.prefs.tasbihToday = state.prefs.tasbihToday + 1
            buzz(context, state.prefs.vibration)
            if (count >= target) {
                BlobState.celebrate = true
                state.prefs.tasbihTotal = state.prefs.tasbihTotal + target
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("تصفير", Modifier.weight(1f), height = 48.dp) {
                count = 0
                state.prefs.tasbihCount = 0
            }
            GhostButton("حفظ", Modifier.weight(1f), height = 48.dp) {
                state.prefs.tasbihTotal = state.prefs.tasbihTotal + count
                count = 0
                state.prefs.tasbihCount = 0
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}
