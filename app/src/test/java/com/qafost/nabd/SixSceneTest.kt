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

/** الست صلوات بمنظرهم — دفعة واحدة. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SixSceneTest {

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

    private fun shot(activity: ComponentActivity, name: String, state: AppState, dark: Boolean) {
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
        Canvas(bmp).drawColor(if (dark) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        view.draw(Canvas(bmp))
        File("/tmp/$name.png").outputStream().use {
            Bitmap.createScaledBitmap(bmp, w / 3 * 2, h / 3 * 2, true).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun six() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = AppState(a)
        state.prefs.alarmSetupSeen = true
        state.prefs.iqama = ""
        state.prayer = day()
        com.qafost.nabd.notify.AdhanService.active = null
        com.qafost.nabd.screens.sceneStyleOverride = 1
        // كل لقطة قبل الصلاة بدقيقة عشان تكون هي «الصلاة القادمة»
        val plan = listOf(
            Triple("nabd-scene-fajr", 4 * 3600 + 50 * 60, false),
            Triple("nabd-scene-sunrise", 6 * 3600 + 25 * 60, false),
            Triple("nabd-scene-dhuhr", 11 * 3600 + 50 * 60, false),
            Triple("nabd-scene-asr", 15 * 3600 + 10 * 60, false),
            Triple("nabd-scene-maghrib", 17 * 3600 + 50 * 60, false),
            Triple("nabd-scene-isha", 18 * 3600 + 50 * 60, true),
        )
        plan.forEach { (name, sec, dark) ->
            state.prefs.themeMode = if (dark) "dark" else "light"
            com.qafost.nabd.screens.clockOverride = { sec }
            shot(a, name, state, dark)
        }
        com.qafost.nabd.screens.sceneStyleOverride = 0
        com.qafost.nabd.screens.clockOverride = null
    }
}
