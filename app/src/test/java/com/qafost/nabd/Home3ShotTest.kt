package com.qafost.nabd

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.ComposeView
import com.qafost.nabd.data.PrayerDay
import com.qafost.nabd.data.PrayerTime
import com.qafost.nabd.screens.HomeTimes
import com.qafost.nabd.ui.NabdTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** يرسم شاشة المواقيت الجديدة (v3) في الوضعين عشان تتراجع بالعين. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Home3ShotTest {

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
        city = "القاهرة",
        lat = 30.0444,
        lon = 31.2357,
    )

    @Test
    fun shots() {
        for (dark in listOf(true, false)) {
            val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
            val state = AppState(activity)
            state.prayer = day
            val view = ComposeView(activity).apply {
                setContent {
                    NabdTheme(dark = dark) {
                      androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl,
                      ) {
                        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                            HomeTimes(state, onOpenQibla = {}, onPlayAdhan = {})
                            com.qafost.nabd.screens.CapsuleBar(
                                selected = 2,
                                onSelect = {},
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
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
            val big = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(big))
            val out = Bitmap.createScaledBitmap(big, w / 3 * 2, h / 3 * 2, true)
            val name = if (dark) "nabd-home3-dark.png" else "nabd-home3-light.png"
            File(System.getProperty("java.io.tmpdir"), name).outputStream().use {
                out.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }
}
