package com.qafost.nabd.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** طقم Silcons — Essential Line Icons: خط رفيع نضيف، نفس الستايل اللي في الصورة. */
enum class SilGlyph { Home, Book, List, Pin, More }

/**
 * أيقونة خط رفيع على شبكة ٢٤×٢٤، سمك ١٫٦ للخامل و٢ للنشط، نهايات وحواف مدورة.
 * الحركة على الأيقونة نفسها: بتنضغط لتحت الصباع وبيكبر التبويب النشط.
 */
@Composable
fun SilGlyphIcon(
    glyph: SilGlyph,
    tint: Color,
    size: Dp,
    active: Boolean = false,
    pressed: Boolean = false,
    scaleOverride: Float? = null,
) {
    val animated by animateFloatAsState(
        targetValue = when {
            pressed -> 0.82f
            active -> 1.06f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 900f, visibilityThreshold = 0.001f),
        label = "silScale",
    )
    val scale = scaleOverride ?: animated
    Canvas(
        Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        val s = this.size.minDimension / 24f
        val stroke = Stroke(
            width = (if (active) 2.0f else 1.6f) * s,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        fun p(block: Path.() -> Unit) = Path().apply(block)

        when (glyph) {
            SilGlyph.Home -> {
                drawPath(
                    p {
                        moveTo(3.3f * s, 10.6f * s)
                        lineTo(12f * s, 3.6f * s)
                        lineTo(20.7f * s, 10.6f * s)
                    },
                    tint, style = stroke,
                )
                drawPath(
                    p {
                        moveTo(5.7f * s, 8.7f * s)
                        lineTo(5.7f * s, 20.3f * s)
                        lineTo(18.3f * s, 20.3f * s)
                        lineTo(18.3f * s, 8.7f * s)
                    },
                    tint, style = stroke,
                )
            }

            SilGlyph.Book -> {
                drawPath(
                    p {
                        moveTo(12f * s, 6.9f * s)
                        cubicTo(9.6f * s, 5.4f * s, 6.4f * s, 5.3f * s, 3.8f * s, 6.5f * s)
                        lineTo(3.8f * s, 17.6f * s)
                        cubicTo(6.4f * s, 16.4f * s, 9.6f * s, 16.5f * s, 12f * s, 18.6f * s)
                    },
                    tint, style = stroke,
                )
                drawPath(
                    p {
                        moveTo(12f * s, 6.9f * s)
                        cubicTo(14.4f * s, 5.4f * s, 17.6f * s, 5.3f * s, 20.2f * s, 6.5f * s)
                        lineTo(20.2f * s, 17.6f * s)
                        cubicTo(17.6f * s, 16.4f * s, 14.4f * s, 16.5f * s, 12f * s, 18.6f * s)
                    },
                    tint, style = stroke,
                )
                drawLine(
                    tint,
                    Offset(12f * s, 6.9f * s),
                    Offset(12f * s, 18.6f * s),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round,
                )
            }

            SilGlyph.List -> {
                listOf(6.8f, 12f, 17.2f).forEach { y ->
                    drawLine(
                        tint,
                        Offset(3.8f * s, y * s),
                        Offset(20.2f * s, y * s),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round,
                    )
                }
            }

            SilGlyph.Pin -> {
                drawPath(
                    p {
                        moveTo(12f * s, 21.0f * s)
                        cubicTo(9.3f * s, 17.2f * s, 6.6f * s, 13.9f * s, 6.6f * s, 10.3f * s)
                        arcTo(
                            Rect(6.6f * s, 4.9f * s, 17.4f * s, 15.7f * s),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = 180f,
                            forceMoveTo = false,
                        )
                        cubicTo(17.4f * s, 13.9f * s, 14.7f * s, 17.2f * s, 12f * s, 21.0f * s)
                        close()
                    },
                    tint, style = stroke,
                )
                drawCircle(tint, radius = 2.2f * s, center = Offset(12f * s, 10.3f * s), style = stroke)
            }

            SilGlyph.More -> {
                listOf(5.8f, 12f, 18.2f).forEach { x ->
                    drawCircle(tint, radius = 1.55f * s, center = Offset(x * s, 12f * s))
                }
            }
        }
    }
}
