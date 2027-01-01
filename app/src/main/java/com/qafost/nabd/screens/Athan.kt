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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.AppState
import com.qafost.nabd.data.Iqama
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Plex
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.SpiritBackground
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * The athan screen, whole: the logo, the prayer that just came, the iqama countdown in the app's
 * pink, and the two things a person wants at that moment — stop the adhan, or open the adhkar.
 */
@Composable
fun AthanScreen(
    state: AppState,
    prayerKey: String,
    onStopAdhan: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onClose: () -> Unit,
) {
    val c = NabdTheme.colors
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    tick.let { }

    val prayer = state.prayer?.times?.firstOrNull { it.key == prayerKey }
        ?: state.prayer?.times?.firstOrNull { it.key != "sunrise" }
    val rule = remember(state.prefs.revision) { Iqama.read(state.prefs)[prayerKey] ?: Iqama.Rule() }
    val iqama = prayer?.let { Iqama.at(it.time, rule) }
    val now = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
    val left = iqama?.let { minutesOf(it) - now }?.coerceAtLeast(0) ?: 0

    // خلفية الشاشة تدرّج من لون التطبيق الحالي (فاتح فوق → غامق تحت)
    val accent = Pink
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        androidx.compose.ui.graphics.lerp(accent, Color.White, 0.22f),
                        accent,
                        androidx.compose.ui.graphics.lerp(accent, Color.Black, 0.38f),
                    ),
                ),
            ),
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(56.dp))
            com.qafost.nabd.ui.PulseMark(Modifier.size(96.dp), tint = Color.White, strokeScale = 1.1f)
            Spacer(Modifier.height(40.dp))
            Text("حان وقت", color = Color.White.copy(alpha = 0.72f), fontFamily = Plex, fontSize = 15.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                prayer?.name ?: "",
                color = Color.White,
                fontFamily = Plex,
                fontSize = 76.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                prayer?.let { formatClock(it.time) } ?: "",
                color = Color.White.copy(alpha = 0.72f),
                fontFamily = Plex,
                fontSize = 16.sp,
            )

            Spacer(Modifier.height(44.dp))
            Text("الإقامة بعد", color = Color.White.copy(alpha = 0.72f), fontFamily = Plex, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                "${left / 60}:${"%02d".format(left % 60)}",
                color = Color.White,
                fontFamily = Plex,
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                buildString {
                    if (state.prefs.masjid.isNotBlank()) append(state.prefs.masjid).append(" · ")
                    append(
                        when (rule.mode) {
                            Iqama.OFFSET -> "إقامتك بعد الأذان بـ${rule.minutes} دقيقة"
                            Iqama.FIXED -> "إقامتك ${formatClock(rule.fixed)}"
                            else -> "لسه ما حددتش إقامة مسجدك"
                        },
                    )
                }.arabicDigits(),
                color = Color.White.copy(alpha = 0.72f),
                fontFamily = Plex,
                fontSize = 12.sp,
            )

            Spacer(Modifier.height(40.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.9f)))),
            )
            Spacer(Modifier.height(14.dp))
            Text("الأذان شغّال", color = Color.White.copy(alpha = 0.72f), fontFamily = Plex, fontSize = 12.sp)

            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(64.dp).clip(CircleShape).border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                            .clickable { onOpenAdhkar() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("أذكار الصلاة", color = Color.White.copy(alpha = 0.72f), fontFamily = Plex, fontSize = 12.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(64.dp).clip(CircleShape).background(Color.White).clickable { onStopAdhan() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = null, tint = Pink, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("إيقاف الأذان", color = Color.White.copy(alpha = 0.72f), fontFamily = Plex, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(36.dp))
        }
    }
}

private fun minutesOf(time: String): Int {
    val parts = time.split(":")
    return (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
}
