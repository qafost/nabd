package com.qafost.nabd

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.qafost.nabd.ui.NabdTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders the home on the JVM so the «الروح» layout can be looked at without a device. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeShotTest {

    @Test
    fun homeDark() = shot("shot-home-dark.png", dark = true)

    @Test
    fun homeLight() = shot("shot-home-light.png", dark = false)

    @Test
    fun timesDark() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = seeded(activity)
        state.prefs.masjid = "مسجد النور"
        com.qafost.nabd.data.Iqama.write(
            state.prefs,
            mapOf(
                "fajr" to com.qafost.nabd.data.Iqama.Rule(com.qafost.nabd.data.Iqama.OFFSET, 20),
                "dhuhr" to com.qafost.nabd.data.Iqama.Rule(com.qafost.nabd.data.Iqama.OFFSET, 15),
                "asr" to com.qafost.nabd.data.Iqama.Rule(com.qafost.nabd.data.Iqama.OFFSET, 15),
                "maghrib" to com.qafost.nabd.data.Iqama.Rule(com.qafost.nabd.data.Iqama.OFFSET, 10),
                "isha" to com.qafost.nabd.data.Iqama.Rule(com.qafost.nabd.data.Iqama.OFFSET, 15),
            ),
        )
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = true) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        com.qafost.nabd.screens.TimesScreen(state, onBack = {}, onEditIqama = {})
                    }
                }
            }
        }
        capture(activity, view, "shot-times.png")
    }

    @Test
    fun readerDark() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = seeded(activity)
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = true) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        com.qafost.nabd.screens.ReaderScreen(state, surah = 67, onBack = {})
                    }
                }
            }
        }
        capture(activity, view, "shot-reader.png")
    }

    @Test
    fun skyFajr() = skyShot("shot-sky-fajr.png", com.qafost.nabd.screens.Sky.FAJR, "١٠:٢٥:٤٤", "fajr")

    @Test
    fun skySunrise() = skyShot("shot-sky-sunrise.png", com.qafost.nabd.screens.Sky.SUNRISE, "١٢:٢٥:٤٤", "sunrise")

    @Test
    fun skyDay() = skyShot("shot-sky-day.png", com.qafost.nabd.screens.Sky.DAY, "١٧:٢٥:٤٤", "asr")

    @Test
    fun skySunset() = skyShot("shot-sky-sunset.png", com.qafost.nabd.screens.Sky.SUNSET, "٢١:٢٥:٤٤", "maghrib")

    @Test
    fun skyNight() = skyShot("shot-sky-night.png", com.qafost.nabd.screens.Sky.NIGHT, "٢٣:١٠:٠٥", "isha")

    @Test
    fun theAppStartsOnTheSky() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = seeded(activity)
        state.prefs.voiceOn = false
        state.prefs.tourDone = true
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = true) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        // The real start screen, wired as the app opens it: no preview constants.
                        AppContent(state, onThemeMode = {})
                    }
                }
            }
        }
        capture(activity, view, "shot-home-sky.png")
    }

    @Test
    fun pillA() = pillShot("shot-pill-a.png", com.qafost.nabd.screens.PillStyle.A)

    @Test
    fun pillB() = pillShot("shot-pill-b.png", com.qafost.nabd.screens.PillStyle.B)

    @Test
    fun pillC() = pillShot("shot-pill-c.png", com.qafost.nabd.screens.PillStyle.C)

    /** The same عصر screen with each candidate for the floating tab bar, on the frosted list. */
    private fun pillShot(name: String, style: com.qafost.nabd.screens.PillStyle) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = seeded(activity)
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = true) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                            com.qafost.nabd.screens.SkyScreen(
                                state,
                                onOpenSettings = {},
                                onOpenTimes = {},
                                previewSky = com.qafost.nabd.screens.Sky.DAY,
                                previewCountdown = "١٧:٢٥:٤٤",
                                previewNextKey = "asr",
                                bottomInset = 92.dp,
                            )
                            com.qafost.nabd.screens.BottomPill(
                                selected = 0,
                                onSelect = {},
                                style = style,
                                modifier = androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }
        }
        capture(activity, view, name)
    }

    private fun skyShot(name: String, sky: com.qafost.nabd.screens.Sky, countdown: String, nextKey: String) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = seeded(activity)
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = true) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        com.qafost.nabd.screens.SkyScreen(
                            state,
                            onOpenSettings = {},
                            onOpenTimes = {},
                            previewSky = sky,
                            previewCountdown = countdown,
                            previewNextKey = nextKey,
                        )
                    }
                }
            }
        }
        capture(activity, view, name)
    }

    private fun seeded(activity: ComponentActivity): AppState {
        val state = AppState(activity.applicationContext)
        state.prayer = com.qafost.nabd.data.PrayerDay(
            times = listOf(
                // the real aladhan answer for Cairo on 23-12-2026 (method 5), not invented numbers
                com.qafost.nabd.data.PrayerTime("fajr", "الفجر", "05:15", true),
                com.qafost.nabd.data.PrayerTime("sunrise", "الشروق", "06:48", false),
                com.qafost.nabd.data.PrayerTime("dhuhr", "الظهر", "11:54", true),
                com.qafost.nabd.data.PrayerTime("asr", "العصر", "14:42", true),
                com.qafost.nabd.data.PrayerTime("maghrib", "المغرب", "17:00", true),
                com.qafost.nabd.data.PrayerTime("isha", "العشاء", "18:24", true),
            ),
            hijri = "١٤ رجب ١٤٤٨",
            city = "Cairo",
            lat = 30.0444,
            lon = 31.2357,
        )
        return state
    }

    private fun capture(activity: ComponentActivity, view: View, name: String) {
        activity.setContentView(view)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, 1080, 2340)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        val bitmap = Bitmap.createBitmap(1080, 2340, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File(System.getProperty("java.io.tmpdir"), name).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun shot(name: String, dark: Boolean) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = AppState(activity.applicationContext)
        // The emulator has no network: feed the screen a real Cairo day so the render shows the
        // counter and the next prayer the way the phone will.
        state.prayer = com.qafost.nabd.data.PrayerDay(
            times = listOf(
                // the real aladhan answer for Cairo on 23-12-2026 (method 5), not invented numbers
                com.qafost.nabd.data.PrayerTime("fajr", "الفجر", "05:15", true),
                com.qafost.nabd.data.PrayerTime("sunrise", "الشروق", "06:48", false),
                com.qafost.nabd.data.PrayerTime("dhuhr", "الظهر", "11:54", true),
                com.qafost.nabd.data.PrayerTime("asr", "العصر", "14:42", true),
                com.qafost.nabd.data.PrayerTime("maghrib", "المغرب", "17:00", true),
                com.qafost.nabd.data.PrayerTime("isha", "العشاء", "18:24", true),
            ),
            hijri = "١٤ رجب ١٤٤٨",
            city = "Cairo",
            lat = 30.0444,
            lon = 31.2357,
        )
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = dark) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        // Same frame as the app: the screen's own background, then the bar underneath.
                        androidx.compose.foundation.layout.Box(
                            androidx.compose.ui.Modifier
                                .fillMaxSize()
                                .background(com.qafost.nabd.ui.NabdTheme.colors.bg),
                        ) {
                            androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.fillMaxSize()) {
                                androidx.compose.foundation.layout.Box(
                                    androidx.compose.ui.Modifier.weight(1f).fillMaxWidth(),
                                ) {
                                    com.qafost.nabd.screens.DayScreen(state, onOpenAdhkar = {}, onOpenIqama = {}, onOpenReader = {}, onOpenTimes = {})
                                }
                                com.qafost.nabd.ui.BottomBar(selected = 0, onSelect = {})
                            }
                        }
                    }
                }
            }
        }
        activity.setContentView(view)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, 1080, 2340)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        val bitmap = Bitmap.createBitmap(1080, 2340, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File(System.getProperty("java.io.tmpdir"), name).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
