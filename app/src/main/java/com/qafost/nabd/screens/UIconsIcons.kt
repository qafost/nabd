package com.qafost.nabd.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * أيقونة من طقم Flaticon UIcons (thin rounded) — الـSVG متحوّل لـvector drawable
 * بنفس مسار الجليف، فالخط رفيع ومدوّر زي الأصل بالظبط.
 * الحركة: بتنضغط لتحت الصباع وبيكبر التبويب النشط.
 */
@Composable
fun UIcon(
    res: Int,
    tint: Color,
    size: Dp = 24.dp,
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
        label = "uiScale",
    )
    val scale = scaleOverride ?: animated
    Icon(
        painter = painterResource(res),
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    )
}
