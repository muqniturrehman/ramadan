package com.ramadanrise.app.ui

import com.ramadanrise.app.core.ThemeId
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// ===================================================================== geometry
// The Badshahi Mosque's language: cusped (multifoil) arches, pointed arches, eight-point stars, jaali screens.

/**
 * A Mughal multifoil arch. Straight jambs rise from [bottom] to the [spring] line at [x0] and [x1];
 * from there [lobes] small arcs a side climb to meet at [apex]. With [close] the outline is closed along the bottom.
 */
fun cuspedArch(
    x0: Float, x1: Float, spring: Float, apex: Float, bottom: Float,
    lobes: Int = 4, bulge: Float = 1.08f, close: Boolean = false,
    into: Path? = null,
): Path {
    val cx = (x0 + x1) / 2f
    val h = spring - apex
    // Centre (on the spring line) of the circle through the left jamb top and the apex.
    val c = ((cx * cx - x0 * x0) + h * h) / (2f * (cx - x0))
    val r = c - x0
    val a0 = PI.toFloat()
    var a1 = atan2(apex - spring, cx - c)
    if (a1 < 0f) a1 += (2 * PI).toFloat()
    val left = (0..lobes).map { i ->
        val a = a0 + (a1 - a0) * i / lobes
        Offset(c + r * cos(a), spring + r * sin(a))
    }
    val right = left.reversed().map { Offset(2 * cx - it.x, it.y) }
    return (into ?: Path()).apply {
        if (into == null) moveTo(x0, bottom) else lineTo(x0, bottom)
        lineTo(x0, spring)
        for (i in 0 until lobes) lobe(left[i], left[i + 1], bulge)
        for (i in 0 until lobes) lobe(right[i], right[i + 1], bulge)
        lineTo(x1, bottom)
        if (close) close()
    }
}

/** One cusp: a small arc from [p] to [q] bulging outwards (clockwise on screen). */
private fun Path.lobe(p: Offset, q: Offset, bulge: Float) {
    val dx = q.x - p.x
    val dy = q.y - p.y
    val chord = hypot(dx, dy)
    if (chord < 0.01f) return
    val rho = chord / 2f * bulge
    val d = sqrt(max(0f, rho * rho - chord * chord / 4f))
    val ux = dx / chord
    val uy = dy / chord
    val cx = (p.x + q.x) / 2f - uy * d
    val cy = (p.y + q.y) / 2f + ux * d
    val start = Math.toDegrees(atan2(p.y - cy, p.x - cx).toDouble()).toFloat()
    var sweep = Math.toDegrees(atan2(q.y - cy, q.x - cx).toDouble()).toFloat() - start
    while (sweep <= 0f) sweep += 360f
    arcTo(Rect(cx - rho, cy - rho, cx + rho, cy + rho), start, sweep, false)
}

/** A plain pointed arch; [spring] - [apex] should be more than half the width so the two arcs meet in a point. */
fun pointedArch(x0: Float, x1: Float, spring: Float, apex: Float, bottom: Float, close: Boolean = true): Path {
    val cx = (x0 + x1) / 2f
    val h = spring - apex
    val c = ((cx * cx - x0 * x0) + h * h) / (2f * (cx - x0))
    val r = c - x0
    val c2 = 2 * cx - c
    var aApex = Math.toDegrees(atan2((apex - spring).toDouble(), (cx - c).toDouble())).toFloat()
    if (aApex < 0f) aApex += 360f
    val aStart = Math.toDegrees(atan2((apex - spring).toDouble(), (cx - c2).toDouble())).toFloat()
    return Path().apply {
        moveTo(x0, bottom)
        lineTo(x0, spring)
        arcTo(Rect(c - r, spring - r, c + r, spring + r), 180f, aApex - 180f, false)
        arcTo(Rect(c2 - r, spring - r, c2 + r, spring + r), aStart, -aStart, false)
        lineTo(x1, bottom)
        if (close) close()
    }
}

