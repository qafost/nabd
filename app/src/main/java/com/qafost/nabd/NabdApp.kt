package com.qafost.nabd

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.data.Adhkar
import com.qafost.nabd.data.Dhikr
import com.qafost.nabd.data.PrayerApi
import com.qafost.nabd.data.PrayerDay
import com.qafost.nabd.data.Prefs
import com.qafost.nabd.data.QuranData
import com.qafost.nabd.data.Reciters
import com.qafost.nabd.player.Playback
import com.qafost.nabd.player.Voice
import com.qafost.nabd.screens.AthanScreen
import com.qafost.nabd.screens.DayScreen
import com.qafost.nabd.screens.IqamaScreen
import com.qafost.nabd.screens.AdhkarScreen
import com.qafost.nabd.screens.CelebrateOverlay
import com.qafost.nabd.screens.DuaScreen
import com.qafost.nabd.screens.GuideBubble
import com.qafost.nabd.screens.HomeScreen
import com.qafost.nabd.screens.LibraryScreen
import com.qafost.nabd.screens.PrayerScreen
import com.qafost.nabd.screens.QiblaScreen
import com.qafost.nabd.screens.ReaderScreen
import com.qafost.nabd.screens.SettingsScreen
import com.qafost.nabd.screens.TimesScreen
import com.qafost.nabd.screens.VoiceAskScreen
import com.qafost.nabd.screens.TasbihScreen
import com.qafost.nabd.ui.BottomBar
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Tok
import com.qafost.nabd.ui.accentById
import com.qafost.nabd.ui.setAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.qafost.nabd.R
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.animation.core.LinearEasing
import kotlin.math.PI
import kotlin.math.pow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer

sealed class Route {
    data object Tabs : Route()
    data object Adhkar : Route()
    data object Iqama : Route()
    data object Times : Route()
    data class Athan(val key: String) : Route()
    data class Reader(val surah: Int) : Route()
    data object Qibla : Route()
    data object Tasbih : Route()
    data object Dua : Route()
    data object Settings : Route()
}

class AppState(context: Context) {
    val prefs = Prefs(context)
    val quran = QuranData(context)
    val adhkar: List<Dhikr> = Adhkar.load(context)
    var prayer by mutableStateOf<PrayerDay?>(null)
    var themeMode by mutableStateOf(prefs.themeMode)

    init {
        Playback.quran = quran
        Playback.setReciter(context, Reciters.byId(prefs.reciterId))
    }
}

/**
 * سبلاش «نبض» المتحرّك، بالأخضر: الموجة بتترسم لوحدها، بعد كده بتتلم جوّه دايرة،
 * والدايرة بتكبر زوم لحد ما تغطّي الشاشة، وبعدها الرئيسية بتظهر فوقها.
 * كله بالكود — مفيش فيديو ولا صورة، فمفيش أي بينك ومفيش وميض أول فريم.
 */
@androidx.compose.runtime.Composable
internal fun SplashLogo() {
    val t = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        t.animateTo(1f, androidx.compose.animation.core.tween(1750, easing = androidx.compose.animation.core.LinearEasing))
    }
    SplashPulse(t.value)
}

