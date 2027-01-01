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

/** يرسم البناء الحقيقي: الرئيسية بالشريط الزجاجي، وحالتها وقت الأذان. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h600dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShortShotTest {

    private val day = PrayerDay(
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

    private fun shot(activity: ComponentActivity, name: String, state: AppState) {
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = false) {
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
        view.draw(Canvas(bmp))
        File("/tmp/$name.png").outputStream().use {
            Bitmap.createScaledBitmap(bmp, w / 3 * 2, h / 3 * 2, true).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun shots() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = AppState(activity)
        state.prefs.themeMode = "light"
        state.prefs.alarmSetupSeen = true
        // إقامة ٢٠ دقيقة عشان الحالة تشوف «الإقامة بعد …» زي التصميم
        state.prefs.iqama = "fajr:offset,20;dhuhr:offset,20;asr:offset,20;maghrib:offset,20;isha:offset,20"
        state.prayer = day
        com.qafost.nabd.notify.AdhanService.active = null
        com.qafost.nabd.screens.clockOverride = null
        shot(activity, "nabd-home-short", state)
        com.qafost.nabd.screens.clockOverride = { 5 * 3600 + 11 * 60 + 40 }
        com.qafost.nabd.notify.AdhanService.active = "fajr"
        shot(activity, "nabd-home-short-adhan", state)
        com.qafost.nabd.notify.AdhanService.active = null
        com.qafost.nabd.screens.clockOverride = null
    }
}
