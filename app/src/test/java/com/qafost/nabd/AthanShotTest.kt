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
import com.qafost.nabd.screens.AthanScreen
import com.qafost.nabd.ui.Accents
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.setAccent
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AthanShotTest {

    private val day = PrayerDay(
        times = listOf(
            PrayerTime("fajr", "الفجر", "05:19", true),
            PrayerTime("sunrise", "الشروق", "06:51", false),
            PrayerTime("dhuhr", "الظهر", "11:58", true),
            PrayerTime("asr", "العصر", "14:47", true),
            PrayerTime("maghrib", "المغرب", "17:06", true),
            PrayerTime("isha", "العشاء", "18:29", true),
        ),
        hijri = "٢٢ رجب ١٤٤٨",
        city = "القاهرة",
        lat = 30.0444,
        lon = 31.2357,
    )

    private fun shot(name: String, dark: Boolean, accentIdx: Int) {
        setAccent(Accents[accentIdx], dark)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = AppState(activity)
        state.prayer = day
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = dark) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Box(Modifier.fillMaxSize()) {
                            AthanScreen(state, prayerKey = "maghrib", onStopAdhan = {}, onOpenAdhkar = {}, onClose = {})
                        }
                    }
                }
            }
        }
        activity.setContentView(view)
        val w = 1080
        val h = 2340
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val out = Bitmap.createScaledBitmap(bmp, w / 3 * 2, h / 3 * 2, true)
        File(System.getProperty("java.io.tmpdir"), name).outputStream().use {
            out.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun athanLight() { shot("nabd-athan-light.png", false, 0) }

    @Test
    fun athanDark() { shot("nabd-athan-dark.png", true, 0) }
}
