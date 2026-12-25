package com.qafost.nabd.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.screens.silhouetteOf
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.Plex

/** Three structural ideas for getting around the app, none of them a bar. */
private data class NavItem(val label: String, val icon: ImageVector?)

private val navItems = listOf(
    NavItem("اليوم", Icons.Rounded.GraphicEq),
    NavItem("المصحف", Icons.Rounded.MenuBook),
    NavItem("الذكر", null),
)

private val plainTabs = listOf(
    NavItem("اليوم", Icons.Outlined.GraphicEq),
    NavItem("المصحف", Icons.Outlined.MenuBook),
    NavItem("الذكر", null),
    NavItem("القبلة", Icons.Outlined.Explore),
    NavItem("المزيد", Icons.Outlined.MoreHoriz),
)

/** طقم الأيقونات الخطي اللي محمد بعته: home · book · list · compass · three dots */
private val plainGlyphs = listOf(Glyph.Home, Glyph.Book, Glyph.List, Glyph.Compass, Glyph.More)

private val plainTabsOn: List<ImageVector?> = listOf(
    Icons.Filled.GraphicEq,
    Icons.Filled.MenuBook,
    null,
    Icons.Filled.Explore,
    Icons.Filled.MoreHoriz,
)

private val glass = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.12f)),
)

@Composable
private fun NavGlyph(item: NavItem, tint: Color, size: Dp) {
    if (item.icon != null) {
        Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(size))
    } else {
        BeadsPill(tint, Modifier.size(size))
    }
}

/**
 * A · السبحة — no bar at all: three glass beads riding a soft arc along the bottom edge.
 * The current one is bigger, filled with the accent, and carries its label underneath.
 */
@Composable
fun BeadsBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val fractions = listOf(0.22f, 0.5f, 0.78f)
    BoxWithConstraints(modifier.fillMaxWidth().height(124.dp).navigationBarsPadding()) {
        navItems.forEachIndexed { i, item ->
            val on = i == selected
            val d = if (on) 64.dp else 50.dp
            // the middle bead sits lower: a shallow arc that follows the bottom edge
            val lift = if (i == 1) 0.dp else 18.dp
            val slot = 64.dp + 6.dp + 16.dp
            val cx = maxWidth * fractions[i]
            Column(
                Modifier
                    .offset(x = cx - d / 2, y = maxHeight - 6.dp - lift - slot + (64.dp - d) / 2)
                    .width(d)
                    .clickable { onSelect(i) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(d)
                        .clip(CircleShape)
                        .background(if (on) Brush.verticalGradient(listOf(Pink.copy(alpha = 0.98f), Pink.copy(alpha = 0.86f))) else glass)
                        .border(1.dp, Color.White.copy(alpha = if (on) 0f else 0.30f), CircleShape)
                        .clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    NavGlyph(item, if (on) Color.White else Color.White.copy(alpha = 0.75f), if (on) 25.dp else 20.dp)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    item.label,
                    color = Color.White.copy(alpha = if (on) 0.95f else 0f),
                    fontFamily = Plex,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/**
 * B · الأفق — nothing holds the items: they float along the bottom on the sky itself, each a small
 * glass circle, the current one grown into a capsule with its label and a thin gradient line under.
 */
@Composable
fun HorizonBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(start = 30.dp, end = 30.dp, top = 20.dp, bottom = 26.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        navItems.forEachIndexed { i, item ->
            val on = i == selected
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (on) {
                    Row(
                        Modifier
                            .height(46.dp)
                            .clip(RoundedCornerShape(50))
                            .background(glass)
                            .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(50))
                            .clickable { onSelect(i) }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NavGlyph(item, Pink, 20.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(item.label, color = Pink, fontFamily = Plex, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(glass)
                            .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                            .clickable { onSelect(i) },
                        contentAlignment = Alignment.Center,
                    ) {
                        NavGlyph(item, Color.White.copy(alpha = 0.72f), 19.dp)
                    }
                }
                Spacer(Modifier.height(9.dp))
                Canvas(Modifier.width(if (on) 62.dp else 0.dp).height(2.dp)) {
                    if (on) {
                        drawRect(
                            Brush.horizontalGradient(
                                listOf(Pink.copy(alpha = 0f), Pink, Pink.copy(alpha = 0f)),
                            ),
                        )
                    }
                }
            }
        }
    }
}

/**
 * C · المحراب — a glass arch rising out of the bottom of the screen, the way a mihrab rises out of
 * a wall. The three items stand inside it on the curve; the current one sits at the top of the arch
 * with a soft glow behind it.
 */
@Composable
fun MihrabBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val w = 224.dp
    val h = 112.dp
    Box(modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 14.dp), contentAlignment = Alignment.BottomCenter) {
        Box(Modifier.width(w).height(h)) {
            Canvas(Modifier.matchParentSize()) {
                val path = mihrabPath(size.width, size.height)
                drawPath(path, Color(0xFF120A1E).copy(alpha = 0.42f))
                drawPath(path, glass)
                drawPath(path, Color.White.copy(alpha = 0.30f), style = Stroke(1.2f))
            }
            val spots = listOf(
                0.50f to 0.34f,
                0.24f to 0.70f,
                0.76f to 0.70f,
            )
            if (selected == 0) {
                Canvas(Modifier.matchParentSize()) {
                    val centre = Offset(size.width * 0.5f, size.height * 0.34f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Pink.copy(alpha = 0.35f), Pink.copy(alpha = 0f)),
                            center = centre,
                            radius = size.width * 0.30f,
                        ),
                        radius = size.width * 0.30f,
                        center = centre,
                    )
                }
            }
            navItems.forEachIndexed { i, item ->
                val on = i == selected
                val spot = spots[i]
                val d = if (on) 58.dp else 44.dp
                Box(
                    Modifier
                        .offset(x = w * spot.first - d / 2, y = h * spot.second - d / 2)
                        .size(d)
                        .clip(CircleShape)
                        .background(if (on) Pink.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = if (on) 0f else 0.28f), CircleShape)
                        .clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    NavGlyph(item, if (on) Color.White else Color.White.copy(alpha = 0.75f), if (on) 24.dp else 19.dp)
                }
                Text(
                    item.label,
                    color = if (on) Color.White.copy(alpha = 0.95f) else Color.White.copy(alpha = 0f),
                    fontFamily = Plex,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .offset(x = w * spot.first - 30.dp, y = h * spot.second + d / 2 + 3.dp)
                        .width(60.dp),
                )
            }
        }
    }
}

