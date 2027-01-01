package com.qafost.nabd.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.sin

/** The Nabd mark: an audio wave leaving a pink square. */
@Composable
fun WaveMark(modifier: Modifier = Modifier, bar: Color = NabdTheme.colors.text, dot: Color = Pink) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bars = listOf(0.42f, 0.62f, 0.30f, 0.52f)
        val gap = w * 0.06f
        val barW = (w - gap * 5) / 4.6f
        var x = gap
        bars.forEach { frac ->
            val bh = h * 0.55f * frac * 1.9f
            drawRoundRect(
                color = bar,
                topLeft = Offset(x, h - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
            x += barW + gap
        }
        drawRoundRect(
            color = dot,
            topLeft = Offset(w * 0.33f, 0f),
            size = Size(barW * 0.85f, barW * 0.85f),
            cornerRadius = CornerRadius(barW * 0.25f, barW * 0.25f),
        )
    }
}

/** Waveform bars: the played part is pink, the rest is dim. */
@Composable
fun WaveBars(progress: Float, modifier: Modifier = Modifier, bars: Int = 30) {
    val c = NabdTheme.colors
    Canvas(modifier = modifier) {
        val gap = size.width * 0.012f
        val barW = (size.width - gap * (bars - 1)) / bars
        val heights = FloatArray(bars) { i ->
            val base = 0.35f + 0.55f * abs(sin(i * 1.7f)) * (0.6f + 0.4f * abs(sin(i * 0.31f)))
            base.coerceIn(0.18f, 1f)
        }
        heights.forEachIndexed { i, frac ->
            val played = (i + 0.5f) / bars <= progress
            val bh = size.height * frac
            drawRoundRect(
                color = if (played) Pink else c.line,
                topLeft = Offset(i * (barW + gap), size.height - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

@Composable
fun Mono(text: String, color: Color = NabdTheme.colors.dim, size: Int = 11, weight: FontWeight = FontWeight.Normal) {
    Text(text = text, color = color, fontFamily = Mono, fontSize = size.sp, fontWeight = weight)
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        color = NabdTheme.colors.dim,
        fontFamily = Mono,
        fontSize = 10.sp,
        letterSpacing = 1.6.sp,
    )
}

@Composable
fun NabdCard(modifier: Modifier = Modifier, border: Color? = null, content: @Composable () -> Unit) {
    val c = NabdTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(c.card)
            .border(1.dp, border ?: c.line, RoundedCornerShape(22.dp)),
    ) { content() }
}

@Composable
fun TopBar(
    title: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = NabdTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (title != null) {
            Column(horizontalAlignment = Alignment.End) {
                Text(title, color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = Kufi)
                if (subtitle != null) {
                    Text(subtitle, color = c.dim, fontSize = 11.sp, fontFamily = Kufi)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        actions()
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = c.text,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
fun BottomBar(selected: Int, onSelect: (Int) -> Unit) {
    val c = NabdTheme.colors
    // Three tabs, right to left: اليوم · المصحف · الذكر
    val items = listOf(
        "اليوم" to Icons.Rounded.GraphicEq,
        "المصحف" to Icons.Rounded.MenuBook,
        "الذكر" to null,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .height(58.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(c.card.copy(alpha = 0.9f))
            .border(1.dp, c.line, RoundedCornerShape(26.dp)),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { i, (label, icon) ->
            val on = i == selected
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().clickable { onSelect(i) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (on) Pink else c.dim,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    // سبحة: حلقة خرز، بدل الدايرة الفاضية
                    BeadsGlyph(tint = if (on) Pink else c.dim, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = label,
                    color = if (on) Pink else c.dim,
                    fontFamily = com.qafost.nabd.ui.Plex,
                    fontSize = 11.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

/** A ring of prayer beads, for the الذكر tab. */
@Composable
fun BeadsGlyph(tint: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val r = size.minDimension / 2f
        val centre = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        val ring = r * 0.74f
        val dot = r * 0.17f
        for (i in 0 until 10) {
            val a = (Math.PI * 2 * i / 10.0) - Math.PI / 2
            drawCircle(
                color = tint,
                radius = dot,
                center = androidx.compose.ui.geometry.Offset(
                    centre.x + (ring * kotlin.math.cos(a)).toFloat(),
                    centre.y + (ring * kotlin.math.sin(a)).toFloat(),
                ),
            )
        }
        drawCircle(color = tint, radius = dot * 1.15f, center = centre)
    }
}

@Composable
fun PillTab(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = NabdTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Color.Transparent else c.card)
            .border(1.dp, if (selected) Pink else c.line, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 9.dp),
    ) {
        Text(
            text = text,
            color = if (selected) Pink else c.dim,
            fontSize = 13.sp,
            fontFamily = Kufi,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
fun RoundIconButton(icon: ImageVector, size: Dp = 40.dp, tint: Color? = null, onClick: () -> Unit) {
    val c = NabdTheme.colors
    Box(
        modifier = Modifier.size(size).clip(CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint ?: c.text, modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
fun Divider(modifier: Modifier = Modifier, color: Color = NabdTheme.colors.line) {
    Box(modifier = modifier.fillMaxWidth().height(1.dp).background(color))
}

/**
 * لوجو «نبض» الحالي: خط الموجة اللي في أيقونة التطبيق والسبلاش — مش الأعمدة القديمة.
 * نفس المسار بالظبط اللي في السبلاش، عشان العلامة تبقى واحدة في كل حتة.
 */
@Composable
fun PulseMark(modifier: Modifier = Modifier, tint: Color = Color.White, strokeScale: Float = 1f) {
    androidx.compose.foundation.Canvas(modifier) {
        val unit = size.minDimension / 108f
        fun x(v: Float) = size.width / 2f + (v - 54f) * unit
        fun y(v: Float) = size.height / 2f + (v - 54f) * unit
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(x(33.84f), y(58.56f))
            cubicTo(x(43.08f), y(58.56f), x(45.60f), y(44.28f), x(54.00f), y(44.28f))
            cubicTo(x(62.40f), y(44.28f), x(64.92f), y(63.60f), x(74.16f), y(63.60f))
        }
        drawPath(
            path = p,
            color = tint,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 7f * unit * strokeScale,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round,
            ),
        )
    }
}
