package com.qafost.nabd.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.Plex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.qafost.nabd.AppState
import com.qafost.nabd.data.Qibla
import com.qafost.nabd.data.todayStamp
import com.qafost.nabd.notify.PrayerAlarms
import com.qafost.nabd.ui.Divider
import com.qafost.nabd.ui.Mono
import com.qafost.nabd.ui.NabdCard
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.RoundIconButton
import com.qafost.nabd.ui.TopBar
import kotlinx.coroutines.delay
import java.util.Calendar

private fun nowSeconds(): Int {
    val c = Calendar.getInstance()
    return c.get(Calendar.HOUR_OF_DAY) * 3600 + c.get(Calendar.MINUTE) * 60 + c.get(Calendar.SECOND)
}

private fun toSeconds(time: String): Int {
    val p = time.split(":")
    return p[0].toInt() * 3600 + p[1].toInt() * 60
}

private fun countdown(target: String): Int {
    var diff = toSeconds(target) - nowSeconds()
    if (diff < 0) diff += 24 * 3600
    return diff
}

private fun clock(seconds: Int): String = "%02d:%02d".format(seconds / 3600, (seconds % 3600) / 60)

@Composable
fun PrayerScreen(state: AppState, onOpenQibla: () -> Unit) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    val day = state.prayer
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }

    LaunchedEffect(todayStamp()) {
        state.prayer = com.qafost.nabd.data.PrayerApi.load(
            context,
            com.qafost.nabd.data.Places.saved(context),
            force = true,
            method = state.prefs.calcMethod,
            school = state.prefs.asrSchool,
            tune = state.prefs.tuneParam(),
        )
    }

    LaunchedEffect(day) {
        if (day != null) {
            val enabled = day.times.filter { state.prefs.adhanOn(it.key) }.map { it.key }.toSet()
            if (state.prefs.adhanEnabled) PrayerAlarms.schedule(context, day, enabled, state.prefs.adhanPre)
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = "المواقيت",
            subtitle = day?.hijri ?: "—",
            actions = {
                RoundIconButton(Icons.Rounded.LocationOn, size = 38.dp, tint = c.dim) {}
            },
        )

        if (day == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Mono("جارٍ تحميل المواقيت من aladhan…", c.dim, 11)
            }
            return@Column
        }

        val next = day.next()
        val left = countdown(next.prayer.time)
        tick.let { }

        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp)) {
            NabdCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Mono("CAIRO", c.dim, 10)
                        Spacer(Modifier.weight(1f))
                        Mono("NEXT", Pink, 10)
                        Spacer(Modifier.width(6.dp))
                        Mono("· ${next.prayer.name}", c.dim, 10)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(clock(left), color = c.text, fontSize = 46.sp, fontFamily = Mono, fontWeight = FontWeight.Bold)
                            Text("متبقي على الأذان", color = c.dim, fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(next.prayer.name, color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            Mono(next.prayer.time, Pink, 13)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    val fajr = day.times.first { it.key == "fajr" }
                    val isha = day.times.first { it.key == "isha" }
                    val span = (toSeconds(isha.time) - toSeconds(fajr.time)).coerceAtLeast(1)
                    val passed = ((nowSeconds() - toSeconds(fajr.time)).toFloat() / span).coerceIn(0f, 1f)
                    Box(Modifier.fillMaxWidth().height(2.dp).background(c.line)) {
                        Box(Modifier.fillMaxWidth(passed).height(2.dp).background(Pink))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Mono(fajr.time, c.dim, 10)
                        Spacer(Modifier.weight(1f))
                        Mono(isha.time, c.dim, 10)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            day.times.forEach { prayer ->
                val isNext = prayer.key == next.prayer.key
                val on = state.prefs.adhanOn(prayer.key) && prayer.key != "sunrise"
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        if (prayer.key != "sunrise") {
                            state.prefs.setAdhan(prayer.key, !on)
                            val enabled = day.times.filter { state.prefs.adhanOn(it.key) }.map { it.key }.toSet()
                            if (state.prefs.adhanEnabled) PrayerAlarms.schedule(context, day, enabled, state.prefs.adhanPre)
                        }
                    }.padding(vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (on) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                        contentDescription = null,
                        tint = if (on) Pink else c.dim,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(16.dp))
                    Mono(prayer.time, c.text, 14)
                    Spacer(Modifier.weight(1f))
                    Text(
                        prayer.name,
                        color = if (isNext) Pink else c.text,
                        fontSize = 17.sp,
                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                    )
                }
                Divider()
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.card)
                    .border(1.dp, c.line, RoundedCornerShape(18.dp))
                    .clickable { onOpenQibla() }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Explore, contentDescription = null, tint = Pink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("القبلة", color = c.text, fontSize = 15.sp)
                Spacer(Modifier.weight(1f))
                val bearing = Qibla.bearing(day.lat, day.lon).toInt()
                Mono("$bearing°", c.dim, 11)
                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = c.dim, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun hasLocation(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

@android.annotation.SuppressLint("MissingPermission")
private fun lastLocation(context: Context): Pair<Double, Double>? {
    if (!hasLocation(context)) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    for (p in providers) {
        val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
        if (loc != null) return loc.latitude to loc.longitude
    }
    return null
}

@Composable
private fun rememberAzimuth(): Float {
    val context = LocalContext.current
    var azimuth by remember { mutableFloatStateOf(0f) }
    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return
                val rotation = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(rotation, event.values)
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotation, orientation)
                azimuth = (((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0)).toFloat()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sm != null && sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm?.unregisterListener(listener) }
    }
    return azimuth
}

@Composable
fun QiblaScreen(state: AppState, onBack: () -> Unit) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    val day = state.prayer
    var here by remember { mutableStateOf(lastLocation(context)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        here = lastLocation(context)
    }
    LaunchedEffect(Unit) {
        if (!hasLocation(context)) {
            permission.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
    }
    val lat = here?.first ?: day?.lat ?: 30.0444
    val lon = here?.second ?: day?.lon ?: 31.2357
    val bearing = Qibla.bearing(lat, lon)
    val distance = Qibla.distanceKm(lat, lon)
    val azimuth = rememberAzimuth()
    val needle = bearing - azimuth

    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = "القبلة",
            subtitle = day?.city ?: "القاهرة",
            onBack = onBack,
        )

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
            ) {
            Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    drawCircle(color = c.line, radius = radius, style = Stroke(width = 2f))
                    for (i in 0 until 72) {
                        val angle = Math.toRadians(i * 5.0 - 90.0)
                        val long = i % 6 == 0
                        val inner = radius - (if (long) 18f else 10f)
                        val start = Offset(
                            (center.x + inner * Math.cos(angle)).toFloat(),
                            (center.y + inner * Math.sin(angle)).toFloat(),
                        )
                        val end = Offset(
                            (center.x + radius * Math.cos(angle)).toFloat(),
                            (center.y + radius * Math.sin(angle)).toFloat(),
                        )
                        drawLine(color = c.line, start = start, end = end, strokeWidth = if (long) 2.5f else 1.5f, cap = StrokeCap.Round)
                    }
                }
                Box(Modifier.fillMaxSize().rotate(needle.toFloat())) {
                    Canvas(Modifier.fillMaxSize()) {
                        val radius = size.minDimension / 2f
                        drawLine(
                            color = c.dim,
                            start = center,
                            end = Offset(center.x, center.y - radius * 0.72f),
                            strokeWidth = 4f,
                            cap = StrokeCap.Round,
                        )
                        val path = Path().apply {
                            moveTo(center.x, center.y - radius * 0.62f)
                            lineTo(center.x + radius * 0.16f, center.y - radius * 0.18f)
                            lineTo(center.x - radius * 0.16f, center.y - radius * 0.18f)
                            close()
                        }
                        drawPath(path, Pink)
                        drawCircle(color = Pink, radius = 9f, center = center)
                    }
                }
                Text("شمال", color = c.dim, fontSize = 11.sp, fontFamily = Kufi, modifier = Modifier.align(Alignment.TopCenter).padding(top = 26.dp))
                Text("جنوب", color = c.dim, fontSize = 11.sp, fontFamily = Kufi, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp))
                Text("شرق", color = c.dim, fontSize = 11.sp, fontFamily = Kufi, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 26.dp))
                Text("غرب", color = c.dim, fontSize = 11.sp, fontFamily = Kufi, modifier = Modifier.align(Alignment.CenterStart).padding(start = 26.dp))
            }
            }

            Spacer(Modifier.height(30.dp))
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
            ) {
            Text(
                buildAnnotatedString {
                    withStyle(
                        androidx.compose.ui.text.SpanStyle(
                            color = c.text, fontSize = 48.sp, fontFamily = Kufi, fontWeight = FontWeight.Bold,
                        ),
                    ) { append("${bearing.toInt()}") }
                    withStyle(
                        androidx.compose.ui.text.SpanStyle(
                            color = c.dim, fontSize = 20.sp, fontFamily = Plex,
                        ),
                    ) { append("°") }
                },
            )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "الكعبة · ${"%,d".format(distance.toInt())} كم",
                color = c.dim,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
        }

        NabdCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Pink))
                Spacer(Modifier.width(10.dp))
                Text(
                    "وجّه أعلى الشاشة ناحية الشمال، ثم لف الجهاز حتى تصطف النقطة الخضراء.",
                    color = c.dim,
                    fontSize = 13.sp,
                    lineHeight = 22.sp,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