/** A pointed mihrab arch: two curves meeting at the crown, open at the bottom. */
private fun mihrabPath(w: Float, h: Float): Path = Path().apply {
    moveTo(0f, h)
    lineTo(0f, h * 0.52f)
    cubicTo(0f, h * 0.20f, w * 0.30f, h * 0.06f, w * 0.5f, 0f)
    cubicTo(w * 0.70f, h * 0.06f, w, h * 0.20f, w, h * 0.52f)
    lineTo(w, h)
    close()
}

/**
 * «الرواق»: الشريط هو حافة السيلويت نفسها.
 * مش تلات نوافذ متطابقة — تلات مباني مختلفة (قبة ومأذنة، قبة طويلة، قبة واطية بمأذنة قصيرة)
 * بنفس حجر السيلويت، فالشريط يكمّل المشهد بدل ما يغطّيه. النشط هو اللي بينوّر من جواه.
 */
private data class RiwaqBuilding(
    val w: Dp,
    val bodyH: Dp,
    val domeH: Dp,
    val minaretW: Dp,
    val minaretH: Dp,
    val minaretRight: Boolean,
)

private val riwaq = listOf(
    // اليوم: قبة صغيرة على جسم، وجنبها مأذنة طويلة — أعلى حاجة في المشهد
    RiwaqBuilding(52.dp, 28.dp, 20.dp, 10.dp, 74.dp, true),
    // المصحف: القبة الكبيرة على جسم واطي — أعرض وأكبر قبة
    RiwaqBuilding(66.dp, 20.dp, 34.dp, 0.dp, 0.dp, true),
    // الذكر: سقف مستوي عريض وواطي (رواق) بمأذنة قصيرة — أقصر حاجة في المشهد
    RiwaqBuilding(74.dp, 20.dp, 10.dp, 9.dp, 28.dp, false),
)