/** An eight-point star made of two squares (the khatam), or any [points]-point star. */
fun starPath(cx: Float, cy: Float, outer: Float, inner: Float = outer * 0.7654f, points: Int = 8, rotation: Float = -90f): Path =
    Path().apply {
        for (k in 0 until points * 2) {
            val a = Math.toRadians((rotation + k * 180f / points).toDouble())
            val rad = if (k % 2 == 0) outer else inner
            val x = cx + (rad * cos(a)).toFloat()
            val y = cy + (rad * sin(a)).toFloat()
            if (k == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

fun diamondPath(c: Offset, r: Float): Path = Path().apply {
    moveTo(c.x, c.y - r); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r, c.y); close()
}

/**
 * The moon as it is on Hijri day [age] (days since the new moon): lit on the right while waxing, as seen from Pakistan.
 * [shade] fills the unlit part; a faint [rim] keeps the whole disc readable.
 */
fun DrawScope.drawMoon(center: Offset, r: Float, age: Float, lit: Color, shade: Color, rim: Color) {
    val theta = 2.0 * PI * (age / 29.53)
    val waxing = theta <= PI
    val sign = if (waxing) 1f else -1f
    // A young or old crescent is a hair's width in reality; keep at least a readable sliver.
    val k = min(cos(theta).toFloat(), 0.7f)
    drawCircle(shade, r, center)
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        arcTo(Rect(center, r), -90f, if (waxing) 180f else -180f, false)
        val steps = 28
        for (i in 0..steps) {
            val phi = Math.toRadians(90.0 - 180.0 * i / steps)
            lineTo(center.x + sign * r * k * cos(phi).toFloat(), center.y + r * sin(phi).toFloat())
        }
        close()
    }
    drawPath(path, lit)
    drawCircle(rim, r, center, style = Stroke(r * 0.06f))
}

/** Days since the new moon for a Hijri date: the month starts the evening after the crescent is seen. */
fun moonAge(hijriDay: Int): Float = hijriDay.toFloat()

/** A star-and-cross jaali screen inside [clip], in cells of [cell] px. */
fun DrawScope.drawJaali(clip: Path, cell: Float, color: Color, width: Float) {
    clipPath(clip) {
        val b = clip.getBounds()
        var y = b.top - cell / 2
        while (y < b.bottom + cell) {
            var x = b.left - cell / 2
            while (x < b.right + cell) {
                drawPath(starPath(x, y, cell * 0.325f), color, style = Stroke(width))
                val arm = cell * 0.175f
                drawLine(color, Offset(x, y - cell / 2), Offset(x, y - cell / 2 + arm), width)
                drawLine(color, Offset(x, y + cell / 2 - arm), Offset(x, y + cell / 2), width)
                drawLine(color, Offset(x - cell / 2, y), Offset(x - cell / 2 + arm, y), width)
                drawLine(color, Offset(x + cell / 2 - arm, y), Offset(x + cell / 2, y), width)
                x += cell
            }
            y += cell
        }
    }
}

// ======================================================================== lamps

/** How a prayer's lamp looks: lit when prayed, a flame when it is next, dark until then. */
enum class LampLook { LIT, JAMAAT, LATE, MISSED, EXCUSED, NEXT, WAITING, LATER }

/**
 * A hanging qandeel. [cx] is the centre line, [top] the top of the cap; [s] scales the 22 x 41 unit lamp.
 * [chainFrom], when given, draws its chain up to that y.
 */
fun DrawScope.drawLamp(cx: Float, top: Float, s: Float, look: LampLook, chainFrom: Float? = null) {
    val gold = RiseColors.Lit
    // On a light page a lit lamp needs an edge, and an outline in the pale lamp colour would vanish.
    val edge = if (RiseColors.light) RiseColors.LitEdge else gold
    val (body, line, glow) = when (look) {
        LampLook.LIT -> Triple(gold, gold, gold)
        LampLook.JAMAAT -> Triple(RiseColors.Mint, RiseColors.Mint, RiseColors.Mint)
        LampLook.LATE -> Triple(RiseColors.Dawn, RiseColors.Dawn, null)
        LampLook.MISSED -> Triple(null, RiseColors.Rose, null)
        LampLook.EXCUSED -> Triple(RiseColors.Sky.copy(alpha = 0.45f), RiseColors.Sky, null)
        LampLook.NEXT -> Triple(null, edge, null)
        LampLook.WAITING -> Triple(null, RiseColors.Dim, null)
        LampLook.LATER -> Triple(null, RiseColors.Text.copy(alpha = 0.45f), null)
    }
    val bodyTop = top + 3.5f * s
    val centreY = top + 18f * s
    if (chainFrom != null) drawLine(RiseColors.Text.copy(alpha = 0.5f), Offset(cx, chainFrom), Offset(cx, top), 1f * s * 0.9f)
    if (glow != null) {
        drawCircle(glow.copy(alpha = 0.13f), 21f * s, Offset(cx, centreY))
        drawCircle(glow.copy(alpha = 0.16f), 15f * s, Offset(cx, centreY))
    }
    val cap = Path().apply {
        moveTo(cx - 5f * s, top); lineTo(cx + 5f * s, top); lineTo(cx + 3.5f * s, bodyTop); lineTo(cx - 3.5f * s, bodyTop); close()
    }
    val shape = Path().apply {
        moveTo(cx - 3.5f * s, bodyTop)
        cubicTo(cx - 3.5f * s, top + 8f * s, cx - 11f * s, top + 9.5f * s, cx - 11f * s, top + 18f * s)
        cubicTo(cx - 11f * s, top + 26f * s, cx - 6f * s, top + 30f * s, cx, top + 30f * s)
        cubicTo(cx + 6f * s, top + 30f * s, cx + 11f * s, top + 26f * s, cx + 11f * s, top + 18f * s)
        cubicTo(cx + 11f * s, top + 9.5f * s, cx + 3.5f * s, top + 8f * s, cx + 3.5f * s, bodyTop)
        close()
    }
    if (body != null) {
        drawPath(cap, body)
        drawPath(shape, body)
        if (look == LampLook.LIT && RiseColors.light) {
            drawPath(cap, edge, style = Stroke(0.9f * s))
            drawPath(shape, edge, style = Stroke(0.9f * s))
        }
    } else {
        val w = 1.4f * s
        drawPath(cap, line, style = Stroke(w))
        drawPath(shape, line, style = Stroke(w))
    }
    if (look == LampLook.NEXT) {
        val flame = Path().apply {
            moveTo(cx, top + 14f * s)
            cubicTo(cx + 3f * s, top + 17f * s, cx + 2.5f * s, top + 21f * s, cx, top + 22f * s)
            cubicTo(cx - 2.5f * s, top + 21f * s, cx - 3f * s, top + 17f * s, cx, top + 14f * s)
            close()
        }
        drawPath(flame, gold)
    }
    if (look == LampLook.MISSED) {
        val a = 3.2f * s
        drawLine(line, Offset(cx - a, centreY - a), Offset(cx + a, centreY + a), 1.4f * s, StrokeCap.Round)
        drawLine(line, Offset(cx + a, centreY - a), Offset(cx - a, centreY + a), 1.4f * s, StrokeCap.Round)
    }
    val finial = Path().apply {
        moveTo(cx - 3f * s, top + 30f * s); lineTo(cx, top + 36f * s); lineTo(cx + 3f * s, top + 30f * s)
        moveTo(cx, top + 36f * s); lineTo(cx, top + 41f * s)
    }
    drawPath(finial, if (body != null) body else line, style = Stroke(1.2f * s))
}

// ====================================================================== arcade

/** One day in the Ramadan arcade. */
enum class ArchDay { LIT, EXCUSED, MISSED, TODAY, OPEN, LATER }

/**
 * Thirty marks, one per fast, lit as the fasts are kept: pointed arches in Sandstone, gilded stars in Mushaf,
 * glazed tiles in Kashi. Right to left in Urdu. Excused days stay lit in a calm colour so the chain never breaks.
 */
@Composable
fun Arcade(days: List<ArchDay>, description: String, modifier: Modifier = Modifier, perRow: Int = 15) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val rows = (days.size + perRow - 1) / perRow
    val theme = RiseColors.theme
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val (mw, mh, mg) = markGeometry(theme, maxWidth.value / perRow)
        Canvas(
            Modifier
                .fillMaxWidth()
                .height((mh * rows + mg * (rows - 1) + 2).dp)
                .semantics { contentDescription = description },
        ) {
            val c = size.width / perRow
            val (w, h, g) = markGeometry(theme, c)
            days.forEachIndexed { i, day ->
                val row = i / perRow
                val colRaw = i % perRow
                val col = if (rtl) perRow - 1 - colRaw else colRaw
                val x0 = col * c + (c - w) / 2f
                val y0 = 1.dp.toPx() + row * (h + g)
                drawDayMark(theme, day, x0, y0, w, h, 1.dp.toPx())
            }
        }
    }
}

