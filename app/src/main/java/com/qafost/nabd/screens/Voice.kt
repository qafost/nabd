package com.qafost.nabd.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.data.Prefs
import com.qafost.nabd.player.Voice
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Pink
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.luminance
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieAnimation
import androidx.compose.animation.Crossfade

/** Where the companion is: the recorded voice drives talk, a tap drives point, a win drives celebrate. */
object BlobState {
    var celebrate by mutableStateOf(false)
}

/**
 * The companion, drawn in Compose until the 60fps Lottie files land: an irregular, softly moving
 * blob that reacts to the recorded voice (talk) and to a tap (point).
 */
@Composable
fun Blob(
    size: Dp = 64.dp,
    state: String = "idle",
    dark: Boolean = true,
    modifier: Modifier = Modifier,
    onFinished: () -> Unit = {},
) {
    // 120ms cross-fade on the same canvas, so switching state never cuts.
    Crossfade(targetState = state, animationSpec = tween(120), label = "blob") { current ->
        BlobAnimation(size = size, state = current, dark = dark, onFinished = onFinished)
    }
}

@Composable
private fun BlobAnimation(size: Dp, state: String, dark: Boolean, onFinished: () -> Unit) {
    val asset = "blob/" + state + (if (dark) "-dark" else "") + ".json"
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset(asset))
    val oneShot = state == "point" || state == "celebrate"
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = if (oneShot) 1 else LottieConstants.IterateForever,
    )
    LaunchedEffect(state, progress) {
        if (oneShot && composition != null && progress >= 1f) onFinished()
    }
    if (composition == null) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Pink, Color(0xFFB03BF0)))),
        )
    } else {
        LottieAnimation(
            composition = composition,
            progress = { progress },
            modifier = Modifier.size(size),
        )
    }
}
/** Shown for three seconds after the user finishes a wird, a prayer or a tasbih target. */
@Composable
fun CelebrateOverlay() {
    if (!BlobState.celebrate) return
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Blob(
            size = 160.dp,
            state = "celebrate",
            dark = NabdTheme.colors.bg.luminance() < 0.5f,
            onFinished = { BlobState.celebrate = false },
        )
    }
}

/**
 * First run: the blob, one line, and one button with a shadow. Tapping it plays the recorded
 * question and reveals the two small choices underneath — nothing speaks before that tap.
 */
@Composable
fun VoiceAskScreen(prefs: Prefs, onDone: (String) -> Unit) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    var started by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Blob(
                size = 96.dp,
                state = if (Voice.speaking) "talk" else "idle",
                dark = c.bg.luminance() < 0.5f,
            )
            Spacer(Modifier.height(26.dp))
            Text(
                "أنا نبض، هرافقك في التطبيق وأشرحلك كل حاجة.",
                color = c.text,
                fontFamily = Kufi,
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(30.dp))

            Box(
                Modifier
                    .shadow(18.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(Pink)
                    .clickable {
                        if (!started) {
                            Voice.play(context, "f1")
                            started = true
                        } else {
                            prefs.voiceGender = "female"
                            prefs.voiceAsked = true
                            Voice.play(context, "f2")
                            onDone("female")
                        }
                    }
                    .padding(horizontal = 40.dp, vertical = 16.dp),
            ) {
                Text(
                    "يلا نبدأ",
                    color = Color(0xFF08080A),
                    fontFamily = Kufi,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                )
            }

            if (started) {
                Spacer(Modifier.height(22.dp))
                Text("أكمّل بصوت مين؟", color = c.dim, fontFamily = Kufi, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallChoice("ست") {
                        prefs.voiceGender = "female"
                        prefs.voiceAsked = true
                        Voice.play(context, "f2")
                        onDone("female")
                    }
                    SmallChoice("راجل") {
                        prefs.voiceGender = "male"
                        prefs.voiceAsked = true
                        Voice.play(context, "m2")
                        onDone("male")
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                "من غير صوت",
                color = c.dim,
                fontFamily = Kufi,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        Voice.stop()
                        prefs.voiceOn = false
                        prefs.voiceGender = "off"
                        prefs.voiceAsked = true
                        onDone("off")
                    }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun SmallChoice(text: String, onClick: () -> Unit) {
    val c = NabdTheme.colors
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(c.card)
            .border(1.dp, c.line, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 11.dp),
    ) {
        Text(text, color = c.text, fontFamily = Kufi, fontSize = 14.sp)
    }
}

/**
 * The floating companion that follows the user between screens: it explains the screen it sits on,
 * can be dragged, and fades away on its own after a while.
 */
@Composable
fun GuideBubble(prefs: Prefs, screenKey: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    var visible by remember { mutableStateOf(false) }
    var pointing by remember { mutableStateOf(false) }

    LaunchedEffect(screenKey, prefs.voiceOn, prefs.voiceGender) {
        visible = prefs.voiceOn && prefs.voiceGender != "off"
        if (visible) {
            delay(9000)
            visible = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.7f),
        exit = fadeOut() + scaleOut(targetScale = 0.7f),
        modifier = modifier,
    ) {
        Box(
            Modifier
                .offset { IntOffset(offsetX.toInt(), offsetY.toInt()) }
                .size(64.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        offsetX += drag.x
                        offsetY += drag.y
                    }
                }
                .clickable {
                    pointing = true
                    Voice.explain(context, prefs, screenKey, force = true)
                },
            contentAlignment = Alignment.Center,
        ) {
            val dark = NabdTheme.colors.bg.luminance() < 0.5f
            val state = when {
                Voice.speaking -> "talk"
                pointing -> "point"
                else -> "idle"
            }

            Box(Modifier.size(64.dp).shadow(16.dp, CircleShape)) {
                Blob(
                    size = 64.dp,
                    state = state,
                    dark = dark,
                    onFinished = { pointing = false },
                )
            }
        }
    }
}
