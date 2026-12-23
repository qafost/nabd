package com.qafost.nabd

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import com.qafost.nabd.ui.NabdTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the splash on the JVM (native graphics) at fixed points on its timeline and writes PNG
 * frames, so the animation can be looked at as a video without a device.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplashShotTest {

    private val width = 1080
    private val height = 2340

    private fun render(t: Int, out: File) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = true) {
                    SplashView(dark = true, accent = Color(0xFFFF2D78), previewTimeMs = t) { }
                }
            }
        }
        activity.setContentView(view)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, width, height)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun captureSplashFrames() {
        val dir = File(System.getProperty("java.io.tmpdir"), "splash-frames")
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() }
        var t = 0
        var i = 0
        while (t <= 1667) {
            render(t, File(dir, String.format("frame-%03d.png", i)))
            t += 33
            i++
        }
        println("SPLASH_FRAMES=" + dir.absolutePath + " count=" + i)
    }
}
