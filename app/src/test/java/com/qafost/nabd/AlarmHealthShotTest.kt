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
import com.qafost.nabd.data.Prefs
import com.qafost.nabd.notify.PrayerAlarms
import com.qafost.nabd.ui.NabdTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** شاشة «أذان في الميعاد بالظبط» بفحصها الذاتي. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlarmHealthShotTest {

    private fun shot(activity: ComponentActivity, name: String, dark: Boolean) {
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = dark) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Box(Modifier.fillMaxSize()) {
                            com.qafost.nabd.screens.AlarmSetupScreen(onClose = {})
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
        Canvas(bmp).drawColor(if (dark) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        view.draw(Canvas(bmp))
        File("/tmp/$name.png").outputStream().use {
            Bitmap.createScaledBitmap(bmp, w / 3 * 2, h / 3 * 2, true).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun health() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val prefs = Prefs(a)
        prefs.adhanEnabled = true
        // سجّل منبه ومنبه وصل عشان السطور تبان بأرقام حقيقية
        PrayerAlarms.recordArmed(a, "المغرب 17:59", System.currentTimeMillis() + 39L * 60L * 1000L)
        PrayerAlarms.recordFired(a, "العصر 15:21")
        shot(a, "nabd-alarm-health", false)
        shot(a, "nabd-alarm-health-dark", true)
    }
}
