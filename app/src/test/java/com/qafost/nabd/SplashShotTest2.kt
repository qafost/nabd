package com.qafost.nabd

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.ComposeView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** بيرسم السبلاش نفسه عشان يتراجع بالعين: تدرّج بينك + اللوجو الأبيض وسط الشاشة. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplashShotTest2 {

    @Test
    fun splashFrame() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val view = ComposeView(activity).apply { setContent { SplashLogo() } }
        activity.setContentView(view)
        val w = 720
        val h = 1560
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()
        val big = Bitmap.createBitmap(w * 3 / 2, h * 3 / 2, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(big))
        val out = Bitmap.createScaledBitmap(big, w, h, true)
        File(System.getProperty("java.io.tmpdir"), "nabd-splash-verify-217.png").outputStream().use {
            out.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