/** Width, height and row gap of one day's mark in a cell [c] wide. */
fun markGeometry(theme: ThemeId, c: Float): Triple<Float, Float, Float> = when (theme) {
    ThemeId.SANDSTONE -> (c * 0.7f).let { w -> Triple(w, w * 1.5f, w * 0.75f) }
    ThemeId.MUSHAF -> (c * 0.92f).let { w -> Triple(w, w, w * 0.3f) }
    ThemeId.KASHI -> (c * 0.9f).let { w -> Triple(w, w, c * 0.1f) }
}

/** One day's mark in the look in use, inside the box at [x0], [y0] of [w] by [h]. */
fun DrawScope.drawDayMark(theme: ThemeId, day: ArchDay, x0: Float, y0: Float, w: Float, h: Float, line: Float) {
    val dashed = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(line * 2.5f, line * 2f)))
    when (theme) {
        ThemeId.SANDSTONE -> {
            val p = pointedArch(x0, x0 + w, y0 + w * 0.62f, y0, y0 + h)
            when (day) {
                ArchDay.LIT -> drawPath(p, RiseColors.Gold)
                ArchDay.EXCUSED -> drawPath(p, RiseColors.Text.copy(alpha = 0.82f))
                ArchDay.MISSED -> {
                    drawPath(p, RiseColors.Rose.copy(alpha = 0.16f))
                    drawPath(p, RiseColors.Rose.copy(alpha = 0.85f), style = Stroke(line))
                }
                ArchDay.TODAY -> {
                    drawPath(p, RiseColors.Gold, style = Stroke(line * 1.3f))
                    drawCircle(RiseColors.Gold, w * 0.14f, Offset(x0 + w / 2f, y0 + h * 0.6f))
                }
                ArchDay.OPEN -> drawPath(p, RiseColors.Dim.copy(alpha = 0.7f), style = dashed)
                ArchDay.LATER -> drawPath(p, RiseColors.Text.copy(alpha = 0.28f), style = Stroke(line))
            }
        }
        ThemeId.MUSHAF -> {
            val c = Offset(x0 + w / 2f, y0 + h / 2f)
            val r = w / 2f
            val p = starPath(c.x, c.y, r)
            when (day) {
                ArchDay.LIT -> {
                    drawPath(p, RiseColors.Lit)
                    drawPath(p, RiseColors.LitEdge, style = Stroke(line * 0.8f))
                    drawPath(starPath(c.x, c.y, r * 0.48f), RiseColors.NightDeep.copy(alpha = 0.75f), style = Stroke(line * 0.8f))
                }
                ArchDay.EXCUSED -> drawPath(p, RiseColors.Sky.copy(alpha = 0.85f))
                ArchDay.MISSED -> {
                    drawPath(p, RiseColors.Rose.copy(alpha = 0.12f))
                    drawPath(p, RiseColors.Rose.copy(alpha = 0.85f), style = Stroke(line))
                }
                ArchDay.TODAY -> {
                    drawPath(p, RiseColors.Gold, style = Stroke(line * 1.4f))
                    drawCircle(RiseColors.Gold, w * 0.12f, c)
                }
                ArchDay.OPEN -> drawPath(p, RiseColors.Dim.copy(alpha = 0.75f), style = dashed)
                ArchDay.LATER -> drawPath(p, RiseColors.Text.copy(alpha = 0.25f), style = Stroke(line))
            }
        }
        ThemeId.KASHI -> {
            val tl = Offset(x0, y0)
            val sz = Size(w, h)
            when (day) {
                ArchDay.LIT -> drawKashiTile(x0, y0, w)
                ArchDay.EXCUSED -> drawKashiTile(x0, y0, w, star = RiseColors.Pattern, cross = RiseColors.Pattern.copy(alpha = 0.45f), dot = RiseColors.NightDeep)
                ArchDay.MISSED -> {
                    drawRect(RiseColors.Rose.copy(alpha = 0.1f), tl, sz)
                    drawRect(RiseColors.Rose.copy(alpha = 0.85f), tl, sz, style = Stroke(line))
                }
                ArchDay.TODAY -> {
                    drawRect(RiseColors.Gold, tl, sz, style = Stroke(line * 1.4f))
                    drawCircle(RiseColors.Gold, w * 0.12f, Offset(x0 + w / 2f, y0 + h / 2f))
                }
                ArchDay.OPEN -> drawRect(RiseColors.Dim.copy(alpha = 0.75f), tl, sz, style = dashed)
                ArchDay.LATER -> drawRect(RiseColors.Text.copy(alpha = 0.22f), tl, sz, style = Stroke(line))
            }
            if (day == ArchDay.LIT || day == ArchDay.EXCUSED) drawRect(RiseColors.Gold.copy(alpha = 0.35f), tl, sz, style = Stroke(line * 0.6f))
        }
    }
}

