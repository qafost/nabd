package com.qafost.nabd

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import com.qafost.nabd.screens.AdhkarScreen
import com.qafost.nabd.screens.CapsuleBar
import com.qafost.nabd.screens.TasbihScreen
import com.qafost.nabd.screens.LibraryScreen
import com.qafost.nabd.screens.SettingsScreen
import com.qafost.nabd.screens.QiblaScreen
import com.qafost.nabd.ui.NabdTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** يرسم شاشات الأذكار والتسبيح (v3) للمراجعة بالعين. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Screen3ShotTest {

    private fun shot(name: String, dark: Boolean, bar: Int, content: @androidx.compose.runtime.Composable () -> Unit) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = dark) {
                  androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl,
                  ) {
                    Box(Modifier.fillMaxSize().background(com.qafost.nabd.ui.NabdTheme.colors.bg)) {
                        Box(Modifier.fillMaxSize().padding(bottom = 105.dp)) { content() }
                        CapsuleBar(selected = bar, onSelect = {}, modifier = Modifier.align(Alignment.BottomCenter))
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
    fun adhkar() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = AppState(activity)
        shot("nabd-adhkar-dark.png", true, 1) { AdhkarScreen(state, onOpenTasbih = {}, onBack = {}) }
    }

    @Test
    fun tasbih() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = AppState(activity)
        state.prefs.tasbihCount = 123
        shot("nabd-tasbih-dark.png", true, 3) { TasbihScreen(state, onBack = {}) }
    }

    @Test
    fun library() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = AppState(activity)
        state.prefs.lastSurah = 18
        shot("nabd-quran-dark.png", true, 0) { LibraryScreen(state, onOpenReader = {}, onOpenSettings = {}) }
    }

    @Test
    fun settings() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = AppState(activity)
        shot("nabd-settings-dark.png", true, 4) { SettingsScreen(state, onBack = {}, onThemeMode = {}) }
    }

    @Test
    fun qibla() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = AppState(activity)
        shot("nabd-qibla-dark.png", true, 2) { QiblaScreen(state, onBack = {}) }
    }

    @Test
    fun lightSet() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = AppState(activity)
        state.prefs.lastSurah = 18
        state.prefs.tasbihCount = 123
        shot("nabd-adhkar-light.png", false, 1) { AdhkarScreen(state, onOpenTasbih = {}, onBack = {}) }
        shot("nabd-tasbih-light.png", false, 3) { TasbihScreen(state, onBack = {}) }
        shot("nabd-quran-light.png", false, 0) { LibraryScreen(state, onOpenReader = {}, onOpenSettings = {}) }
        shot("nabd-settings-light.png", false, 4) { SettingsScreen(state, onBack = {}, onThemeMode = {}) }
        shot("nabd-qibla-light.png", false, 2) { QiblaScreen(state, onBack = {}) }
    }
}
