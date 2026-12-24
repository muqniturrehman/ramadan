package com.ramadanrise.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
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
