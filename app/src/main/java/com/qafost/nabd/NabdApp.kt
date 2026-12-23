package com.qafost.nabd

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.data.Adhkar
import com.qafost.nabd.data.Dhikr
import com.qafost.nabd.data.PrayerApi
import com.qafost.nabd.data.PrayerDay
import com.qafost.nabd.data.Prefs
import com.qafost.nabd.data.QuranData
import com.qafost.nabd.data.Reciters
import com.qafost.nabd.player.Playback
import com.qafost.nabd.screens.AdhkarScreen
import com.qafost.nabd.screens.DuaScreen
import com.qafost.nabd.screens.HomeScreen
import com.qafost.nabd.screens.LibraryScreen
import com.qafost.nabd.screens.PrayerScreen
import com.qafost.nabd.screens.QiblaScreen
import com.qafost.nabd.screens.ReaderScreen
import com.qafost.nabd.screens.SettingsScreen
import com.qafost.nabd.screens.TourOverlay
import com.qafost.nabd.screens.VoiceAskScreen
import com.qafost.nabd.screens.TasbihScreen
import com.qafost.nabd.ui.BottomBar
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.accentById
import com.qafost.nabd.ui.setAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

sealed class Route {
    data object Tabs : Route()
    data class Reader(val surah: Int) : Route()
    data object Qibla : Route()
    data object Tasbih : Route()
    data object Dua : Route()
    data object Settings : Route()
}

class AppState(context: Context) {
    val prefs = Prefs(context)
    val quran = QuranData(context)
    val adhkar: List<Dhikr> = Adhkar.load(context)
    var prayer by mutableStateOf<PrayerDay?>(null)
    var themeMode by mutableStateOf(prefs.themeMode)

    init {
        Playback.quran = quran
        Playback.setReciter(context, Reciters.byId(prefs.reciterId))
    }
}

@Composable
fun NabdRoot(context: Context) {
    val prefs = remember { Prefs(context) }
    val systemDark = isSystemInDarkTheme()
    var themeMode by remember { mutableStateOf(prefs.themeMode) }
    val dark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    val accent = accentById(prefs.accent)
    SideEffect { setAccent(accent, dark) }

    var state by remember { mutableStateOf<AppState?>(null) }
    var splashDone by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        Startup.mark("splash first frame")
        val built = withContext(Dispatchers.Default) { AppState(context) }
        state = built
        Startup.mark("state ready (quran index + adhkar)")
        built.prayer = PrayerApi.load(context)
        Startup.mark("prayer times loaded")
    }

    NabdTheme(dark = dark) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Crossfade(targetState = state != null && splashDone, label = "root") { ready ->
                val s = state
                if (ready && s != null) {
                    var voiceAsked by remember { mutableStateOf(s.prefs.voiceAsked) }
                    var tourDone by remember { mutableStateOf(s.prefs.tourDone) }
                    Box(Modifier.fillMaxSize()) {
                        AppContent(s, onThemeMode = { themeMode = it })
                        if (!voiceAsked) {
                            VoiceAskScreen(s.prefs) { voiceAsked = true }
                        } else if (!tourDone) {
                            TourOverlay(s.prefs) { tourDone = true }
                        }
                    }
                } else {
                    SplashView(dark, if (dark) accent.dark else accent.light) {
                        splashDone = true
                        Startup.mark("splash done")
                    }
                }
            }
        }
    }
}

@Composable
private fun SplashView(dark: Boolean, accent: Color, onDone: () -> Unit) {
    val background = if (dark) Color(0xFF08080A) else Color(0xFFFFFFFF)
    val text = if (dark) Color(0xFFF3F3F6) else Color(0xFF14141A)
    val dim = if (dark) Color(0xFF8A8A93) else Color(0xFF5F5F6B)
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 700, easing = LinearOutSlowInEasing))
        delay(320)
        onDone()
    }

    Box(Modifier.fillMaxSize().background(background), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.height(84.dp).fillMaxWidth(0.42f)) {
                val dotColor = if (dark) Color(0xFFF3F3F6) else Color(0xFF14141A)
                val fracs = listOf(0.42f, 0.62f, 0.30f, 0.52f)
                val bw = size.width * 0.15f
                val gap = (size.width - bw * 4) / 3f
                val base = size.height * 0.9f
                fracs.forEachIndexed { i, f ->
                    val phase = ((progress.value - i * 0.13f) / 0.5f).coerceIn(0f, 1f)
                    if (phase > 0f) {
                        val h = base * (f / 0.62f) * phase
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(i * (bw + gap), size.height - h),
                            size = Size(bw, h),
                            cornerRadius = CornerRadius(bw / 2f, bw / 2f),
                        )
                    }
                }
                val dotPhase = ((progress.value - 0.55f) / 0.35f).coerceIn(0f, 1f)
                if (dotPhase > 0f) {
                    val dot = bw * 0.85f * dotPhase
                    drawRoundRect(
                        color = dotColor,
                        topLeft = Offset(bw + gap + (bw - dot) / 2f, 0f),
                        size = Size(dot, dot),
                        cornerRadius = CornerRadius(dot * 0.25f, dot * 0.25f),
                    )
                }
            }
            Spacer(Modifier.height(26.dp))
            Text("نبض", color = text, fontFamily = Kufi, fontSize = 38.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text("قرآنك في يومك", color = dim, fontFamily = Kufi, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun AppContent(state: AppState, onThemeMode: (String) -> Unit) {
    var tab by remember { mutableStateOf(0) }
    var route by remember { mutableStateOf<Route>(Route.Tabs) }
    val activity = LocalContext.current as? android.app.Activity

    LaunchedEffect(Unit) {
        Startup.mark("home composed")
        runCatching { activity?.reportFullyDrawn() }
    }

    Box(Modifier.fillMaxSize().background(NabdTheme.colors.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (val r = route) {
                    is Route.Tabs -> when (tab) {
                        0 -> HomeScreen(state, onOpenReader = { route = Route.Reader(it) }, onNavigate = { route = it })
                        1 -> AdhkarScreen(state, onOpenTasbih = { route = Route.Tasbih })
                        2 -> PrayerScreen(state, onOpenQibla = { route = Route.Qibla })
                        else -> LibraryScreen(
                            state,
                            onOpenReader = { route = Route.Reader(it) },
                            onOpenSettings = { route = Route.Settings },
                        )
                    }
                    is Route.Reader -> ReaderScreen(state, r.surah, onBack = { route = Route.Tabs })
                    is Route.Qibla -> QiblaScreen(state, onBack = { route = Route.Tabs })
                    is Route.Tasbih -> TasbihScreen(state, onBack = { route = Route.Tabs })
                    is Route.Dua -> DuaScreen(state, onBack = { route = Route.Tabs })
                    is Route.Settings -> SettingsScreen(state, onBack = { route = Route.Tabs }, onThemeMode = onThemeMode)
                }
            }
            if (route is Route.Tabs) {
                BottomBar(selected = tab, onSelect = { tab = it })
            } else {
                Box(Modifier.navigationBarsPadding())
            }
        }
    }
    BackHandler(enabled = route !is Route.Tabs) { route = Route.Tabs }
}