/** يرسم السبلاش عند تقدّم معيّن (٠ لـ ١) — منفصلة عن الأنيميشن عشان تترندر وتتراجع. */
@androidx.compose.runtime.Composable
internal fun SplashPulse(progress: Float) {
    val accent = Tok.accent
    val bg = Tok.bg
    val fg = Tok.fg
    androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.fillMaxSize()) {
        drawRect(bg)
        val p = progress
        val cx = size.width / 2f
        val cy = size.height / 2f
        // الموجة في مساحة ١٠٨×١٠٨ زي الأيقونة بالظبط
        val unit = size.minDimension / 108f
        fun wave(): androidx.compose.ui.graphics.Path {
            fun x(v: Float) = cx + (v - 54f) * unit
            fun y(v: Float) = cy + (v - 54f) * unit
            return androidx.compose.ui.graphics.Path().apply {
                moveTo(x(33.84f), y(58.56f))
                cubicTo(x(43.08f), y(58.56f), x(45.60f), y(44.28f), x(54.00f), y(44.28f))
                cubicTo(x(62.40f), y(44.28f), x(64.92f), y(63.60f), x(74.16f), y(63.60f))
            }
        }
        val stroke = 7f * unit
        // ٠.٠٠–٠.٤٢: الموجة بتترسم
        // ٠.٤٢–٠.٦٤: بتصغر جوّه دايرة بترسم حواليها
        // ٠.٦٤–١.٠٠: الدايرة بتكبر زوم وتغطّي الشاشة
        val draw = (p / 0.42f).coerceIn(0f, 1f)
        val shrink = ((p - 0.42f) / 0.22f).coerceIn(0f, 1f)
        val zoom = ((p - 0.64f) / 0.36f).coerceIn(0f, 1f)

        val waveScale = 1f - 0.45f * shrink
        val ringR = (46f * unit) * (0.10f + 0.90f * shrink)
        val discR = if (zoom > 0f) {
            val base = 46f * unit
            base + (kotlin.math.hypot(size.width.toDouble(), size.height.toDouble()).toFloat()) * zoom * zoom
        } else 0f

        // الدايرة الخضرا اللي بتكبر
        if (zoom > 0f) {
            drawCircle(color = accent, radius = discR, center = androidx.compose.ui.geometry.Offset(cx, cy))
        } else if (shrink > 0f) {
            drawCircle(
                color = accent,
                radius = ringR,
                center = androidx.compose.ui.geometry.Offset(cx, cy),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f * unit),
            )
        }

        // الموجة نفسها
        if (zoom < 1f) {
            val path = wave()
            val measured = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, false) }
            val len = measured.length
            val shown = androidx.compose.ui.graphics.Path()
            if (draw > 0f && len > 0f) {
                measured.getSegment(0f, len * draw, shown, true)
            }
            val waveColor = if (shrink > 0.55f) fg else accent
            if (!shown.isEmpty) {
                withTransform({
                    scale(waveScale, waveScale, androidx.compose.ui.geometry.Offset(cx, cy))
                }) {
                    drawPath(
                        path = shown,
                        color = waveColor,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = stroke,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            join = androidx.compose.ui.graphics.StrokeJoin.Round,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun NabdRoot(context: Context, onTheme: (Boolean) -> Unit = {}, openAdhan: String? = null) {
    val prefs = remember { Prefs(context) }
    val systemDark = isSystemInDarkTheme()
    var themeMode by remember { mutableStateOf(prefs.themeMode) }
    val dark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    val accent = accentById(prefs.accent)
    SideEffect { setAccent(accent, dark) }
    SideEffect { onTheme(dark) }

    var state by remember { mutableStateOf<AppState?>(null) }
    // سبلاش محلي (لوجو + أنيميشن) — مفيش فيديو ولا نت، وبعد ٩٠٠ms بيدخل على المواقيت
    var splashDone by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        Startup.mark("splash first frame")
        val built = withContext(Dispatchers.Default) { AppState(context) }
        state = built
        Startup.mark("state ready (quran index + adhkar)")
        // المواقيت على مكان الجهاز لو الإذن ممنوح، وإلا آخر مكان محفوظ
        val place = com.qafost.nabd.data.Places.refresh(context)
        built.prayer = PrayerApi.load(
            context,
            place,
            method = built.prefs.calcMethod,
            school = built.prefs.asrSchool,
            tune = built.prefs.tuneParam(),
        )
        com.qafost.nabd.notify.PrayerAlarms.reschedule(context, built.prayer, built.prefs)
        Startup.mark("prayer times loaded")
    }

    val placeScope = androidx.compose.runtime.rememberCoroutineScope()
    // صلاحية الموقع + إعادة الحساب لما المكان يتغيّر
    val permLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
    ) { granted ->
        if (granted.values.any { it }) {
            com.qafost.nabd.data.Places.refresh(context)?.let { place ->
                state?.let { st ->
                    placeScope.launch {
                        st.prayer = PrayerApi.load(
                            context,
                            place,
                            force = true,
                            method = st.prefs.calcMethod,
                            school = st.prefs.asrSchool,
                            tune = st.prefs.tuneParam(),
                        )
                        com.qafost.nabd.notify.PrayerAlarms.reschedule(context, st.prayer, st.prefs)
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        if (!com.qafost.nabd.data.Places.hasPermission(context)) {
            permLauncher.launch(
                arrayOf(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    var covered by remember { mutableStateOf(false) }
    // HARD_CAP: the splash never keeps the user waiting longer than this, whatever is still loading.
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(2600)
        covered = true
    }
    // لو الفيديو مشتغلش لأي سبب، بنفكّ الشاشة على طول بدل ما نعلّق المستخدم
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(4000)
        splashDone = true
    }
    val homeEnter = remember { Animatable(0f) }
    LaunchedEffect(splashDone) {
        if (splashDone) homeEnter.animateTo(1f, tween(durationMillis = 260, easing = FastOutSlowInEasing))
    }

    NabdTheme(dark = dark) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.fillMaxSize()) {
                // The splash draws underneath; the app fades and scales in on top of it while the
                // covering circle finishes, so the home screen is already there when it lands.
                if (!splashDone) {
                    // سبلاش الهوية: فيديو ٣ ثواني بالأخضر، بيتقفل على الفريم الأبيض
                    // وبعدها الرئيسية بتظهر فوقه — ولو الفيديو فشل، الأنيميشن بالكود بديل.
                    var videoOk by remember { mutableStateOf(true) }
                    if (videoOk) {
                        SplashVideo(
                            onCovered = { covered = true },
                            onDone = { splashDone = true },
                        )
                        LaunchedEffect(Unit) {
                            kotlinx.coroutines.delay(4200)
                            if (!splashDone) { videoOk = false }
                        }
                    } else {
                        SplashLogo()
                    }
                }
                val s = state
                if (s != null) {
                    var voiceAsked by remember { mutableStateOf(s.prefs.voiceAsked) }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val e = homeEnter.value
                                val sc = 0.92f + 0.08f * easeOutCubic(e)
                                scaleX = sc
                                scaleY = sc
                                alpha = (e / 0.62f).pow(0.8f).coerceIn(0f, 1f)
                            },
                    ) {
                        AppContent(s, onThemeMode = { themeMode = it }, openAdhan = openAdhan)
                    }
                }
            }
        }
    }
}

// ---------- splash (direction 3: wave -> pearl -> ring -> cover -> home) ----------
// Numbers come from the design spec v3 for a 1080x2340 screen; everything scales by width/1080.

private fun f(x: Float) = x.coerceIn(0f, 1f)
private fun easeOutCubic(x: Float): Float { val v = f(x); return 1f - (1f - v) * (1f - v) * (1f - v) }
private fun easeInCubic(x: Float): Float { val v = f(x); return v * v * v }
private fun easeInOutCubic(x: Float): Float {
    val v = f(x)
    return if (v < 0.5f) 4f * v * v * v else 1f - (-2f * v + 2f) * (-2f * v + 2f) * (-2f * v + 2f) / 2f
}
private fun backOut(x: Float, c: Float = 1.05f): Float {
    val v = f(x) - 1f
    return 1f + (c + 1f) * v * v * v + c * v * v
}
private fun smoothstep(x: Float): Float { val v = f(x); return v * v * (3f - 2f * v) }

private const val SPLASH_MS = 1667f

@Composable
internal fun SplashView(
    dark: Boolean,
    accent: Color,
    previewTimeMs: Int? = null,
    onCovered: () -> Unit = {},
    onDone: () -> Unit,
) {
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (previewTimeMs == null) {
            withFrameNanos { }
            clock.animateTo(SPLASH_MS, tween(durationMillis = SPLASH_MS.toInt(), easing = LinearEasing))
            Startup.mark("splash done")
            onDone()
        }
    }
    LaunchedEffect(Unit) {
        if (previewTimeMs == null) {
            kotlinx.coroutines.delay(1250)
            onCovered()
        }
    }
    val t = (previewTimeMs?.toFloat() ?: clock.value) / 1000f
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    Canvas(Modifier.fillMaxSize()) {
        val wPx = size.width
        val hPx = size.height
        val k = wPx / 1080f
        val cx = wPx / 2f

        val gradient = Brush.linearGradient(
            colors = listOf(Color(0xFF6FE0A8), Color(0xFF35C77A), Color(0xFF0F7A46)),
            start = Offset(0f, 0f),
            end = Offset(wPx, hPx),
        )
        drawRect(gradient)

        val rev = f(t / 0.34f)
        val morph = f((t - 0.34f) / 0.12f)
        val rise = easeInOutCubic(f((t - 0.46f) / 0.14f))
        val cover = easeInCubic(f((t - 0.75f) / 0.50f))
        val ringOpen = morph * (1f - cover)
        val pearlReveal = backOut(f((t - 0.17f) / 0.25f))
        val pearlAlpha = (pearlReveal * (1f - ringOpen)).coerceIn(0f, 1f)
        val ringAlpha = (ringOpen * 1.15f).coerceAtMost(1f)
        val nameAlpha = (easeOutCubic(f((t - 0.48f) / 0.27f)) * (1f - f((cover - 0.18f) / 0.22f))).coerceIn(0f, 1f)
        val lineAlpha = (easeOutCubic(f((t - 0.55f) / 0.27f)) * (1f - f((cover - 0.18f) / 0.22f))).coerceIn(0f, 1f)
        val waveAlpha = (0.95f * (1f - f((cover - 0.06f) / 0.12f))).coerceIn(0f, 1f)

        val ringCx = cx
        val ringCy = (1017f + (972f - 1017f) * rise) * k
        val pearlCy = 1017f * k
        val pearlR = 51.3f * k
        val s27 = 2.7f * k

        val wave = Path().apply {
            fun pxx(v: Float) = cx + (v - 100f) * s27
            fun pyy(v: Float) = 1060f * k + (v - 100f) * s27
            moveTo(pxx(52f), pyy(118f))
            cubicTo(pxx(74f), pyy(118f), pxx(80f), pyy(84f), pxx(100f), pyy(84f))
            cubicTo(pxx(120f), pyy(84f), pxx(126f), pyy(130f), pxx(148f), pyy(130f))
        }
        if (waveAlpha > 0.01f) {
            val measure = PathMeasure().apply { setPath(wave, false) }
            val drawn = Path()
            measure.getSegment(0f, measure.length * rev, drawn, true)
            drawPath(drawn, Color.White, style = Stroke(15f * s27, cap = StrokeCap.Round, join = StrokeJoin.Round), alpha = waveAlpha)
        }

        if (pearlAlpha > 0.01f) {
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xF7FFFFFF), Color(0xE8FFFFFF)),
                    startY = pearlCy - pearlR,
                    endY = pearlCy + pearlR,
                ),
                radius = pearlR * (1f - 0.22f * ringOpen),
                center = Offset(ringCx, pearlCy),
                alpha = pearlAlpha,
            )
            drawCircle(
                color = Color(0xFFFFFFFF),
                radius = pearlR * (1f - 0.22f * ringOpen),
                center = Offset(ringCx, pearlCy),
                style = Stroke(2f * s27),
                alpha = pearlAlpha,
            )
        }

        if (ringAlpha > 0.01f) {
            val ringRadius = (51f + 23f * ringOpen) * k
            val ringWidth = (6f + 6f * ringOpen) * k
            val angle = if (t > 0.40f) (t - 0.40f) / 0.42f * 4f * PI.toFloat() else 0f
            val sweep = 270f + 90f * f(cover / 0.25f)
            val startDeg = (angle * 180f / PI.toFloat()) - 27f
            drawArc(
                color = Color.White,
                startAngle = startDeg,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(ringCx - ringRadius, ringCy - ringRadius),
                size = Size(ringRadius * 2, ringRadius * 2),
                style = Stroke(ringWidth, cap = StrokeCap.Round),
                alpha = ringAlpha,
            )
        }

        fun drawCentered(
            text: String,
            sizePx: Float,
            baselineY: Float,
            alpha: Float,
            scaleValue: Float,
            weight: FontWeight,
            alphaFactor: Float,
        ) {
            if (alpha <= 0.01f) return
            val style = TextStyle(
                color = Color.White,
                fontSize = with(density) { sizePx.toSp() },
                fontFamily = Kufi,
                fontWeight = weight,
            )
            val laid = measurer.measure(text, style)
            val left = cx - laid.size.width / 2f
            val top = baselineY - laid.firstBaseline
            scale(scaleValue, scaleValue, pivot = Offset(cx, baselineY)) {
                drawText(laid, topLeft = Offset(left, top), alpha = alpha * alphaFactor)
            }
        }
        val nameScale = 0.96f + 0.04f * easeOutCubic(f((t - 0.48f) / 0.30f))
        val lineScale = 0.96f + 0.04f * easeOutCubic(f((t - 0.55f) / 0.30f))
        drawCentered("نبض", 78f * k, 1420f * k, nameAlpha, nameScale, FontWeight.Bold, 1f)
        drawCentered("قرآنك في يومك", 32f * k, 1500f * k, lineAlpha, lineScale, FontWeight.Normal, 0.78f)

        if (cover > 0f) {
            val corners = listOf(0f to 0f, wPx to 0f, 0f to hPx, wPx to hPx)
            val far = corners.maxOf { (x, y) -> kotlin.math.hypot(x - cx, y - ringCy) }
            val rFinal = 1.05f * far
            val rOut = 74f * k + (rFinal - 74f * k) * cover
            val ss = smoothstep(f(cover / 0.38f))
            val thick = 12f * k + (rOut - 12f * k) * ss
            val rIn = (rOut - thick).coerceAtLeast(0f)
            val mid = (rOut + rIn) / 2f
            val width = (rOut - rIn).coerceAtLeast(0.1f)
            val angle = if (t > 0.40f) (t - 0.40f) / 0.42f * 4f * PI.toFloat() else 0f
            val sweep = 270f + 90f * f(cover / 0.25f)
            val startDeg = (angle * 180f / PI.toFloat()) - 27f
            drawArc(
                brush = gradient,
                startAngle = startDeg,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(cx - mid, ringCy - mid),
                size = Size(mid * 2, mid * 2),
                style = Stroke(width, cap = StrokeCap.Round),
            )
            val veil = ((1f - cover) * (1f - cover)).coerceIn(0f, 1f)
            if (veil > 0.01f) {
                drawArc(
                    color = Color.White,
                    startAngle = startDeg,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(cx - mid, ringCy - mid),
                    size = Size(mid * 2, mid * 2),
                    style = Stroke(width, cap = StrokeCap.Round),
                    alpha = veil,
                )
            }
        }
    }
}

