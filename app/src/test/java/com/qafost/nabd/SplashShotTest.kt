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
import com.qafost.nabd.ui.NabdTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** يرسم سبلاش «نبض» عند ٤ لحظات من الأنيميشن، ليلي ونهاري. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplashShotTest {

    private fun shot(name: String, dark: Boolean, p: Float) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = dark) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Box(Modifier.fillMaxSize()) { SplashPulse(p) }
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
    fun frames() {
        shot("nabd-splash-1-draw.png", true, 0.30f)
        shot("nabd-splash-2-circle.png", true, 0.55f)
        shot("nabd-splash-3-zoom.png", true, 0.80f)
        shot("nabd-splash-4-light.png", false, 0.55f)
    }
}
