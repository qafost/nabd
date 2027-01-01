package com.qafost.nabd.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.qafost.nabd.R
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.ui.Plex
import com.qafost.nabd.ui.Rule
import com.qafost.nabd.ui.Tok

/** The five stops of the v3 bar, in the order the approved design puts them. */
internal val Bar3Items = listOf<Triple<String, androidx.compose.ui.graphics.vector.ImageVector?, Int>>(
    Triple("القرآن", Icons.Rounded.MenuBook, 0),
    Triple("الأذكار", Icons.Rounded.FormatListBulleted, 1),
    Triple("المواقيت", Icons.Rounded.Schedule, 2),
    // مفيش أيقونة سبحة في Material، فبنستخدم الخرز اللي التطبيق بيرسمه — بيقرا سبحة على طول
    Triple("التسبيح", null, 3),
    Triple("المزيد", Icons.Rounded.GridView, 4),
)

/**
 * شريط v2 المعتمد: حوض زجاجي (blur حقيقي من Haze) بحواف مستديرة، خمس خانات بأيقونات Phosphor
 * رفيعة وأسماؤها تحتها، والمواقيت في النص جوه دايرة بلون التطبيق. مفيش أي ظل.
 */
@Composable
fun CapsuleBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    offset: Float = 0f,
    hazeState: dev.chrisbanes.haze.HazeState? = null,
    modifier: Modifier = Modifier,
) {
    val t = Tok
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shape = RoundedCornerShape(18.dp)
    // الشريط بيتبع الوضع: أسود في الدارك، أبيض في الفاتح — مش مكوّن فاتح واقع في صفحة سودة
    val darkBar = t.bg == Color(0xFF000000)
    val barFill = if (darkBar) t.bar.copy(alpha = 0.96f) else Color(0xF2FFFFFF)
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp)
            .padding(bottom = inset + 10.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(shape)
                .then(
                    if (hazeState != null) {
                        // زجاج حقيقي: Haze بيعمل backdrop blur للمحتوى اللي تحت الشريط
                        Modifier.hazeChild(
                            hazeState,
                            HazeStyle(
                                backgroundColor = if (darkBar) Color(0x1FFFFFFF) else Color(0x33E9F4ED),
                                tint = HazeTint(if (darkBar) Color(0xE0121215) else Color(0xB8FFFFFF)),
                                blurRadius = 24.dp,
                                noiseFactor = 0.05f,
                            ),
                        )
                    } else {
                        Modifier.background(barFill)
                    },
                )
                .border(1.dp, if (darkBar) t.barBorder else t.accent.copy(alpha = 0.13f), shape),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            // تتبّع مستمر: الشدة بتتحرك مع صباع السحب، مش بتقفز بعد ما الصفحة تستقر
            val fSel = (selected + offset).coerceIn(0f, (Bar4Items.size - 1).toFloat())
            Bar4Items.forEach { item ->
                val w = (1f - kotlin.math.abs(item.index - fSel)).coerceIn(0f, 1f)
                val on = w > 0.5f
                Column(
                    Modifier.weight(1f).clickable { onSelect(item.index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // مساحة ثابتة لكل أيقونة: عشان كل الأسماء تقعد على نفس الخط
                    Box(Modifier.height(38.dp), contentAlignment = Alignment.Center) {
                        if (item.centre) {
                            Box(
                                Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).background(t.accent.copy(alpha = w)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(item.icon),
                                    contentDescription = null,
                                    tint = androidx.compose.ui.graphics.lerp(
                                        t.accent.copy(alpha = 0.75f),
                                        if (darkBar) t.onAccent else Color.White,
                                        w,
                                    ),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        } else {
                            Icon(
                                painterResource(item.icon),
                                contentDescription = null,
                                tint = t.accent.copy(alpha = 0.5f + 0.5f * w),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        item.label,
                        color = t.accent.copy(alpha = 0.45f + 0.55f * w),
                        fontFamily = Plex,
                        fontSize = 9.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/** خانات الشريط الخمس: أيقونات Phosphor (regular) بمساراتها الأصلية كـvector drawables. */
internal data class Bar4Item(val label: String, val icon: Int, val index: Int, val centre: Boolean = false)

internal val Bar4Items = listOf(
    Bar4Item("القرآن", R.drawable.ic_ph_book, 0),
    Bar4Item("الأذكار", R.drawable.ic_ph_pray, 1),
    Bar4Item("المواقيت", R.drawable.ic_ph_clock, 2, centre = true),
    Bar4Item("التسبيح", R.drawable.ic_ph_tap, 3),
    Bar4Item("المزيد", R.drawable.ic_ph_more, 4),
)

/**
 * لوحة «المزيد» بشكل v3: كارت واحد فوق الشريط، سطور بخط شعري وأيقونات حديثة،
 * وفيها «الإعدادات» — كانت ناقصة خالص قبل كده.
 */
@Composable
fun MoreSheet(onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    val t = Tok
    val items = listOf(
        Triple("times", "المواقيت", Icons.Rounded.Schedule),
        Triple("dua", "الأدعية", Icons.Rounded.FavoriteBorder),
        Triple("tasbih", "السبحة", Icons.Rounded.RadioButtonUnchecked),
        Triple("settings", "الإعدادات", Icons.Rounded.Settings),
    )
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(t.bar)
            .border(1.dp, t.line, RoundedCornerShape(22.dp)),
    ) {
        items.forEachIndexed { i, (key, label, icon) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onPick(key) }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, tint = t.dim, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(14.dp))
                Text(label, color = t.fg, fontFamily = Plex, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Icon(
                    Icons.Rounded.ChevronLeft,
                    contentDescription = null, tint = t.dim2, modifier = Modifier.size(17.dp),
                )
            }
            if (i != items.lastIndex) Rule(Modifier.padding(horizontal = 18.dp))
        }
    }
}
