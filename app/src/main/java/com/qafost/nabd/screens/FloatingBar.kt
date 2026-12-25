package com.qafost.nabd.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.R
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.Plex

private val floatingTabs = listOf(
    "اليوم" to R.drawable.ic_mosque_moon,
    "المصحف" to R.drawable.ic_book_quran,
    "الذكر" to R.drawable.ic_praying_hands,
    "القبلة" to R.drawable.ic_gps_navigation,
    "المزيد" to R.drawable.ic_apps_add,
)

/**
 * شريط عام عائم: بعيد عن الحواف، بحواف مدورة، وخلفيته درجة بلون السما أغمق شوية
 * وبوردر رفيع — مش شفاف ومش بانل غامق. العناصر موزّعة بمسافات متساوية.
 * الحركة على الأيقونة نفسها: بتنضغط لتحت الصباع وبيكبر التبويب النشط.
 */
@Composable
fun FloatingBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    tint: Color = Color(0xFF133A61),
    modifier: Modifier = Modifier,
    demoScale: Float? = null,
) {
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp)
            .padding(bottom = inset + 12.dp),
    ) {
        // ظل ناعم جداً يوحي إن الشريط عائم
        Canvas(Modifier.matchParentSize()) {
            val grow = 1.8.dp.toPx()
            for (i in 6 downTo 1) {
                val g = grow * i
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.035f),
                    topLeft = Offset(-g, -g + 2.dp.toPx()),
                    size = Size(size.width + g * 2, size.height + g * 2),
                    cornerRadius = CornerRadius(size.height / 2f + g),
                )
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(
                    Brush.verticalGradient(
                        0f to tint.copy(alpha = 0.90f),
                        1f to tint.copy(alpha = 0.97f),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(36.dp)),
        ) {
            Row(
                Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                floatingTabs.forEachIndexed { i, (label, res) ->
                    val on = i == selected
                    val source = remember { MutableInteractionSource() }
                    val pressed by source.collectIsPressedAsState()
                    val color by animateColorAsState(
                        targetValue = if (on) Pink else Color.White.copy(alpha = 0.80f),
                        animationSpec = tween(durationMillis = 200),
                        label = "tabTint",
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(interactionSource = source, indication = null) { onSelect(i) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        UIcon(
                            res,
                            color,
                            24.dp,
                            active = on,
                            pressed = pressed,
                            scaleOverride = if (on) demoScale else null,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            label,
                            color = color,
                            fontFamily = Plex,
                            fontSize = 10.sp,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}

/**
 * لوحة «المزيد» اللي بتطلع فوق الشريط: مختصرات للشاشات اللي مش في الشريط.
 * نفس لون وخامة الشريط عشان تبان جزء منه.
 */
@Composable
fun MorePanel(
    onPick: (String) -> Unit,
    tint: Color = Color(0xFF133A61),
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        "الأوقات" to "times",
        "الأدعية" to "dua",
        "السبحة" to "tasbih",
        "الإعدادات" to "settings",
    )
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp)
            .padding(bottom = 8.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                // معتمة بالكامل: القائمة بتتقري، مش بتتشاف منها أوقات الصلاة اللي وراها
                .background(
                    Brush.verticalGradient(
                        0f to Color(tint.red, tint.green, tint.blue, 1f),
                        1f to Color(tint.red * 0.82f, tint.green * 0.82f, tint.blue * 0.82f, 1f),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                .padding(vertical = 4.dp),
        ) {
            items.forEachIndexed { i, (label, key) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onPick(key) }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        label,
                        color = Color.White.copy(alpha = 0.92f),
                        fontFamily = Plex,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.weight(1f))
                }
                if (i != items.lastIndex) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.08f)),
                    )
                }
            }
        }
    }
}