// ======================================================================= tiles

/** The cross between four star tiles, centred on a tile corner, in tile units ([u] px each, 40 to a tile). */
private fun crossPath(cx: Float, cy: Float, u: Float): Path {
    val pts = floatArrayOf(0f, -10f, 3f, -6f, 3f, -3f, 6f, -3f, 10f, 0f, 6f, 3f, 3f, 3f, 3f, 6f, 0f, 10f, -3f, 6f, -3f, 3f, -6f, 3f, -10f, 0f, -6f, -3f, -3f, -3f, -3f, -6f)
    return Path().apply {
        moveTo(cx + pts[0] * u, cy + pts[1] * u)
        var i = 2
        while (i < pts.size) { lineTo(cx + pts[i] * u, cy + pts[i + 1] * u); i += 2 }
        close()
    }
}

/**
 * One star-and-cross tile, as on the Wazir Khan Mosque: a cobalt star with a white heart and a saffron dot, and a
 * quarter of a turquoise cross in each corner, so tiles laid side by side complete the pattern.
 */
fun DrawScope.drawKashiTile(
    left: Float, top: Float, s: Float,
    star: Color = Palettes.Kashi.gold, cross: Color = Palettes.Kashi.pattern,
    ground: Color = Palettes.Kashi.nightDeep, dot: Color? = Palettes.Kashi.lit,
    /** Radius of the white heart in tile units (40 to a tile); wider to hold a number. */
    heart: Float = 7.5f,
) {
    val u = s / 40f
    clipRect(left, top, left + s, top + s) {
        drawRect(ground, Offset(left, top), Size(s, s))
        for (cx in floatArrayOf(0f, 40f)) for (cy in floatArrayOf(0f, 40f)) drawPath(crossPath(left + cx * u, top + cy * u, u), cross)
        val c = Offset(left + 20 * u, top + 20 * u)
        drawPath(starPath(c.x, c.y, (if (heart > 10f) 17.5f else 15f) * u), star)
        drawPath(starPath(c.x, c.y, heart * u), ground)
        if (dot != null) drawCircle(dot, 2.6f * u, c)
    }
}

