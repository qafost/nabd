package com.qafost.nabd.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.data.Prefs
import com.qafost.nabd.player.Voice
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.WaveMark

/**
 * First run: the app asks, in a recorded voice, whether it should talk with a man's or a woman's
 * voice. No audio starts on its own — the user taps «اسمع السؤال» first, then each option plays its
 * own sample, so the app never speaks in a public place without a tap.
 */
@Composable
fun VoiceAskScreen(prefs: Prefs, onDone: (String) -> Unit) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    var heard by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf(if (prefs.voiceGender == "off") "female" else prefs.voiceGender) }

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
            WaveMark(bar = c.text, dot = Pink)
            Spacer(Modifier.height(22.dp))
            Text(
                "نبض بيتكلم معاك",
                color = c.text,
                fontFamily = Kufi,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "تحب أكمل معاك بصوت راجل، ولا بصوت ست؟",
                color = c.dim,
                fontFamily = Kufi,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))

            if (!heard) {
                Choice("اسمع السؤال", selected = false) {
                    Voice.play(context, "f1")
                    heard = true
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Choice("صوت ست", selected = pick == "female") {
                        pick = "female"
                        Voice.play(context, "f1")
                    }
                    Choice("صوت راجل", selected = pick == "male") {
                        pick = "male"
                        Voice.play(context, "m1")
                    }
                }
                Spacer(Modifier.height(18.dp))
                Choice("يلا نبدأ", selected = true) {
                    prefs.voiceGender = pick
                    prefs.voiceAsked = true
                    Voice.play(context, if (pick == "male") "m2" else "f2")
                    onDone(pick)
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "من غير صوت",
                color = c.dim,
                fontFamily = Kufi,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        Voice.stop()
                        prefs.voiceGender = "off"
                        prefs.voiceAsked = true
                        onDone("off")
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun Choice(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = NabdTheme.colors
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Pink else c.card)
            .border(1.dp, if (selected) Pink else c.line, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 22.dp, vertical = 13.dp),
    ) {
        Text(
            text,
            color = if (selected) Color(0xFF08080A) else c.text,
            fontFamily = Kufi,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
        )
    }
}

private data class TourStep(val title: String, val body: String)

/**
 * The three spoken steps. Each step plays its own recorded line (f3/f4/f5 or m3/m4/m5) when it
 * appears; with the voice off the same steps run on text alone.
 */
@Composable
fun TourOverlay(prefs: Prefs, onFinish: () -> Unit) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    val steps = remember {
        listOf(
            TourStep(
                "المواقيت",
                "المواقيت محسوبة لمكانك بطريقة الهيئة المصرية العامة للمساحة، وبتتحدّث لوحدها. تقدر تفتح القبلة من هنا.",
            ),
            TourStep(
                "القرآن والأذكار",
                "اقرأ وردك بالخط العثماني، واسمع لأي قارئ، والأذكار كلها بعدّاداتها في تبويب واحد.",
            ),
            TourStep(
                "الأذان والإعدادات",
                "تظبط الأذان لأي صلاة لوحدها، صوت التطبيق، ولون التطبيق — كل حاجة بتتحفظ في نفس اللحظة.",
            ),
        )
    }
    var index by remember { mutableStateOf(0) }

    LaunchedEffect(index) {
        if (Voice.isOn(prefs.voiceGender)) {
            Voice.play(context, Voice.stepFile(prefs.voiceGender, index + 1))
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xE608080A))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(c.card)
                .border(1.dp, c.line, RoundedCornerShape(24.dp))
                .padding(22.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                steps.indices.forEach { i ->
                    Box(
                        Modifier
                            .height(4.dp)
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (i <= index) Pink else c.line),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                steps[index].title,
                color = c.text,
                fontFamily = Kufi,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(steps[index].body, color = c.dim, fontFamily = Kufi, fontSize = 14.sp, lineHeight = 22.sp)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Pink)
                        .clickable {
                            if (index < steps.lastIndex) {
                                index += 1
                            } else {
                                Voice.stop()
                                prefs.tourDone = true
                                onFinish()
                            }
                        }
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Text(
                        if (index < steps.lastIndex) "التالي" else "يلا نبدأ",
                        color = Color(0xFF08080A),
                        fontFamily = Kufi,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                    )
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, c.line, RoundedCornerShape(50))
                        .clickable {
                            Voice.stop()
                            prefs.tourDone = true
                            onFinish()
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text("تخطّي", color = c.dim, fontFamily = Kufi, fontSize = 14.sp)
                }
            }
        }
    }
}
