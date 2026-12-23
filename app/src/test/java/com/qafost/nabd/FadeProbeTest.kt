package com.qafost.nabd

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.dotGrid
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Isolates why a large title renders dimmer than the same colour inside a card. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FadeProbeTest {

    private val report = StringBuilder()

    private fun probe(name: String, content: @Composable () -> Unit) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val view = ComposeView(activity).apply {
            setContent {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { content() }
            }
        }
        activity.setContentView(view)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, 1080, 600)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        val bitmap = Bitmap.createBitmap(1080, 600, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        var brightest = 0
        var litPixels = 0
        for (y in 0 until 600) {
            for (x in 0 until 1080) {
                val p = bitmap.getPixel(x, y)
                val lum = (android.graphics.Color.red(p) * 299 + android.graphics.Color.green(p) * 587 + android.graphics.Color.blue(p) * 114) / 1000
                if (lum > brightest) brightest = lum
                if (lum > 120) litPixels++
            }
        }
        report.append(name).append(": brightest=").append(brightest).append(" lit=").append(litPixels).append('\n')
        File(System.getProperty("java.io.tmpdir"), "probe-$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private val title: @Composable () -> Unit = {
        Text("يومك", color = Color(0xFFF3F3F6), fontFamily = Kufi, fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
    }

    @Test
    fun probe() {
        probe("a-plain-box") { Box(Modifier.fillMaxSize().background(Color(0xFF08080A))) { title() } }
        probe("b-fillwidth") {
            Box(Modifier.fillMaxSize().background(Color(0xFF08080A))) {
                Box(Modifier.fillMaxWidth()) { title() }
            }
        }
        probe("c-scroll") {
            Box(Modifier.fillMaxSize().background(Color(0xFF08080A))) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { title() }
            }
        }
        probe("d-dotgrid") {
            Box(Modifier.fillMaxSize().background(Color(0xFF08080A)).dotGrid(Color(0xFFF3F3F6))) { title() }
        }
        probe("e-alignstart") {
            Box(Modifier.fillMaxSize().background(Color(0xFF08080A))) {
                Box(Modifier.fillMaxWidth()) {
                    Text("يومك", color = Color(0xFFF3F3F6), fontFamily = Kufi, fontSize = 32.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        File(System.getProperty("java.io.tmpdir"), "probe-report.txt").writeText(report.toString())
    }
}