/** A band of tiles [height] tall across [left]..[right], with cobalt rules above and below. */
fun DrawScope.drawKashiFrieze(left: Float, top: Float, right: Float, height: Float, rule: Float) {
    clipRect(left, top, right, top + height + 2 * rule) {
        var x = left - ((right - left) % height) / 2f
        while (x < right) {
            drawKashiTile(x, top + rule, height)
            x += height
        }
    }
    drawRect(Palettes.Kashi.gold, Offset(left, top), Size(right - left, rule))
    drawRect(Palettes.Kashi.gold, Offset(left, top + rule + height), Size(right - left, rule))
}

/** The sura-heading cartouche of a Mushaf: a long panel with pointed ends, [w] by [h] around [cx], [cy]. */
fun cartouchePath(cx: Float, cy: Float, w: Float, h: Float): Path {
    val sx = w / 52f
    val sy = h / 18f
    fun x(v: Float) = cx + (v - 29f) * sx
    fun y(v: Float) = cy + (v - 24f) * sy
    return Path().apply {
        moveTo(x(3f), y(24f))
        cubicTo(x(7f), y(24f), x(8f), y(15f), x(13f), y(15f))
        lineTo(x(45f), y(15f))
        cubicTo(x(50f), y(15f), x(51f), y(24f), x(55f), y(24f))
        cubicTo(x(51f), y(24f), x(50f), y(33f), x(45f), y(33f))
        lineTo(x(13f), y(33f))
        cubicTo(x(8f), y(33f), x(7f), y(24f), x(3f), y(24f))
        close()
    }
}

// ================================================================== the pishtaq

/**
 * The hero frame of the look in use, with tonight's moon ([moonAge]) or a lamp at the top and the content centred
 * below: a cusped arch with a jaali screen (Sandstone), an illuminated page with a sura cartouche (Mushaf), or a
 * tile panel under a frieze (Kashi).
 */