@Composable
fun SkylineBar(
    sky: com.qafost.nabd.screens.Sky,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stone = silhouetteOf(sky)
    val lamp = Color(0xFFFFE3AE)
    val band = 116.dp
    val plinth = 36.dp
    val fractions = listOf(0.20f, 0.50f, 0.80f)
    BoxWithConstraints(modifier.fillMaxWidth().height(band).navigationBarsPadding()) {
        Canvas(Modifier.fillMaxWidth().height(band)) {
            val w = size.width
            val h = size.height
            val plinthTop = h - plinth.toPx()
            val stoneFill = stone.copy(alpha = 0.82f)
            // الحافة: امتداد لأرضية السيلويت، مش صندوق فوقه
            drawRect(stoneFill, Offset(0f, plinthTop), Size(w, h - plinthTop))
            riwaq.forEachIndexed { i, b ->
                val on = i == selected
                // نفس اتجاه الواجهة (RTL): العنصر الأول على اليمين
                val cx = w * (1f - fractions[i])
                val bw = b.w.toPx()
                val bodyH = b.bodyH.toPx()
                val domeH = b.domeH.toPx()
                val left = cx - bw / 2f
                val bodyTop = plinthTop - bodyH
                drawRect(stoneFill, Offset(left, bodyTop), Size(bw, bodyH))
                if (domeH > 0f) {
                val dome = Path().apply {
                    moveTo(left, bodyTop)
                    cubicTo(left, bodyTop - domeH * 0.56f, cx - bw * 0.36f, bodyTop - domeH * 0.80f, cx - bw * 0.10f, bodyTop - domeH * 0.94f)
                    lineTo(cx, bodyTop - domeH)
                    lineTo(cx + bw * 0.10f, bodyTop - domeH * 0.94f)
                    cubicTo(cx + bw * 0.36f, bodyTop - domeH * 0.80f, left + bw, bodyTop - domeH * 0.56f, left + bw, bodyTop)
                    close()
                }
                drawPath(dome, stoneFill)
                // الهلال/العمود فوق القبة
                drawRect(
                    stoneFill,
                    Offset(cx - 1.2.dp.toPx(), bodyTop - domeH - 7.dp.toPx()),
                    Size(2.4.dp.toPx(), 7.dp.toPx()),
                )
                } else {
                    // سقف مستوي بحافة صغيرة
                    drawRect(
                        stoneFill,
                        Offset(left - 2.dp.toPx(), bodyTop - 3.dp.toPx()),
                        Size(bw + 4.dp.toPx(), 3.dp.toPx()),
                    )
                }
                if (b.minaretW > 0.dp) {
                    val mw = b.minaretW.toPx()
                    val mh = b.minaretH.toPx()
                    val mx = if (b.minaretRight) left + bw + 7.dp.toPx() else left - 7.dp.toPx() - mw
                    drawRect(stoneFill, Offset(mx, plinthTop - mh), Size(mw, mh))
                    val cap = Path().apply {
                        val capH = 11.dp.toPx()
                        val capW = mw * 1.9f
                        moveTo(mx - (capW - mw) / 2f, plinthTop - mh)
                        cubicTo(
                            mx - (capW - mw) / 2f, plinthTop - mh - capH * 0.62f,
                            mx + mw / 2f - capW * 0.18f, plinthTop - mh - capH * 0.80f,
                            mx + mw / 2f, plinthTop - mh - capH,
                        )
                        cubicTo(
                            mx + mw / 2f + capW * 0.18f, plinthTop - mh - capH * 0.80f,
                            mx + mw + (capW - mw) / 2f, plinthTop - mh - capH * 0.62f,
                            mx + mw + (capW - mw) / 2f, plinthTop - mh,
                        )
                        close()
                    }
                    drawPath(cap, stoneFill)
                    drawRect(
                        stoneFill,
                        Offset(mx + mw / 2f - 1.dp.toPx(), plinthTop - mh - 11.dp.toPx() - 5.dp.toPx()),
                        Size(2.dp.toPx(), 5.dp.toPx()),
                    )
                    // شرفة المأذنة
                    drawRect(
                        stoneFill,
                        Offset(mx - 3.5.dp.toPx(), plinthTop - mh * 0.64f),
                        Size(mw + 7.dp.toPx(), 3.dp.toPx()),
                    )
                }
                if (on) {
                    // النور من جوه المبنى النشط بس
                    drawRect(
                        Brush.verticalGradient(
                            listOf(lamp.copy(alpha = 0.05f), lamp.copy(alpha = 0.40f)),
                            startY = bodyTop,
                            endY = plinthTop,
                        ),
                        Offset(left + 2.dp.toPx(), bodyTop),
                        Size(bw - 4.dp.toPx(), bodyH),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(lamp.copy(alpha = 0.22f), lamp.copy(alpha = 0f)),
                            center = Offset(cx, plinthTop),
                            radius = bw * 0.95f,
                        ),
                        radius = bw * 0.95f,
                        center = Offset(cx, plinthTop),
                    )
                }
            }
            // خط الحافة: شعرة فاتحة تفصل الحجر عن السما
            drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, plinthTop), Offset(w, plinthTop), 1.2f)
        }
        riwaq.forEachIndexed { i, b ->
            val on = i == selected
            val cx = maxWidth * fractions[i]
            val bodyH = b.bodyH
            Box(
                Modifier
                    .offset(x = cx - 50.dp, y = band - plinth - 66.dp)
                    .width(100.dp)
                    .height(104.dp)
                    .clickable { onSelect(i) },
            )
            Box(
                Modifier
                    .offset(x = cx - 8.dp, y = band - plinth - bodyH + (bodyH - 16.dp) / 2)
                    .size(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                NavGlyph(
                    navItems[i],
                    if (on) lamp else Color.White.copy(alpha = 0.50f),
                    if (on) 15.dp else 14.dp,
                )
            }
            Text(
                navItems[i].label,
                color = if (on) lamp else Color.White.copy(alpha = 0.42f),
                fontFamily = Plex,
                fontSize = 11.sp,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .offset(x = cx - 40.dp, y = band - 27.dp)
                    .width(80.dp),
            )
        }
    }
}

