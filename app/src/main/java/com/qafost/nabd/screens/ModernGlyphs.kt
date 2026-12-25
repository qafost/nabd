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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** أيقونات الشريط: كل واحدة بترسم الحاجة اللي بتوصفها (شمس · مصحف · سبحة · كعبة · نقط). */
enum class ModernGlyphKind { Sun, Mushaf, Beads, Qibla, More }

/**
 * أيقونة مصمتة مودرن (شكل أساسي + شكل تاني أفتح) على شبكة ٢٤×٢٤.
 * الحركة على الأيقونة نفسها: بتنضغط لتحت الضغط وبيكبر التبويب النشط بشويش.
 */
@Composable
fun ModernGlyph(
    kind: ModernGlyphKind,
    tint: Color,
    size: Dp,
    active: Boolean = false,
    pressed: Boolean = false,
) {
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.82f
            active -> 1.08f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 900f, visibilityThreshold = 0.001f),
        label = "glyphScale",
    )
    Canvas(
        Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        val s = this.size.minDimension / 24f
        val solid = tint
        val soft = tint.copy(alpha = tint.alpha * 0.55f)
        fun path(block: Path.() -> Unit) = Path().apply(block)

        when (kind) {
            ModernGlyphKind.Sun -> {
                drawCircle(solid, radius = 4.7f * s, center = Offset(12f * s, 12f * s))
                repeat(8) { i ->
                    val a = i * PI / 4.0
                    val c = cos(a).toFloat()
                    val sn = sin(a).toFloat()
                    drawLine(
                        solid,
                        Offset((12f + 7.0f * c) * s, (12f + 7.0f * sn) * s),
                        Offset((12f + 9.9f * c) * s, (12f + 9.9f * sn) * s),
                        strokeWidth = 2.1f * s,
                        cap = StrokeCap.Round,
                    )
                }
            }

            ModernGlyphKind.Mushaf -> {
                // مصحف مفتوح: صفحتين مايلين ناحية الكعب + علامة قراءة
                val soft = tint.copy(alpha = tint.alpha * 0.75f)
                drawPath(
                    path {
                        moveTo(11.2f * s, 6.4f * s)
                        lineTo(5.0f * s, 7.2f * s)
                        cubicTo(4.1f * s, 7.35f * s, 3.6f * s, 7.9f * s, 3.6f * s, 8.7f * s)
                        lineTo(3.6f * s, 17.4f * s)
                        cubicTo(5.8f * s, 18.5f * s, 8.8f * s, 19.0f * s, 11.2f * s, 18.4f * s)
                        close()
                    },
                    soft,
                )
                drawPath(
                    path {
                        moveTo(12.8f * s, 6.4f * s)
                        lineTo(19.0f * s, 7.2f * s)
                        cubicTo(19.9f * s, 7.35f * s, 20.4f * s, 7.9f * s, 20.4f * s, 8.7f * s)
                        lineTo(20.4f * s, 17.4f * s)
                        cubicTo(18.2f * s, 18.5f * s, 15.2f * s, 19.0f * s, 12.8f * s, 18.4f * s)
                        close()
                    },
                    soft,
                )
                drawLine(
                    solid,
                    Offset(12f * s, 7.0f * s),
                    Offset(12f * s, 18.6f * s),
                    strokeWidth = 1.5f * s,
                    cap = StrokeCap.Round,
                )
                drawPath(
                    path {
                        moveTo(14.2f * s, 7.0f * s)
                        lineTo(16.0f * s, 7.0f * s)
                        lineTo(16.0f * s, 12.6f * s)
                        lineTo(15.1f * s, 11.3f * s)
                        lineTo(14.2f * s, 12.6f * s)
                        close()
                    },
                    solid,
                )
            }

            ModernGlyphKind.Beads -> {
                // سبحة: حلقة خرز + شرابة
                val cx = 12f
                val cy = 10.4f
                val r = 6.6f
                repeat(9) { i ->
                    val a = -PI / 2 + i * 2 * PI / 9.0
                    drawCircle(
                        solid,
                        radius = 1.75f * s,
                        center = Offset((cx + r * cos(a)).toFloat() * s, (cy + r * sin(a)).toFloat() * s),
                    )
                }
                drawLine(
                    solid,
                    Offset(12f * s, 17.0f * s),
                    Offset(12f * s, 20.2f * s),
                    strokeWidth = 1.6f * s,
                    cap = StrokeCap.Round,
                )
                drawCircle(solid, radius = 1.5f * s, center = Offset(12f * s, 21.3f * s))
            }

            ModernGlyphKind.Qibla -> {
                // القبلة: بوصلة بإبرة
                drawCircle(solid, radius = 8.5f * s, center = Offset(12f * s, 12f * s), style = Stroke(width = 1.7f * s))
                drawPath(
                    path {
                        moveTo(16.3f * s, 7.7f * s)
                        lineTo(13.5f * s, 13.5f * s)
                        lineTo(7.7f * s, 16.3f * s)
                        lineTo(10.5f * s, 10.5f * s)
                        close()
                    },
                    solid,
                )
                drawCircle(tint.copy(alpha = tint.alpha * 0.35f), radius = 1.5f * s, center = Offset(12f * s, 12f * s))
            }

            ModernGlyphKind.More -> {
                listOf(5.6f, 12f, 18.4f).forEach { x ->
                    drawCircle(solid, radius = 1.85f * s, center = Offset(x * s, 12f * s))
                }
            }
        }
    }
}
