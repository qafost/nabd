package com.qafost.nabd.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.Plex

/** Three ways to float the tab bar over the sky, for محمد to pick from. */
enum class PillStyle { A, B, C }

private data class PillItem(val label: String, val icon: ImageVector?)

private val pillItems = listOf(
    PillItem("اليوم", Icons.Rounded.GraphicEq),
    PillItem("المصحف", Icons.Rounded.MenuBook),
    PillItem("الذكر", null),
)

/**
 * A floating glass pill: no bar behind it, no panel, no shadow — the sky runs underneath.
 * [style] decides how the current tab announces itself.
 */
@Composable
fun BottomPill(
    selected: Int,
    onSelect: (Int) -> Unit,
    style: PillStyle,
    modifier: Modifier = Modifier,
) {
    val glass = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.10f)),
    )
    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 18.dp)
            .widthIn(min = if (style == PillStyle.A) 250.dp else 210.dp)
            .height(if (style == PillStyle.A) 62.dp else 56.dp)
            .clip(RoundedCornerShape(50))
            .background(glass)
            .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        pillItems.forEachIndexed { i, item ->
            val on = i == selected
            when (style) {
                PillStyle.A -> PillA(item, on) { onSelect(i) }
                PillStyle.B -> PillB(item, on) { onSelect(i) }
                PillStyle.C -> PillC(item, on) { onSelect(i) }
            }
            if (i != pillItems.lastIndex) Spacer(Modifier.width(if (style == PillStyle.C) 26.dp else 6.dp))
        }
    }
}

/** A · icon with a small label under it; the current tab sits inside an accent capsule. */
@Composable
private fun PillA(item: PillItem, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (on) Pink.copy(alpha = 0.92f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = if (on) 16.dp else 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PillIcon(item, on, if (on) Color.White else Color.White.copy(alpha = 0.72f))
            Spacer(Modifier.height(2.dp))
            Text(
                item.label,
                color = if (on) Color.White else Color.White.copy(alpha = 0.62f),
                fontFamily = Plex,
                fontSize = 10.sp,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

/** B · the current tab shows icon and label together; the others are an icon alone. */
@Composable
private fun PillB(item: PillItem, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (on) Color.White.copy(alpha = 0.16f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = if (on) 16.dp else 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillIcon(item, on, if (on) Pink else Color.White.copy(alpha = 0.72f))
        if (on) {
            Spacer(Modifier.width(7.dp))
            Text(item.label, color = Pink, fontFamily = Plex, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** C · icons only; the current tab takes the accent colour with a dot under it. */
@Composable
private fun PillC(item: PillItem, on: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.clickable { onClick() }.padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PillIcon(item, on, if (on) Pink else Color.White.copy(alpha = 0.70f))
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (on) Pink else Color.Transparent),
        )
    }
}

@Composable
private fun PillIcon(item: PillItem, on: Boolean, tint: Color) {
    if (item.icon != null) {
        Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(21.dp))
    } else {
        BeadsPill(tint, Modifier.size(21.dp))
    }
}

/** The prayer-bead ring, drawn small enough to sit in the pill. */
@Composable
internal fun BeadsPill(tint: Color, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val centre = Offset(size.width / 2f, size.height / 2f)
        val ring = r * 0.74f
        val dot = r * 0.17f
        for (i in 0 until 10) {
            val a = (Math.PI * 2 * i / 10.0) - Math.PI / 2
            drawCircle(
                color = tint,
                radius = dot,
                center = Offset(centre.x + (ring * Math.cos(a)).toFloat(), centre.y + (ring * Math.sin(a)).toFloat()),
            )
        }
    }
}
