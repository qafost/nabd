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
 * The opening plays the designer's own video (res/raw/splash.mp4: 1080x2340, 30fps, 50 frames,
 * 1.6667s) on a surface at its natural speed, centre-cropped so nothing is distorted or letterboxed.
 * Behind it sits the video's own first frame as a gradient, so there is no flash before the first
 * frame is drawn. When the circle has covered the screen the real home takes over underneath.
 */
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
        // Frame 37-38 of 50 is where the circle has fully covered the screen (~1.24s at 30fps).
        val cutMs = 1230L
        while (player.currentPosition < cutMs) {
            delay(16)
        }
        onCovered()
        delay(320)
        onDone()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFC5282), Color(0xFFFC3078), Color(0xFFBF37D5)),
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
