package com.qafost.nabd

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.qafost.nabd.ui.Accent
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

    @Test
    fun gold() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        render(activity, Accents[1], "sp_gold", 24)
    }
}
