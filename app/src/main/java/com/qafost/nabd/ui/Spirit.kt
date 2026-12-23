package com.qafost.nabd.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

/**
 * The backdrop of the first screen: a deep two-tone gradient, a soft pink glow behind the prayer
 * counter, a faint eight-point lattice (geometry, not imagery), and on top of all of it a
 * translucent pink veil — the «طبقة بنك شفافة» the design asks for, so the background never reads
 * as a flat colour underneath.
 */
@Composable
fun SpiritBackground(dark: Boolean, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val top = if (dark) Color(0xFF1A0A18) else Color(0xFFF0E2E8)
    val middle = if (dark) Color(0xFF12060F) else Color(0xFFEADCE2)
    val bottom = if (dark) Color(0xFF160A16) else Color(0xFFE4D4DC)
    val glow = if (dark) Color(0xFFFF2D78).copy(alpha = 0.16f) else Color(0xFF8E0E3E).copy(alpha = 0.08f)
    val lattice = if (dark) Color.White.copy(alpha = 0.05f) else Color(0xFF8E0E3E).copy(alpha = 0.035f)
    val veilTop = if (dark) Color(0xFFFF2D78).copy(alpha = 0.05f) else Color(0xFF8E0E3E).copy(alpha = 0.05f)
    val veilBottom = Color.Transparent

    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(top, middle, bottom)))
            drawRect(
                Brush.radialGradient(
                    colors = listOf(glow, Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.14f),
                    radius = size.width * 0.95f,
                ),
            )
            lattice(lattice)
            drawRect(
                Brush.verticalGradient(
                    0f to veilTop,
                    0.42f to Color.Transparent,
                    1f to veilBottom,
                ),
            )
        }
        content()
    }
}

/** A faint eight-point star lattice: two squares per cell, one rotated, drawn as hair lines. */
private fun DrawScope.lattice(color: Color) {
    val cell = 132.dp.toPx()
    val stroke = 0.7.dp.toPx()
    var y = -cell
    while (y < size.height + cell) {
        var x = -cell
        while (x < size.width + cell) {
            val half = cell / 2f
            val cx = x + half
            val cy = y + half
            // axis-aligned square
            drawLine(color, Offset(cx - half, cy - half), Offset(cx + half, cy - half), stroke)
            drawLine(color, Offset(cx + half, cy - half), Offset(cx + half, cy + half), stroke)
            drawLine(color, Offset(cx + half, cy + half), Offset(cx - half, cy + half), stroke)
            drawLine(color, Offset(cx - half, cy + half), Offset(cx - half, cy - half), stroke)
            // diamond through the same centre
            drawLine(color, Offset(cx, cy - half), Offset(cx + half, cy), stroke)
            drawLine(color, Offset(cx + half, cy), Offset(cx, cy + half), stroke)
            drawLine(color, Offset(cx, cy + half), Offset(cx - half, cy), stroke)
            drawLine(color, Offset(cx - half, cy), Offset(cx, cy - half), stroke)
            x += cell
        }
        y += cell
    }
    // keep the compiler honest about unused imports
    if (size == Size.Zero) return
}
