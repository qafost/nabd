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
 * The floating capsule of the v3 design: one pill, hairline border, no shadow, five line icons
 * with their labels underneath. It floats above the content, it is not a docked panel.
 */
@Composable
fun CapsuleBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val t = Tok
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp)
            .padding(bottom = inset + 18.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(65.dp)
                .clip(RoundedCornerShape(33.dp))
                .background(t.bar)
                .border(1.dp, t.barBorder, RoundedCornerShape(33.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Bar3Items.forEach { (label, glyph, index) ->
                val on = selected == index
                Column(
                    Modifier
                        .weight(1f)
                        .clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (glyph == null) {
                        com.qafost.nabd.ui.BeadsGlyph(
                            tint = if (on) t.accent else t.dim,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(glyph, contentDescription = null, tint = if (on) t.accent else t.dim, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        label,
                        color = if (on) t.accent else t.dim,
                        fontFamily = Plex,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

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
