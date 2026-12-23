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
 * The opening plays the designer's own video (res/raw/splash.mp4: 1080x2340, 30fps, 150 frames,
 * 5s) on a surface at its natural speed, centre-cropped so nothing is distorted or letterboxed.
 * Behind it sits the video's own first frame as a gradient, so there is no flash before the first
 * frame is drawn. Frame 125 is the first frame the white covers the whole screen; the player is
 * frozen there so the video's own tail never shows through while the real home fades in on top.
 */
/** Frame 125 of the brand video (150 frames, 30fps): the first frame fully covered in white. */
internal const val CUT_MS = 4167L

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
        // CUT_MS is the single variable for the cut: frame 125 of 150 at 30fps (4167ms) is the first
        // frame the gold covers the whole screen. Replace this number when a new video arrives.
        val cutMs = CUT_MS
        val started = System.currentTimeMillis()
        while (player.currentPosition < cutMs) {
            // Never let a decoder that refuses the file hold the app on the splash forever.
            if (player.playerError != null || System.currentTimeMillis() - started > 6500) break
            delay(8)
        }
        // Freeze on the covering frame: the rest of the video fades to dark and would show through
        // the home while it fades in.
        runCatching { player.pause() }
        onCovered()
        delay(320)
        onDone()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFE5285), Color(0xFFFD2F78), Color(0xFFBF37D7)),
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
