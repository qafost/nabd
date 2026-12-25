package com.qafost.nabd.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** طقم أيقونات خط رفيع، مرسوم على شبكة ٢٤×٢٤ بحواف ونهايات مدورة. */
enum class Glyph { Home, Book, List, Compass, More }

/**
 * أيقونة خطية رفيعة (سمك ١٫٦ للخامل و٢ للتبويب النشط) بحواف مدورة،
 * بتترسم بالكود عشان تفضل نفس الستايل في كل الأحجام.
 */
@Composable
fun LineGlyph(glyph: Glyph, tint: Color, size: Dp, active: Boolean = false) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val stroke = Stroke(
            width = (if (active) 2.0f else 1.6f) * s,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        fun path(block: Path.() -> Unit) = Path().apply(block)

        when (glyph) {
            Glyph.Home -> {
                // البيت: سطح مدبب من فوق وجسم مفتوح
                drawPath(
                    path {
                        moveTo(3.4f * s, 10.9f * s)
                        lineTo(12f * s, 3.6f * s)
                        lineTo(20.6f * s, 10.9f * s)
                    },
                    tint, style = stroke,
                )
                drawPath(
                    path {
                        moveTo(5.7f * s, 8.95f * s)
                        lineTo(5.7f * s, 20.3f * s)
                        lineTo(18.3f * s, 20.3f * s)
                        lineTo(18.3f * s, 8.95f * s)
                    },
                    tint, style = stroke,
                )
            }

            Glyph.Book -> {
                // المصحف: صفحتين مفتوحتين على كعب في النص
                drawPath(
                    path {
                        moveTo(12f * s, 7.4f * s)
                        cubicTo(9.6f * s, 5.8f * s, 6.4f * s, 5.6f * s, 3.6f * s, 6.8f * s)
                        lineTo(3.6f * s, 18.2f * s)
                        cubicTo(6.4f * s, 17.0f * s, 9.6f * s, 17.2f * s, 12f * s, 19.4f * s)
                    },
                    tint, style = stroke,
                )
                drawPath(
                    path {
                        moveTo(12f * s, 7.4f * s)
                        cubicTo(14.4f * s, 5.8f * s, 17.6f * s, 5.6f * s, 20.4f * s, 6.8f * s)
                        lineTo(20.4f * s, 18.2f * s)
                        cubicTo(17.6f * s, 17.0f * s, 14.4f * s, 17.2f * s, 12f * s, 19.4f * s)
                    },
                    tint, style = stroke,
                )
                drawLine(
                    tint,
                    Offset(12f * s, 7.4f * s),
                    Offset(12f * s, 19.4f * s),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round,
                )
            }

            Glyph.List -> {
                // الذكر: ثلاث شرط
                listOf(6.6f, 12f, 17.4f).forEach { y ->
                    drawLine(
                        tint,
                        Offset(3.8f * s, y * s),
                        Offset(20.2f * s, y * s),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round,
                    )
                }
            }

            Glyph.Compass -> {
                // القبلة: دايرة بإبرة جوانها
                drawCircle(tint, radius = 8.6f * s, center = Offset(12f * s, 12f * s), style = stroke)
                drawPath(
                    path {
                        moveTo(12f * s, 6.9f * s)
                        lineTo(15.0f * s, 12f * s)
                        lineTo(12f * s, 17.1f * s)
                        lineTo(9.0f * s, 12f * s)
                        close()
                    },
                    tint, style = stroke,
                )
            }

            Glyph.More -> {
                // المزيد: ثلاث نقط
                listOf(6.2f, 12f, 17.8f).forEach { x ->
                    drawCircle(tint, radius = 1.45f * s, center = Offset(x * s, 12f * s))
                }
            }
        }
    }
}