/**
 * الشريط العادي: لازق في قاع الشاشة وبعرضها، زجاج شفاف بحواف مدورة ٢٠dp،
 * خمسة تبويبات (اليوم · المصحف · الذكر · القبلة · المزيد)، أيقونة خطية مدوّرة والاسم الصغير تحتها.
 */
@Composable
fun PlainBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    frosted: ImageBitmap? = null,
    bare: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val barHeight = 76.dp
    val radius = 20.dp
    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().height(barHeight + inset)
                .then(if (bare) Modifier else Modifier.clip(RoundedCornerShape(topStart = radius, topEnd = radius))),
        ) {
            if (!bare) Canvas(Modifier.matchParentSize()) {
                if (frosted != null) {
                    // الزجاج بياخد نفس شريحة السما اللي وراه بالظبط
                    val offY = (size.height - frosted.height).toInt()
                    drawImage(
                        image = frosted,
                        srcOffset = IntOffset(0, 0),
                        srcSize = IntSize(frosted.width, frosted.height),
                        dstOffset = IntOffset(0, offY),
                        dstSize = IntSize(frosted.width, frosted.height),
                    )
                }
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B0714).copy(alpha = 0.06f), Color(0xFF0B0714).copy(alpha = 0.18f)),
                    ),
                )
                val edge = Path().apply {
                    val r = radius.toPx()
                    moveTo(0f, size.height)
                    lineTo(0f, r)
                    quadraticBezierTo(0f, 0f, r, 0f)
                    lineTo(size.width - r, 0f)
                    quadraticBezierTo(size.width, 0f, size.width, r)
                    lineTo(size.width, size.height)
                }
                drawPath(edge, Color.White.copy(alpha = 0.07f), style = Stroke(1f))
            }
            Row(
                Modifier.fillMaxWidth().height(barHeight).align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                plainTabs.forEachIndexed { i, item ->
                    val on = i == selected
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable { onSelect(i) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val tint = if (on) Pink else Color.White.copy(alpha = 0.55f)
                        LineGlyph(plainGlyphs[i], tint, 24.dp, active = on)
                        Spacer(Modifier.height(5.dp))
                        Text(
                            item.label,
                            color = tint,
                            fontFamily = Plex,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}