@Composable
fun ArchHero(
    modifier: Modifier = Modifier,
    moonAge: Float? = null,
    lamp: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = RiseColors.theme
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val k = maxWidth.value / 350f
        val top = when (theme) {
            ThemeId.SANDSTONE -> if (moonAge != null) 104 else if (lamp) 100 else 70
            ThemeId.MUSHAF -> 84
            ThemeId.KASHI -> if (moonAge != null) 98 else if (lamp) 100 else 56
        }
        val side = when (theme) {
            ThemeId.SANDSTONE -> 52
            ThemeId.MUSHAF -> 30
            ThemeId.KASHI -> 30
        }
        Box(
            Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val u = size.width / 350f
                    val h = size.height
                    when (theme) {
                        ThemeId.SANDSTONE -> {
                            val inner = cuspedArch(44 * u, 306 * u, 140 * u, 40 * u, h - 10.5f * u)
                            val innerClosed = cuspedArch(44 * u, 306 * u, 140 * u, 40 * u, h - 10.5f * u, close = true)
                            val outer = cuspedArch(36 * u, 314 * u, 140 * u, 30 * u, h - 10.5f * u)
                            val stars = listOf(Offset(31 * u, 31 * u), Offset(319 * u, 31 * u))
                            onDrawBehind {
                                drawRect(RiseColors.Card)
                                drawRect(RiseColors.Text, Offset(5.5f * u, 5.5f * u), Size(size.width - 11 * u, h - 11 * u), style = Stroke(1.5f * u))
                                drawRect(RiseColors.Gold.copy(alpha = 0.8f), Offset(10.5f * u, 10.5f * u), Size(size.width - 21 * u, h - 21 * u), style = Stroke(0.8f * u))
                                drawPath(outer, RiseColors.Gold.copy(alpha = 0.8f), style = Stroke(1f * u))
                                drawPath(innerClosed, RiseColors.NightDeep)
                                drawJaali(innerClosed, 20 * u, RiseColors.Text.copy(alpha = 0.085f), 0.8f * u)
                                drawPath(inner, RiseColors.Text, style = Stroke(1.6f * u))
                                stars.forEach {
                                    drawPath(starPath(it.x, it.y, 10 * u), RiseColors.Text, style = Stroke(1f * u))
                                    drawCircle(RiseColors.Gold, 2.4f * u, it)
                                }
                                if (moonAge != null) {
                                    drawMoon(Offset(175 * u, 78 * u), 14 * u, moonAge, RiseColors.MoonLit, RiseColors.MoonShade, RiseColors.Text.copy(alpha = 0.35f))
                                } else if (lamp) {
                                    drawLamp(175 * u, 50 * u, 0.95f * u, LampLook.LIT, chainFrom = 40 * u)
                                }
                            }
                        }
                        ThemeId.MUSHAF -> {
                            val cart = cartouchePath(175 * u, 44 * u, 210 * u, 38 * u)
                            onDrawBehind { drawIlluminatedPage(u, h, cart, moonAge, lamp) }
                        }
                        ThemeId.KASHI -> onDrawBehind { drawTilePanel(u, h, moonAge, lamp) }
                    }
                },
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = (side * k).dp, end = (side * k).dp, top = (top * k).dp, bottom = (28 * k).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}

