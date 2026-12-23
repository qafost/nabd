package com.qafost.nabd

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import com.qafost.nabd.data.Adhkar
import com.qafost.nabd.data.Dhikr
import com.qafost.nabd.data.PrayerApi
import com.qafost.nabd.data.PrayerDay
import com.qafost.nabd.data.Prefs
import com.qafost.nabd.data.QuranData
import com.qafost.nabd.player.Playback
import com.qafost.nabd.screens.AdhkarScreen
import com.qafost.nabd.screens.DuaScreen
import com.qafost.nabd.screens.HomeScreen
import com.qafost.nabd.screens.LibraryScreen
import com.qafost.nabd.screens.PrayerScreen
import com.qafost.nabd.screens.QiblaScreen
import com.qafost.nabd.screens.ReaderScreen
import com.qafost.nabd.screens.SettingsScreen
import com.qafost.nabd.screens.TasbihScreen
import com.qafost.nabd.ui.BottomBar
import com.qafost.nabd.ui.Accents
import com.qafost.nabd.ui.accentById
import com.qafost.nabd.ui.setAccent
import com.qafost.nabd.ui.NabdTheme
import kotlinx.coroutines.launch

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
        setAccent(accentById(prefs.accent), prefs.themeMode != "light")
        Playback.quran = quran
        Playback.setReciter(context, com.qafost.nabd.data.Reciters.byId(prefs.reciterId))
    }
}

@Composable
fun NabdRoot(context: Context) {
    val state = remember { AppState(context) }
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var route by remember { mutableStateOf<Route>(Route.Tabs) }

    LaunchedEffect(Unit) {
        state.prayer = PrayerApi.load(context)
        state.prayer = state.prayer ?: PrayerApi.load(context, force = true)
    }

    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = when (state.themeMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    androidx.compose.runtime.LaunchedEffect(state.themeMode, state.prefs.accent) {
        setAccent(accentById(state.prefs.accent), dark)
    }
    NabdTheme(dark = dark) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(com.qafost.nabd.ui.NabdTheme.colors.bg),
            ) {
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
                            is Route.Settings -> SettingsScreen(state, onBack = { route = Route.Tabs })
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
    }
}
