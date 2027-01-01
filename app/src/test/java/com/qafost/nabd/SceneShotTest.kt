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

/** تلات اتجاهات لخلفية الصلاة على البيلد الحقيقي. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SceneShotTest {

    private fun day(fajr: String = "05:12") = PrayerDay(
        times = listOf(
            PrayerTime("fajr", "الفجر", fajr, true),
            PrayerTime("sunrise", "الشروق", "06:31", false),
            PrayerTime("dhuhr", "الظهر", "11:58", true),
            PrayerTime("asr", "العصر", "15:21", true),
            PrayerTime("maghrib", "المغرب", "17:59", true),
            PrayerTime("isha", "العشاء", "19:14", true),
        ),
        hijri = com.qafost.nabd.data.PrayerCalc.hijri(java.util.Calendar.getInstance()),
        city = "القاهرة", lat = 30.0444, lon = 31.2357,
    )

    private fun shot(activity: ComponentActivity, name: String, state: AppState, dark: Boolean = false) {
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
        val w = 1080; val h = 2340
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(android.graphics.Color.WHITE)
        view.draw(Canvas(bmp))
        File("/tmp/$name.png").outputStream().use {
            Bitmap.createScaledBitmap(bmp, w / 3 * 2, h / 3 * 2, true).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun scenes() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = AppState(activity)
        state.prefs.themeMode = "light"
        state.prefs.alarmSetupSeen = true
        state.prefs.iqama = ""
        state.prayer = day()
        com.qafost.nabd.notify.AdhanService.active = null
        com.qafost.nabd.screens.clockOverride = { 4 * 3600 + 50 * 60 }
        com.qafost.nabd.screens.sceneStyleOverride = 1
        shot(activity, "nabd-fajr-a", state)
        com.qafost.nabd.screens.sceneStyleOverride = 2
        shot(activity, "nabd-fajr-b", state)
        // العشاء: ٦:٥٠ بالليل (قبل العشاء ٧:١٤) ودارك مود
        state.prefs.themeMode = "dark"
        com.qafost.nabd.screens.clockOverride = { 18 * 3600 + 50 * 60 }
        com.qafost.nabd.screens.sceneStyleOverride = 1
        shot(activity, "nabd-isha", state, dark = true)
        com.qafost.nabd.screens.sceneStyleOverride = 0
        com.qafost.nabd.screens.clockOverride = null
    }
}
