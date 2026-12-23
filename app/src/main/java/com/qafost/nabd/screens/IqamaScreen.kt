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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.AppState
import com.qafost.nabd.data.Iqama
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Plex
import com.qafost.nabd.ui.Pink

/**
 * «إقامة مسجدك»: the one setup the whole app hangs on. For each prayer the minutes between the
 * adhan and the iqama, or off. Saved immediately, so the day screen updates on the same tap.
 */
@Composable
fun IqamaScreen(state: AppState, onBack: () -> Unit) {
    val c = NabdTheme.colors
    var masjid by remember { mutableStateOf(state.prefs.masjid) }
    val rules = remember(state.prefs.revision) { Iqama.read(state.prefs) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "رجوع",
                color = c.dim,
                fontFamily = Plex,
                fontSize = 13.sp,
                modifier = Modifier.clickable { onBack() },
            )
            Spacer(Modifier.weight(1f))
            Text("إقامة مسجدك", color = c.text, fontFamily = Plex, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Text(
                "حدّد كام دقيقة بين الأذان والإقامة في مسجدك، والتطبيق يحسبلك وقت ما الصلاة تقوم.",
                color = c.dim,
                fontFamily = Plex,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = masjid,
                onValueChange = {
                    masjid = it
                    state.prefs.masjid = it
                },
                label = { Text("اسم المسجد (اختياري)", fontFamily = Plex, fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(18.dp))

            Iqama.prayers.forEach { key ->
                val rule = rules[key] ?: Iqama.Rule()
                val label = prayerName(key)
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = c.text, fontFamily = Plex, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    Text(
                        when (rule.mode) {
                            Iqama.OFFSET -> "${rule.minutes} دقيقة".arabicDigits()
                            Iqama.FIXED -> rule.fixed.arabicDigits()
                            else -> "مقفول".arabicDigits()
                        },
                        color = if (rule.on) Pink else c.dim,
                        fontFamily = Plex,
                        fontSize = 13.sp,
                    )
                }
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 10, 15, 20, 25, 30).forEach { minutes ->
                        val on = rule.mode == Iqama.OFFSET && rule.minutes == minutes
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (on) Pink.copy(alpha = 0.18f) else c.card)
                                .border(1.dp, if (on) Pink else c.line, RoundedCornerShape(50))
                                .clickable { Iqama.set(state.prefs, key, Iqama.Rule(Iqama.OFFSET, minutes)) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                "$minutes".arabicDigits(),
                                color = if (on) Pink else c.dim,
                                fontFamily = Plex,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(c.card)
                            .border(1.dp, if (!rule.on) Pink else c.line, RoundedCornerShape(50))
                            .clickable { Iqama.set(state.prefs, key, Iqama.Rule()) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("مقفول", color = if (!rule.on) Pink else c.dim, fontFamily = Plex, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

internal fun prayerName(key: String): String = when (key) {
    "fajr" -> "الفجر"
    "dhuhr" -> "الظهر"
    "asr" -> "العصر"
    "maghrib" -> "المغرب"
    "isha" -> "العشاء"
    else -> "الشروق"
}
