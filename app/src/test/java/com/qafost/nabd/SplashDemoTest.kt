package com.qafost.nabd

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.qafost.nabd.ui.Accent
import com.qafost.nabd.ui.Accents
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.setAccent
import org.junit.Test
import kotlin.math.pow
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** يطلّع فريمات سبلاش «نبض» بلونين مختلفين، عشان يترندروا فيديو للمراجعة. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplashDemoTest {

    private fun render(activity: ComponentActivity, accent: Accent, dirName: String, frames: Int) {
        setAccent(accent, true)
        val dir = File(System.getProperty("java.io.tmpdir"), dirName).apply { mkdirs() }
        for (i in 0 until frames) {
            val p = i / (frames - 1f)
            val view = ComposeView(activity).apply {
                setContent {
                    NabdTheme(dark = true) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            SplashPulse(p)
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
            File(dir, "f%02d.png".format(i)).outputStream().use {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }

    @Test
    fun green() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        render(activity, Accents[0], "sp_green", 48)
    }


    /** فريمات الدخول: السبلاش ثم التطبيق بيظهر عند 2.63 — عشان سرعة الدخول تتراجع زي الأصل. */
    @Test
    fun entry() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        setAccent(Accents[0], true)
        val state = AppState(activity)
        state.prefs.alarmSetupSeen = true
        state.prayer = com.qafost.nabd.data.PrayerDay(
            times = listOf(
                com.qafost.nabd.data.PrayerTime("fajr", "الفجر", "05:12", true),
                com.qafost.nabd.data.PrayerTime("sunrise", "الشروق", "06:31", false),
                com.qafost.nabd.data.PrayerTime("dhuhr", "الظهر", "11:58", true),
                com.qafost.nabd.data.PrayerTime("asr", "العصر", "15:21", true),
                com.qafost.nabd.data.PrayerTime("maghrib", "المغرب", "17:59", true),
                com.qafost.nabd.data.PrayerTime("isha", "العشاء", "19:14", true),
            ),
            hijri = com.qafost.nabd.data.PrayerCalc.hijri(java.util.Calendar.getInstance()),
            city = "القاهرة", lat = 30.0444, lon = 31.2357,
        )
        val dir = File(System.getProperty("java.io.tmpdir"), "sp_entry").apply { mkdirs() }
        // من 2.40 لـ3.00 ثانية
        val frames = 20
        for (i in 0 until frames) {
            val p = 0.80f + 0.20f * i / (frames - 1f)
            val view = ComposeView(activity).apply {
                setContent {
                    NabdTheme(dark = false) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                                SplashPulse(minOf(p, 0.84f))
                                if (p >= 0.877f) {
                                    val e = ((p - 0.877f) / 0.0867f).coerceIn(0f, 1f)
                                    androidx.compose.foundation.layout.Box(
                                        Modifier.fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = 0.92f + 0.08f * e
                                                scaleY = scaleX
                                                alpha = (e / 0.62f).pow(0.8f).coerceIn(0f, 1f)
                                            },
                                    ) { AppContent(state, onThemeMode = {}) }
                                }
                            }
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
            File(dir, "e%02d.png".format(i)).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