/** Mushaf: gold and lapis rulings round a vellum page, rosettes at the corners and a lapis cartouche at the head. */
private fun DrawScope.drawIlluminatedPage(u: Float, h: Float, cart: Path, moonAge: Float?, lamp: Boolean) {
    val w = size.width
    val lapis = RiseColors.Gold
    val gold = RiseColors.Ornament
    drawRect(RiseColors.Card)
    fun frame(inset: Float, color: Color, width: Float) =
        drawRect(color, Offset(inset, inset), Size(w - 2 * inset, h - 2 * inset), style = Stroke(width))
    drawRect(RiseColors.NightDeep, Offset(11 * u, 11 * u), Size(w - 22 * u, h - 22 * u))
    frame(4 * u, lapis.copy(alpha = 0.85f), 0.8f * u)
    frame(7.5f * u, gold, 3f * u)
    frame(11 * u, lapis.copy(alpha = 0.85f), 0.8f * u)
    // A fine diamond lattice in the margin band, as gold tooling on a binding.
    listOf(Offset(7.5f * u, 7.5f * u), Offset(w - 7.5f * u, 7.5f * u), Offset(7.5f * u, h - 7.5f * u), Offset(w - 7.5f * u, h - 7.5f * u)).forEach {
        drawPath(starPath(it.x, it.y, 7 * u), gold)
        drawCircle(RiseColors.NightDeep, 2.2f * u, it)
    }
    // Side palmettes halfway down.
    listOf(7.5f * u, w - 7.5f * u).forEach { x ->
        drawPath(diamondPath(Offset(x, h / 2), 5 * u), gold)
        drawCircle(lapis, 1.6f * u, Offset(x, h / 2))
    }
    drawPath(cart, lapis)
    drawPath(cart, gold, style = Stroke(1.4f * u))
    val c = Offset(175 * u, 44 * u)
    drawCircle(RiseColors.NightDeep, 17 * u, c)
    drawCircle(gold, 17 * u, c, style = Stroke(1.4f * u))
    when {
        moonAge != null -> drawMoon(c, 12.5f * u, moonAge, RiseColors.MoonLit, RiseColors.MoonShade, RiseColors.LitEdge.copy(alpha = 0.5f))
        else -> {
            drawPath(starPath(c.x, c.y, 10 * u), gold)
            drawCircle(RiseColors.NightDeep, 3 * u, c)
            if (lamp) drawCircle(lapis, 1.6f * u, c)
        }
    }
    // Little gold buds on the cartouche's long sides.
    listOf(-62f, 62f).forEach { dx -> drawPath(diamondPath(Offset(c.x + dx * u, c.y), 3.2f * u), gold) }
}

/** Kashi: a white glaze panel under a frieze of star tiles, framed in cobalt with a turquoise line. */
private fun DrawScope.drawTilePanel(u: Float, h: Float, moonAge: Float?, lamp: Boolean) {
    val w = size.width
    val cobalt = RiseColors.Gold
    drawRect(RiseColors.NightDeep)
    drawRect(cobalt, Offset(1.5f * u, 1.5f * u), Size(w - 3 * u, h - 3 * u), style = Stroke(1.6f * u))
    drawRect(RiseColors.Pattern, Offset(6 * u, 6 * u), Size(w - 12 * u, h - 12 * u), style = Stroke(0.8f * u))
    drawKashiFrieze(6 * u, 6 * u, w - 6 * u, 28 * u, 1.6f * u)
    // A slim frieze along the foot.
    drawKashiFrieze(6 * u, h - 6 * u - 14 * u - 3.2f * u, w - 6 * u, 14 * u, 1.6f * u)
    val c = Offset(175 * u, 68 * u)
    when {
        moonAge != null -> drawMoon(c, 14 * u, moonAge, RiseColors.MoonLit, RiseColors.MoonShade, cobalt.copy(alpha = 0.45f))
        lamp -> drawLamp(175 * u, 52 * u, 0.95f * u, LampLook.LIT, chainFrom = 37 * u)
    }
}

/** A card whose top is a flattened cusped arch, for duas and celebrations. */
class ArchTopShape(private val rise: Dp = 44.dp, private val lobes: Int = 4) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        // Only Sandstone builds in arches; the paper and tile looks keep the panel square.
        if (RiseColors.theme != ThemeId.SANDSTONE) return Outline.Rectangle(Rect(Offset.Zero, size))
        val w = size.width
        // The outer cusps bulge past the jambs, so the arch springs from small shoulders set in from the edges.
        val inset = w * 0.075f
        val spring0 = (w - 2 * inset) * 0.56f
        val p = Path().apply { moveTo(0f, spring0) }
        cuspedArch(inset, w - inset, spring0, 0f, spring0, lobes, into = p)
        p.lineTo(w, spring0)
        val top = p.getBounds().top
        val k = with(density) { rise.toPx() } / (spring0 - top)
        p.transform(Matrix().apply { scale(1f, k) })
        p.translate(Offset(0f, -top * k))
        p.lineTo(w, size.height)
        p.lineTo(0f, size.height)
        p.close()
        return Outline.Generic(p)
    }
}

// ============================================================ small ornaments

