package com.qafost.nabd

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

/**
 * سبلاش الهوية: **الفيديو الأصلي نفسه** (res/raw/splash.mp4 — 1080×2340، 30fps، 79 فريم، 2.63s)
 * بيتشغّل على سيرفس بمقاسه الطبيعي، center-crop، من غير أي إعادة رسم للموجة أو الدايرة.
 * وراه نفس تدرّج أول فريم، فمفيش ومضة سودا قبل ما الفيديو يبدأ.
 * الفيديو بينتهي بأبيض كامل؛ بنقف عند 2.60s (قبل الآخر بشويّة) والرئيسية بتظهر فوقه.
 */
/** 2.60s = الفريم 78 من 79 (30fps): آخر لحظة قبل نهاية الفيديو، والشاشة بيضا بالكامل. */
internal const val CUT_MS = 2600L

@Composable
internal fun SplashVideo(onCovered: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(RawResourceDataSource.buildRawResourceUri(R.raw.splash)))
            repeatMode = ExoPlayer.REPEAT_MODE_OFF
            volume = 0f
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(Unit) { onDispose { runCatching { player.release() } } }

    LaunchedEffect(Unit) {
        val started = System.currentTimeMillis()
        while (player.currentPosition < CUT_MS) {
            // لو الديكودر رفض الملف أو اتأخر، منعلّقش المستخدم على السبلاش
            if (player.playerError != null || System.currentTimeMillis() - started > 3600) break
            delay(8)
        }
        runCatching { player.pause() }
        onCovered()
        delay(30)
        onDone()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                // أول فريم من الفيديو نفسه، مقاس بالبكسل
                Brush.verticalGradient(
                    listOf(Color(0xFF2DB86E), Color(0xFF1F9859), Color(0xFF0A5631)),
                ),
            ),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
                    setShutterBackgroundColor(AndroidColor.TRANSPARENT)
                    this.player = player
                }
            },
        )
    }
}
