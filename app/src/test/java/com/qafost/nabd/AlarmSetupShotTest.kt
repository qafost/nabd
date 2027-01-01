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
import com.qafost.nabd.screens.AlarmSetupScreen
import com.qafost.nabd.ui.NabdTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** يرسم شاشة «أذان في الميعاد بالظبط» وشاشة المواقيت بالشريط الحقيقي للمراجعة بالعين. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlarmSetupShotTest {

    private fun shot(activity: ComponentActivity, name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        val view = ComposeView(activity).apply { setContent(content) }
        activity.setContentView(view)
        val w = 1080
        val h = 2340
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        File("/tmp/$name.png").outputStream().use { Bitmap.createScaledBitmap(bmp, w / 3 * 2, h / 3 * 2, true).compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun shots() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        shot(activity, "nabd-alarmsetup-light") {
            NabdTheme(dark = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AlarmSetupScreen(onClose = {})
                }
            }
        }
        // الشاشة الحقيقية بالشريط العائم زي ما التطبيق بيرسمها (مش هارنس مبسّط)
        val state = AppState(activity)
        state.prayer = PrayerDay(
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
        state.prefs.themeMode = "light"
        state.prefs.alarmSetupSeen = true
        shot(activity, "nabd-appcontent-light") {
            NabdTheme(dark = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.fillMaxSize()) { AppContent(state, onThemeMode = {}) }
                }
            }
        }
    }
}