@Composable
internal fun AppContent(state: AppState, onThemeMode: (String) -> Unit, openAdhan: String? = null) {
    // v3: the app opens on المواقيت, the prayer timeline, not on a landing screen.
    var tab by remember { mutableStateOf(2) }
    var moreOpen by remember { mutableStateOf(false) }
    // The adhan notification opens the app straight onto the adhan screen for that prayer.
    var route by remember { mutableStateOf<Route>(if (openAdhan != null) Route.Athan(openAdhan) else Route.Tabs) }
    LaunchedEffect(openAdhan) { if (openAdhan != null) route = Route.Athan(openAdhan) }
    // The sky screen runs edge to edge, under the status bar; every other screen keeps its inset.
    val skyHome = false
    val activity = LocalContext.current as? android.app.Activity
    val appContext = LocalContext.current.applicationContext

    LaunchedEffect(Unit) {
        Startup.mark("home composed")
        runCatching { activity?.reportFullyDrawn() }
    }

    // Which recorded line explains the screen the user is on right now.
    val guideKey = when (val r = route) {
        is Route.Tabs -> when (tab) { 0 -> "library"; 1 -> "adhkar"; 2 -> "prayer"; else -> "adhkar" }
        is Route.Adhkar -> "adhkar"
        is Route.Iqama -> "prayer"
        is Route.Times -> "prayer"
        is Route.Athan -> "prayer"
        is Route.Reader -> "reader"
        is Route.Qibla -> "qibla"
        is Route.Tasbih -> "adhkar"
        is Route.Dua -> "dua"
        is Route.Settings -> "settings"
    }
    val guideContext = LocalContext.current
    LaunchedEffect(guideKey) { Voice.explain(guideContext, state.prefs, guideKey) }

    // مساحة الشريط العائم الحقيقية (ارتفاعه + حشوه + إنست النافي بار) + ١٦dp فاصل
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val barSpace = 65.dp + 18.dp + navInset + 16.dp
    Box(Modifier.fillMaxSize().background(NabdTheme.colors.bg)) {
        Column(Modifier.fillMaxSize().then(if (skyHome) Modifier else Modifier.statusBarsPadding())) {
            com.qafost.nabd.updates.UpdateBanner()
            Box(
                Modifier.weight(1f).fillMaxWidth().then(
                    if (route is Route.Tabs && tab != 0) Modifier.padding(bottom = barSpace) else Modifier,
                ),
            ) {
                when (val r = route) {
                    is Route.Tabs -> when (tab) {
                        0 -> LibraryScreen(
                            state,
                            onOpenReader = { route = Route.Reader(it) },
                            onOpenSettings = { route = Route.Settings },
                            startTab = 0,
                        )
                        1 -> AdhkarScreen(state, onOpenTasbih = { route = Route.Tasbih }, onBack = {})
                        2 -> com.qafost.nabd.screens.HomeTimes(
                            state,
                            onOpenQibla = { route = Route.Qibla },
                            onPlayAdhan = { state.prayer?.next()?.prayer?.key?.let { route = Route.Athan(it) } },
                            onEditIqama = { route = Route.Iqama },
                            onOpenSettings = { route = Route.Settings },
                        )
                        else -> TasbihScreen(state, onBack = {})
                    }
                    is Route.Times -> TimesScreen(state, onBack = { route = Route.Tabs }, onEditIqama = { route = Route.Iqama })
                    is Route.Iqama -> IqamaScreen(state, onBack = { route = Route.Times })
                    is Route.Athan -> AthanScreen(
                        state,
                        prayerKey = r.key,
                        onStopAdhan = {
                            com.qafost.nabd.notify.AdhanService.stop(appContext)
                            route = Route.Tabs
                        },
                        onOpenAdhkar = { route = Route.Adhkar },
                        onClose = { route = Route.Tabs },
                    )
                    is Route.Adhkar -> AdhkarScreen(state, onOpenTasbih = { route = Route.Tasbih }, onBack = { route = Route.Tabs })
                    is Route.Reader -> ReaderScreen(state, r.surah, onBack = { route = Route.Tabs })
                    is Route.Qibla -> QiblaScreen(state, onBack = { route = Route.Tabs })
                    is Route.Tasbih -> TasbihScreen(state, onBack = { route = Route.Tabs })
                    is Route.Dua -> DuaScreen(state, onBack = { route = Route.Tabs })
                    is Route.Settings -> SettingsScreen(state, onBack = { route = Route.Tabs }, onThemeMode = onThemeMode)
                }
            }
            if (route !is Route.Tabs) Box(Modifier.navigationBarsPadding())
        }
        // الشريط عائم فوق المحتوى: كبسولة واحدة، خمس محطات، بحد شعري ومن غير شادو.
        if (route is Route.Tabs) {
            Column(Modifier.align(Alignment.BottomCenter)) {
                if (moreOpen) {
                    com.qafost.nabd.screens.MoreSheet(
                        onPick = { key ->
                            moreOpen = false
                            route = when (key) {
                                "times" -> Route.Times
                                "dua" -> Route.Dua
                                "tasbih" -> Route.Tasbih
                                else -> Route.Settings
                            }
                        },
                    )
                }
                com.qafost.nabd.screens.CapsuleBar(
                    selected = tab,
                    onSelect = { i ->
                        if (i == 4) {
                            moreOpen = !moreOpen
                        } else {
                            route = Route.Tabs
                            tab = i
                            moreOpen = false
                        }
                    },
                )
            }
        }
        CelebrateOverlay()
        GuideBubble(
            prefs = state.prefs,
            screenKey = guideKey,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = if (route is Route.Tabs || route is Route.Qibla) barSpace + 4.dp else 20.dp),
        )
    }
    BackHandler(enabled = route !is Route.Tabs) { route = Route.Tabs }
}
