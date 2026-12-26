package com.qafost.nabd

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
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
    fun conceptBeads() = conceptShot("shot-concept-beads.png", 172.dp) { m, _ ->
        com.qafost.nabd.screens.BeadsBar(0, {}, m)
    }




    @Test
    fun conceptSkylineAsr() = conceptShot("shot-concept-skyline-asr.png", 172.dp) { m, _ ->
        com.qafost.nabd.screens.SkylineBar(com.qafost.nabd.screens.Sky.DAY, 0, {}, m)
    }

    @Test
    fun conceptSkylineFajr() = conceptShot(
        "shot-concept-skyline-fajr.png",
        172.dp,
        com.qafost.nabd.screens.Sky.FAJR,
        "٠٤:٥٩:١٢",
        "fajr",
    ) { m, _ ->
        com.qafost.nabd.screens.SkylineBar(com.qafost.nabd.screens.Sky.FAJR, 0, {}, m)
    }



    @Test
    fun bareAsr() = conceptShot("shot-bare-asr.png", 0.dp, sheetGap = 208.dp) { m, f ->
        com.qafost.nabd.screens.FloatingBar(0, {}, tint = com.qafost.nabd.screens.skyTint(com.qafost.nabd.screens.Sky.DAY), modifier = m)
    }

    /** الشريط بعد ما اتوصّل في التطبيق: نفس تركيب NabdApp — سما كاملة والشريط عائم فوقها. */
    private fun wiredShot(
        name: String,
        sky: com.qafost.nabd.screens.Sky,
        nextKey: String,
        countdown: String,
        phase: Float? = null,
    ) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = seeded(activity)
        val frosted = blurredSky(activity, sky).asImageBitmap()
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = true) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                            com.qafost.nabd.screens.SkyScreen(
                                state,
                                onOpenSettings = {},
                                onOpenTimes = {},
                                previewSky = sky,
                                previewCountdown = countdown,
                                previewNextKey = nextKey,
                                bottomInset = 0.dp,
                                frosted = frosted,
                                sheetBottomGap = 120.dp,
                            )
                            androidx.compose.foundation.layout.Column(
                                androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
                            ) {
                                com.qafost.nabd.screens.FloatingBar(
                                    selected = 0,
                                    tint = com.qafost.nabd.screens.skyTint(sky),
                                    onSelect = {},
                                )
                            }
                        }
                    }
                }
            }
        }
        capture(activity, view, name)
    }

    /** فريمات الخلفية الحية من نفس كود التطبيق، عشان نعمل منها mp4. */
    @Test
    fun liveFrames() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = seeded(activity)
        val sky = com.qafost.nabd.screens.Sky.SUNSET
        val frosted = blurredSky(activity, sky).asImageBitmap()
        val phase = androidx.compose.runtime.mutableStateOf(0f)
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = true) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                            com.qafost.nabd.screens.SkyScreen(
                                state,
                                onOpenSettings = {},
                                onOpenTimes = {},
                                previewSky = sky,
                                previewCountdown = "٠٠:٢٢:٠٨",
                                previewNextKey = "maghrib",
                                bottomInset = 0.dp,
                                frosted = frosted,
                                sheetBottomGap = 120.dp,
                                previewPhase = phase.value,
                            )
                            androidx.compose.foundation.layout.Column(
                                androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
                            ) {
                                com.qafost.nabd.screens.FloatingBar(selected = 0, tint = com.qafost.nabd.screens.skyTint(sky), onSelect = {})
                            }
                        }
                    }
                }
            }
        }
        activity.setContentView(view)
        val fw = 720
        val fh = 1560
        view.measure(
            View.MeasureSpec.makeMeasureSpec(fw, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(fh, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, fw, fh)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        val total = 75
        val cfg = File("/tmp/nabd_frames.txt").takeIf { it.exists() }?.readText()?.trim()
        val from = cfg?.substringBefore(',')?.toIntOrNull() ?: 0
        val to = cfg?.substringAfter(',')?.toIntOrNull() ?: total
        val big = Bitmap.createBitmap(fw * 3 / 2, fh * 3 / 2, Bitmap.Config.ARGB_8888)
        val small = Bitmap.createBitmap(fw, fh, Bitmap.Config.ARGB_8888)
        for (i in from until to) {
            val p = if (total <= 1) 0f else i / (total - 1).toFloat()
            phase.value = if (p <= 0.5f) p * 2f else 2f - p * 2f
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            big.eraseColor(0)
            view.draw(Canvas(big))
            small.eraseColor(0)
            Canvas(small).drawBitmap(big, null, android.graphics.Rect(0, 0, fw, fh), null)
            File(System.getProperty("java.io.tmpdir"), "live-%03d.png".format(i)).outputStream().use {
                small.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }

    @Test
    fun wiredAsr() = wiredShot("shot-wired-asr.png", com.qafost.nabd.screens.Sky.ASR, "asr", "١٥:٢٢:٠٨")

    @Test
    fun wiredSunset() = wiredShot("shot-wired-sunset.png", com.qafost.nabd.screens.Sky.SUNSET, "maghrib", "٠٠:٢٢:٠٨")

    @Test
    fun wiredFajr() = wiredShot("shot-wired-fajr.png", com.qafost.nabd.screens.Sky.FAJR, "fajr", "٠٣:٢٢:٠٨")

    @Test
    fun wiredNight() = wiredShot("shot-wired-night.png", com.qafost.nabd.screens.Sky.NIGHT, "isha", "٠١:١٢:٠٨")

    @Test
    fun wiredDay() = wiredShot("shot-wired-day.png", com.qafost.nabd.screens.Sky.DAY, "dhuhr", "٠٢:١٢:٠٨")

    @Test
    fun wiredSunrise() = wiredShot("shot-wired-sunrise.png", com.qafost.nabd.screens.Sky.SUNRISE, "sunrise", "٠٠:٤٢:٠٨")

    /** لوحة «المزيد» مفتوحة فوق الشريط. */
    @Test
    fun moreOpen() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = seeded(activity)
        val sky = com.qafost.nabd.screens.Sky.of(
            state.prayer?.next()?.prayer?.key ?: "asr",
        )
        val frosted = blurredSky(activity, sky).asImageBitmap()
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = true) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                            com.qafost.nabd.screens.SkyScreen(
                                state,
                                onOpenSettings = {},
                                onOpenTimes = {},
                                previewCountdown = "١٧:٢٥:٤٤",
                                previewNextKey = "asr",
                                bottomInset = 0.dp,
                                frosted = frosted,
                                sheetBottomGap = 120.dp,
                            )
                            androidx.compose.foundation.layout.Column(
                                androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
                            ) {
                                com.qafost.nabd.screens.MorePanel(
                                    tint = com.qafost.nabd.screens.skyTint(sky),
                                    onPick = {},
                                )
                                com.qafost.nabd.screens.FloatingBar(
                                    selected = 4,
                                    tint = com.qafost.nabd.screens.skyTint(sky),
                                    onSelect = {},
                                )
                            }
                        }
                    }
                }
            }
        }
        capture(activity, view, "shot-more.png")
    }

    @Test
    fun bareSunrise() = conceptShot(
        "shot-bare-sunrise.png",
        0.dp,
        com.qafost.nabd.screens.Sky.SUNRISE,
        "٠٦:٠٤:٤٠",
        "sunrise",
        sheetGap = 208.dp,
    ) { m, f ->
        com.qafost.nabd.screens.FloatingBar(0, {}, tint = com.qafost.nabd.screens.skyTint(com.qafost.nabd.screens.Sky.SUNRISE), modifier = m)
    }

    /** Frames for a GIF of the press animation: the same code, with the icon scale forced. */
    @Test
    fun pressFrames() {
        listOf(1.06f, 0.98f, 0.88f, 0.82f, 0.90f, 1.00f, 1.06f).forEachIndexed { i, v ->
            conceptShot("shot-press-$i.png", 0.dp, sheetGap = 208.dp) { m, _ ->
                com.qafost.nabd.screens.FloatingBar(
                    0,
                    {},
                    tint = com.qafost.nabd.screens.skyTint(com.qafost.nabd.screens.Sky.DAY),
                    modifier = m,
                    demoScale = v,
                )
            }
        }
    }

    @Test
    fun plainAsr() = conceptShot("shot-plain-asr.png", 96.dp, gentleGlass = true) { m, f ->
        com.qafost.nabd.screens.PlainBar(0, {}, f, modifier = m)
    }

    @Test
    fun plainFajr() = conceptShot(
        "shot-plain-fajr.png",
        96.dp,
        com.qafost.nabd.screens.Sky.FAJR,
        "٠٤:٥٩:١٢",
        "fajr",
        gentleGlass = true,
    ) { m, f ->
        com.qafost.nabd.screens.PlainBar(0, {}, f, modifier = m)
    }

    @Test
    fun conceptHorizon() = conceptShot("shot-concept-horizon.png", 172.dp) { m, _ ->
        com.qafost.nabd.screens.HorizonBar(0, {}, m)
    }

    @Test
    fun conceptMihrab() = conceptShot("shot-concept-mihrab.png", 172.dp) { m, _ ->
        com.qafost.nabd.screens.MihrabBar(0, {}, m)
    }

    /** The same عصر screen with a real blurred sky behind the list, and one navigation idea on top. */
    private fun conceptShot(
        name: String,
        inset: androidx.compose.ui.unit.Dp = 172.dp,
        sky: com.qafost.nabd.screens.Sky = com.qafost.nabd.screens.Sky.DAY,
        countdown: String = "١٧:٢٥:٤٤",
        nextKey: String = "asr",
        gentleGlass: Boolean = false,
        sheetGap: androidx.compose.ui.unit.Dp = 0.dp,
        bar: @androidx.compose.runtime.Composable (androidx.compose.ui.Modifier, androidx.compose.ui.graphics.ImageBitmap) -> Unit) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val state = seeded(activity)
        val frosted = blurredSky(activity, sky).asImageBitmap()
        val barGlass = if (gentleGlass) blurredSky(activity, sky, 4).asImageBitmap() else frosted
        val view = ComposeView(activity).apply {
            setContent {
                NabdTheme(dark = true) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                            com.qafost.nabd.screens.SkyScreen(
                                state,
                                onOpenSettings = {},
                                onOpenTimes = {},
                                previewSky = sky,
                                previewCountdown = countdown,
                                previewNextKey = nextKey,
                                bottomInset = inset,
                                frosted = frosted,
                                sheetBottomGap = sheetGap,
                            )
                            bar(androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter), barGlass)
                        }
                    }
                }
            }
        }
        capture(activity, view, name)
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

    /** The screen as pixels, without writing a file — used to blur the sky for the frost. */
    private fun snapshot(activity: ComponentActivity, view: View): Bitmap {
        activity.setContentView(view)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, 1080, 2340)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        val bitmap = Bitmap.createBitmap(1080, 2340, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    /** A real blur for the render: shrink, grow, shrink again — the same softness as a 22dp blur. */
    private fun blurredSky(
        activity: ComponentActivity,
        skyKind: com.qafost.nabd.screens.Sky = com.qafost.nabd.screens.Sky.DAY,
        downscale: Int = 12,
    ): android.graphics.Bitmap {
        val sky = ComposeView(activity).apply {
            setContent {
                com.qafost.nabd.screens.SkyBackdrop(skyKind)
            }
        }
        val sharp = snapshot(activity, sky)
        val small = Bitmap.createScaledBitmap(sharp, sharp.width / downscale, sharp.height / downscale, true)
        val grown = Bitmap.createScaledBitmap(small, sharp.width, sharp.height, true)
        val again = Bitmap.createScaledBitmap(grown, sharp.width / (downscale / 3).coerceAtLeast(1), sharp.height / (downscale / 3).coerceAtLeast(1), true)
        return Bitmap.createScaledBitmap(again, sharp.width, sharp.height, true)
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
// run 1798164359
// r1798164503
// rev 1798164647
// rev2 1798164779
// rev3 1798164898
// revA 1798164996
// revB 1798165182
// rev4 1798165374
// rev5 1798165576
// rev6 1798165698
// rev7 1798165809
// rev8 1798165917
// rev9 1798166034
// rev10 1798166062
// rev11 1798166186
// rev12 1798166311
// rev13 1798166422
// revB2 1798166532
// revC2 1798166631
// rev20 1798183417
// rev21 1798183529
// rev22 1798183632
// rev23 1798183738
// rev30 1798185543
// rev31 1798186035
// rev40 1798187675
// rev41 1798187860
// rev50 1798189151
// rev60 1798228727
