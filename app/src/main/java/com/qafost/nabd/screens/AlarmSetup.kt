package com.qafost.nabd.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.notify.PrayerAlarms
import com.qafost.nabd.ui.AccentButton
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.Plex
import com.qafost.nabd.ui.Rule
import com.qafost.nabd.ui.Tok
import kotlinx.coroutines.delay

/**
 * «أذان في الميعاد بالظبط» — شاشة واحدة بتشرح السبب وبتفتح الإذنين اللي أندرويد محتاجهم:
 * منبهات دقيقة (SCHEDULE_EXACT_ALARM) واستثناء من توفير البطارية. من غيرهم النظام بيأخّر
 * التنبيه ٥–١٠ دقايق أو بيمنعه خالص على شاومي وأوبو وفيفو.
 */
@Composable
fun AlarmSetupScreen(onClose: () -> Unit) {
    val t = Tok
    val context = LocalContext.current
    var exact by remember { mutableStateOf(PrayerAlarms.exactAllowed(context)) }
    var battery by remember { mutableStateOf(PrayerAlarms.batteryAllowed(context)) }

    // الحالة بتتحدّث لما يرجع من إعدادات النظام
    LaunchedEffect(Unit) {
        while (true) {
            delay(700)
            exact = PrayerAlarms.exactAllowed(context)
            battery = PrayerAlarms.batteryAllowed(context)
        }
    }

    Column(Modifier.fillMaxSize().background(t.bg).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(28.dp))
        Text("أذان في الميعاد بالظبط", color = t.fg, fontFamily = Kufi, fontSize = 28.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            "أندرويد بيأخّر تنبيهات التطبيقات ٥–١٠ دقايق، وأحيانًا بيمنعها خالص، لو مش مسموح للتطبيق " +
                "إنه يضبط منبهات دقيقة أو لو توفير البطارية شغال. الحساب عندنا سليم — الإذنين دول بس " +
                "اللي بيخلّوا الأذان يجي في وقته.",
            color = t.dim, fontFamily = Plex, fontSize = 13.sp, lineHeight = 21.sp,
        )
        Spacer(Modifier.height(20.dp))
        Rule()
        Spacer(Modifier.height(4.dp))

        PermissionRow(
            title = "منبهات دقيقة",
            note = if (exact) "مسموح — الأذان بيضبط على الدقيقة" else "مش مسموح — النظام بيأخّر التنبيه",
            ok = exact,
            action = "اسمح",
            onAction = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                .setData(Uri.parse("package:${context.packageName}")),
                        )
                    }
                }
            },
        )
        Rule()
        Spacer(Modifier.height(4.dp))
        PermissionRow(
            title = "استثناء من توفير البطارية",
            note = if (battery) "مستثنى — التطبيق مش بيتقفل في الخلفية" else "مش مستثنى — الأذان ممكن يتوقف والتطبيق مقفول",
            ok = battery,
            action = "اسمح",
            onAction = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                            .setData(Uri.parse("package:${context.packageName}")),
                    )
                }
            },
        )
        Rule()
        Spacer(Modifier.height(18.dp))
        Text(
            "لو الاتنين مسموحين، الأذان هييجي في ميعاده بالثانية حتى لو التطبيق مقفول أو الموبايل نايم.",
            color = t.dim2, fontFamily = Plex, fontSize = 12.sp, lineHeight = 19.sp,
        )
        Spacer(Modifier.weight(1f))
        AccentButton("تمام", Modifier.fillMaxWidth(), onClick = onClose)
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun PermissionRow(
    title: String,
    note: String,
    ok: Boolean,
    action: String,
    onAction: () -> Unit,
) {
    val t = Tok
    Row(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).clip(RoundedCornerShape(11.dp))
                .background(if (ok) t.accent else t.warn.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (ok) "✓" else "!",
                color = if (ok) t.onAccent else t.warn,
                fontFamily = Plex, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = t.fg, fontFamily = Plex, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            Text(note, color = t.dim2, fontFamily = Plex, fontSize = 12.sp, lineHeight = 18.sp)
        }
        if (!ok) {
            Spacer(Modifier.size(10.dp))
            Box(
                Modifier.clip(RoundedCornerShape(50)).border(1.dp, t.accent, RoundedCornerShape(50))
                    .clickable { onAction() }.padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(action, color = t.accent, fontFamily = Plex, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