/** Gold diamond between two marble rules, the divider of an illuminated page. */
@Composable
fun Fleuron(modifier: Modifier = Modifier, width: Dp = 120.dp) {
    Canvas(modifier.width(width).height(12.dp)) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = 4.dp.toPx()
        val line = RiseColors.Text.copy(alpha = 0.3f)
        drawLine(line, Offset(0f, c.y), Offset(c.x - r * 2, c.y), 1.dp.toPx())
        drawLine(line, Offset(c.x + r * 2, c.y), Offset(size.width, c.y), 1.dp.toPx())
        drawPath(diamondPath(c, r), RiseColors.Ornament)
    }
}

/**
 * A gold line that fills as time passes, with a diamond where we are.
 * Start and end are marked so the line reads as a journey, not a bar.
 */
@Composable
fun GoldRule(progress: Float, modifier: Modifier = Modifier, track: Color = RiseColors.Dim.copy(alpha = 0.45f)) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.fillMaxWidth().height(18.dp)) {
        val p = progress.coerceIn(0f, 1f)
        val y = size.height / 2
        val m = 6.dp.toPx()
        fun x(f: Float) = if (rtl) size.width - m - (size.width - 2 * m) * f else m + (size.width - 2 * m) * f
        drawLine(track, Offset(x(0f), y), Offset(x(1f), y), 1.dp.toPx())
        val fill = RiseColors.Lit
        val edge = RiseColors.LitEdge
        drawLine(fill, Offset(x(0f), y), Offset(x(p), y), 2.5.dp.toPx())
        drawPath(diamondPath(Offset(x(0f), y), 4.dp.toPx()), fill)
        drawPath(diamondPath(Offset(x(1f), y), 4.dp.toPx()), track.copy(alpha = 1f), style = Stroke(1.dp.toPx()))
        drawPath(diamondPath(Offset(x(p), y), 5.5.dp.toPx()), fill)
        if (RiseColors.light) drawPath(diamondPath(Offset(x(p), y), 5.5.dp.toPx()), edge, style = Stroke(1.dp.toPx()))
    }
}

/**
 * A badge medal: an eight-point star in the tier's colour around a line icon, on a niche-dark ground.
 * Without a colour it is locked: a faint outline.
 */
@Composable
fun Medallion(icon: ImageVector, color: Color?, modifier: Modifier = Modifier, size: Dp = 56.dp) {
    val rim = color ?: RiseColors.Muted.copy(alpha = 0.55f)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val c = Offset(this.size.width / 2, this.size.height / 2)
            val r = this.size.minDimension / 2 * 0.97f
            val star = starPath(c.x, c.y, r, r * 0.82f)
            drawPath(star, RiseColors.NightDeep)
            drawPath(star, rim, style = Stroke(if (color != null) 1.6.dp.toPx() else 1.dp.toPx()))
            drawCircle(rim.copy(alpha = if (color != null) 0.55f else 0.4f), r * 0.6f, c, style = Stroke(1.dp.toPx()))
        }
        Icon(icon, contentDescription = null, tint = if (color != null) color else RiseColors.Muted.copy(alpha = 0.7f), modifier = Modifier.size(size * 0.4f))
    }
}

/** A line icon in a small diamond-cornered frame: the replacement for emoji badges in lists. */
@Composable
fun IconTile(icon: ImageVector, modifier: Modifier = Modifier, tint: Color = RiseColors.Gold, size: Dp = 40.dp, filled: Boolean = false) {
    Box(
        modifier
            .size(size)
            .drawWithCache {
                val s = this.size
                val inset = 1.dp.toPx()
                onDrawBehind {
                    drawRect(if (filled) tint.copy(alpha = 0.16f) else RiseColors.NightDeep)
                    drawRect(tint.copy(alpha = 0.55f), Offset(inset / 2, inset / 2), Size(s.width - inset, s.height - inset), style = Stroke(inset))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

/** Two values side by side under a gold rule: "Sehri 5:18 · 70% done · Iftar 5:54". */
@Composable
fun RuleLabels(start: String, middle: String?, end: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(start, color = RiseColors.Dim, style = androidx.compose.material3.MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f), textAlign = TextAlign.Start, maxLines = 1)
        if (middle != null) {
            Text(middle, color = RiseColors.Text, style = androidx.compose.material3.MaterialTheme.typography.labelMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1)
        }
        Text(end, color = RiseColors.Dim, style = androidx.compose.material3.MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f), textAlign = TextAlign.End, maxLines = 1)
    }
}

/** Draws [block] translated, handy for the small canvases above. */
inline fun DrawScope.at(x: Float, y: Float, block: DrawScope.() -> Unit) = translate(x, y, block)
