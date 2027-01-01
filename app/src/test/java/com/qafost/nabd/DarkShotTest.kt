package com.qafost.nabd

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.qafost.nabd.data.PrayerDay
import com.qafost.nabd.data.PrayerTime
import com.qafost.nabd.ui.NabdTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** الرئيسية بدون خلفية: دارك/فاتح، شاشة طويلة وقصيرة، وخط كبير. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DarkShotTest {

    private fun day() = PrayerDay(
        times = listOf(
            PrayerTime("fajr", "الفجر", "05:12", true),
            PrayerTime("sunrise", "الشروق", "06:31", false),
            PrayerTime("dhuhr", "الظهر", "11:58", true),
            PrayerTime("asr", "العصر", "15:21", true),
            PrayerTime("maghrib", "المغرب", "17:59", true),
            PrayerTime("isha", "العشاء", "19:14", true),
        ),
        hijri = com.qafost.nabd.data.PrayerCalc.hijri(java.util.Calendar.getInstance()),
        city = "القاهرة", lat = 30.0444, lon = 31.2357,
    )

    private fun shot(activity: ComponentActivity, name: String, dark: Boolean, state: AppState, h: Int = 2340) {
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = dark) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Box(Modifier.fillMaxSize()) { AppContent(state, onThemeMode = {}) }
                    }
                }
            }
        }
        activity.setContentView(view)
        val w = 1080
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(if (dark) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        view.draw(Canvas(bmp))
        File("/tmp/$name.png").outputStream().use {
            Bitmap.createScaledBitmap(bmp, w / 3 * 2, h / 3 * 2, true).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun prep(activity: ComponentActivity, dark: Boolean): AppState {
        val state = AppState(activity)
        state.prefs.themeMode = if (dark) "dark" else "light"
        state.prefs.alarmSetupSeen = true
        state.prefs.iqama = ""
        state.prayer = day()
        com.qafost.nabd.notify.AdhanService.active = null
        com.qafost.nabd.screens.clockOverride = { 17 * 3600 + 20 * 60 }
        com.qafost.nabd.screens.sceneStyleOverride = 0
        return state
    }

    @Test
    fun darkTall() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val st = prep(a, true); shot(a, "nabd-dark-home", true, st)
    }

    @Test
    @Config(qualifiers = "w360dp-h600dp-xxhdpi")
    fun darkShort() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val st = prep(a, true); shot(a, "nabd-dark-short", true, st, h = 1800)
    }

    @Test
    fun lightTall() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val st = prep(a, false); shot(a, "nabd-light-home", false, st)
    }

    @Test
    @Config(qualifiers = "w360dp-h600dp-xxhdpi")
    fun lightShort() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val st = prep(a, false); shot(a, "nabd-light-short", false, st, h = 1800)
    }

    @Test
    fun cardsLight() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val st = prep(a, false)
        com.qafost.nabd.screens.prayerCardsOverride = true
        shot(a, "nabd-cards-light", false, st)
        com.qafost.nabd.screens.prayerCardsOverride = false
    }

    @Test
    fun cardsDark() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val st = prep(a, true)
        com.qafost.nabd.screens.prayerCardsOverride = true
        shot(a, "nabd-cards-dark", true, st)
        com.qafost.nabd.screens.prayerCardsOverride = false
    }

    @Test
    fun cardsCompactLight() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val st = prep(a, false)
        com.qafost.nabd.screens.prayerCardsOverride = true
        com.qafost.nabd.screens.compactHeroOverride = true
        shot(a, "nabd-cards2-light", false, st)
        com.qafost.nabd.screens.prayerCardsOverride = false
        com.qafost.nabd.screens.compactHeroOverride = false
    }

    @Test
    fun cardsCompactDark() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val st = prep(a, true)
        com.qafost.nabd.screens.prayerCardsOverride = true
        com.qafost.nabd.screens.compactHeroOverride = true
        shot(a, "nabd-cards2-dark", true, st)
        com.qafost.nabd.screens.prayerCardsOverride = false
        com.qafost.nabd.screens.compactHeroOverride = false
    }

    @Test
    fun darkBigFont() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        a.resources.configuration.fontScale = 1.3f
        val st = prep(a, true); shot(a, "nabd-dark-bigfont", true, st)
    }
}
