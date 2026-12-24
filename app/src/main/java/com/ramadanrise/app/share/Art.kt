package com.ramadanrise.app.share

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.PathParser
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import com.ramadanrise.app.R
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.Lang
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The Sandstone look for images people share: red sandstone, marble inlay lines, gold, and the cusped
 * Mughal arch, drawn with the app's own fonts and line icons so a story looks like the app it came from.
 */
internal object Art {
    const val NIGHT = 0xFF331610.toInt()
    const val DEEP = 0xFF26100B.toInt()
    const val PANEL = 0xFF4A2116.toInt()
    const val MARBLE = 0xFFEFE6D6.toInt()
    const val DIM = 0xFFCDB4A0.toInt()
    const val MUTED = 0xFFB09682.toInt()
    const val GOLD = 0xFFE0B15A.toInt()
    const val JADE = 0xFF8DBE97.toInt()
    const val CARNELIAN = 0xFFF09A80.toInt()
    const val DAWN = 0xFFE0915E.toInt()
    const val SKY = 0xFFBCC8D4.toInt()

    enum class Face { HEADING, BODY, MEDIUM, BOLD, ITALIC, ARABIC }

    private class Fonts(
        val heading: Typeface, val body: Typeface, val medium: Typeface, val bold: Typeface,
        val italic: Typeface, val urdu: Typeface, val arabic: Typeface,
    )

    @Volatile private var fonts: Fonts? = null

    /** Loads the bundled fonts once; every drawing entry point calls this first. */
    fun init(ctx: Context) {
        if (fonts != null) return
        fun load(id: Int, fallback: Typeface) = runCatching { ResourcesCompat.getFont(ctx, id) }.getOrNull() ?: fallback
        fonts = Fonts(
            heading = load(R.font.marcellus_regular, Typeface.SERIF),
            body = load(R.font.alegreya_sans_regular, Typeface.DEFAULT),
            medium = load(R.font.alegreya_sans_medium, Typeface.DEFAULT),
            bold = load(R.font.alegreya_sans_bold, Typeface.DEFAULT_BOLD),
            italic = load(R.font.alegreya_sans_italic, Typeface.DEFAULT),
            urdu = load(R.font.gulzar_regular, Typeface.DEFAULT),
            arabic = load(R.font.amiri_regular, Typeface.SERIF),
        )
    }

    private val arabicScript = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\uFB50-\\uFDFF\\uFE70-\\uFEFF]")

    /** Urdu text goes in Nastaliq whatever face was asked for: none of the Latin fonts has the script. */
    fun isUrdu(text: String) = arabicScript.containsMatchIn(text)

    fun paint(size: Float, color: Int, face: Face = Face.BODY, text: String = ""): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        val f = fonts
        typeface = when {
            f == null -> if (face == Face.HEADING || face == Face.BOLD) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            face == Face.ARABIC -> f.arabic
            isUrdu(text) -> f.urdu
            face == Face.HEADING -> f.heading
            face == Face.MEDIUM -> f.medium
            face == Face.BOLD -> f.bold
            face == Face.ITALIC -> f.italic
            else -> f.body
        }
    }

    /** A wrapped, centred paragraph; Nastaliq needs its tall line box trimmed so lines don't drift apart. */
    fun layout(text: String, p: TextPaint, width: Int, spacing: Float = 1.18f): StaticLayout {
        val urdu = isUrdu(text) && p.typeface == fonts?.urdu
        return StaticLayout.Builder.obtain(text, 0, text.length, p, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, if (urdu) spacing * 0.62f else spacing)
            .setIncludePad(!urdu)
            .build()
    }

    /** Draws a centred paragraph at [top] across [canvasWidth] and returns its height. */
    fun block(c: Canvas, text: String, top: Float, size: Float, color: Int, face: Face = Face.BODY, width: Int, canvasWidth: Int, spacing: Float = 1.18f): Float {
        val l = layout(text, paint(size, color, face, text), width, spacing)
        c.withTranslation((canvasWidth - width) / 2f, top) { l.draw(this) }
        return l.height.toFloat()
    }

    fun centred(c: Canvas, text: String, x: Float, y: Float, size: Float, color: Int, face: Face = Face.BODY) {
        c.drawText(text, x, y, paint(size, color, face, text).apply { textAlign = Paint.Align.CENTER })
    }

    /** Small spaced capitals in gold, the label above a title (Urdu has no capitals and is left as it is). */
    fun eyebrow(c: Canvas, text: String, x: Float, y: Float, size: Float, color: Int = GOLD) {
        if (isUrdu(text)) {
            centred(c, text, x, y, size * 1.15f, color)
        } else {
            c.drawText(text.uppercase(), x, y, paint(size, color, Face.HEADING).apply { textAlign = Paint.Align.CENTER; letterSpacing = 0.14f })
        }
    }

    fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    fun stroke(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun withAlpha(color: Int, alpha: Float): Int = ((alpha * 255).toInt().coerceIn(0, 255) shl 24) or (color and 0xFFFFFF)

    // ------------------------------------------------------------ geometry

    fun starPath(cx: Float, cy: Float, outer: Float, inner: Float = outer * 0.7654f, points: Int = 8): Path = Path().apply {
        for (k in 0 until points * 2) {
            val a = Math.toRadians(-90.0 + k * 180.0 / points)
            val r = if (k % 2 == 0) outer else inner
            val x = cx + (r * cos(a)).toFloat()
            val y = cy + (r * sin(a)).toFloat()
            if (k == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    fun diamondPath(cx: Float, cy: Float, r: Float): Path = Path().apply {
        moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close()
    }

    /** The cusped Mughal arch (see ui/Ornaments.kt): jambs up to [spring], then [lobes] small arcs a side to [apex]. */
    fun cuspedArch(x0: Float, x1: Float, spring: Float, apex: Float, bottom: Float, lobes: Int = 4, bulge: Float = 1.08f, close: Boolean = true): Path {
        val cx = (x0 + x1) / 2f
        val h = spring - apex
        val c = ((cx * cx - x0 * x0) + h * h) / (2f * (cx - x0))
        val r = c - x0
        val a0 = PI.toFloat()
        var a1 = atan2(apex - spring, cx - c)
        if (a1 < 0f) a1 += (2 * PI).toFloat()
        val left = (0..lobes).map { i ->
            val a = a0 + (a1 - a0) * i / lobes
            floatArrayOf(c + r * cos(a), spring + r * sin(a))
        }
        val right = left.reversed().map { floatArrayOf(2 * cx - it[0], it[1]) }
        return Path().apply {
            moveTo(x0, bottom)
            lineTo(x0, spring)
            for (i in 0 until lobes) lobe(left[i], left[i + 1], bulge)
            for (i in 0 until lobes) lobe(right[i], right[i + 1], bulge)
            lineTo(x1, bottom)
            if (close) close()
        }
    }

    private fun Path.lobe(p: FloatArray, q: FloatArray, bulge: Float) {
        val dx = q[0] - p[0]
        val dy = q[1] - p[1]
        val chord = hypot(dx, dy)
        if (chord < 0.01f) return
        val rho = chord / 2f * bulge
        val d = sqrt(max(0f, rho * rho - chord * chord / 4f))
        val ux = dx / chord
        val uy = dy / chord
        val cx = (p[0] + q[0]) / 2f - uy * d
        val cy = (p[1] + q[1]) / 2f + ux * d
        val start = Math.toDegrees(atan2(p[1] - cy, p[0] - cx).toDouble()).toFloat()
        var sweep = Math.toDegrees(atan2(q[1] - cy, q[0] - cx).toDouble()).toFloat() - start
        while (sweep <= 0f) sweep += 360f
        arcTo(RectF(cx - rho, cy - rho, cx + rho, cy + rho), start, sweep, false)
    }

    /** A plain pointed arch (see ui/Ornaments.kt). */
    fun pointedArch(x0: Float, x1: Float, spring: Float, apex: Float, bottom: Float): Path {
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
            arcTo(RectF(c - r, spring - r, c + r, spring + r), 180f, aApex - 180f, false)
            arcTo(RectF(c2 - r, spring - r, c2 + r, spring + r), aStart, -aStart, false)
            lineTo(x1, bottom)
            close()
        }
    }

    /**
     * The thirty fasts as an arcade, as on the Today screen: gold arches for fasts kept, marble for excused,
     * carnelian outlines for missed, dashed for days not logged. Returns the height drawn.
     */
    fun arcade(c: Canvas, l: Float, r: Float, top: Float, marks: List<FastMark>, today: Int?, rtl: Boolean, perRow: Int = 15): Float {
        val cell = (r - l) / perRow
        val w = cell * 0.7f
        val h = w * 1.5f
        val g = w * 0.75f
        val line = 2.6f
        marks.forEachIndexed { i, mark ->
            val row = i / perRow
            val colRaw = i % perRow
            val col = if (rtl) perRow - 1 - colRaw else colRaw
            val x0 = l + col * cell + (cell - w) / 2f
            val y0 = top + row * (h + g)
            val p = pointedArch(x0, x0 + w, y0 + w * 0.62f, y0, y0 + h)
            val day = i + 1
            when {
                mark == FastMark.FASTED -> c.drawPath(p, fill(GOLD))
                mark == FastMark.EXCUSED -> c.drawPath(p, fill(withAlpha(MARBLE, 0.82f)))
                mark == FastMark.MISSED -> {
                    c.drawPath(p, fill(withAlpha(CARNELIAN, 0.16f)))
                    c.drawPath(p, stroke(withAlpha(CARNELIAN, 0.85f), line))
                }
                today != null && day == today -> {
                    c.drawPath(p, stroke(GOLD, line * 1.3f))
                    c.drawCircle(x0 + w / 2f, y0 + h * 0.6f, w * 0.14f, fill(GOLD))
                }
                today != null && day > today -> c.drawPath(p, stroke(withAlpha(MARBLE, 0.28f), line))
                else -> c.drawPath(p, stroke(withAlpha(DIM, 0.7f), line).apply { pathEffect = android.graphics.DashPathEffect(floatArrayOf(line * 2.5f, line * 2f), 0f) })
            }
        }
        val rows = (marks.size + perRow - 1) / perRow
        return rows * h + (rows - 1) * g
    }

    // ------------------------------------------------------------ ornaments

    /** The page: sandstone with a marble rule and a gold rule inset from the edge, and stars at the corners. */
    fun page(c: Canvas, w: Int, h: Int) {
        c.drawColor(NIGHT)
        c.drawRect(30f, 30f, w - 30f, h - 30f, stroke(withAlpha(MARBLE, 0.55f), 3f).apply { strokeCap = Paint.Cap.BUTT; strokeJoin = Paint.Join.MITER })
        c.drawRect(46f, 46f, w - 46f, h - 46f, stroke(withAlpha(GOLD, 0.8f), 2f).apply { strokeCap = Paint.Cap.BUTT; strokeJoin = Paint.Join.MITER })
        for ((x, y) in listOf(46f to 46f, w - 46f to 46f, 46f to h - 46f, w - 46f to h - 46f)) {
            c.drawPath(starPath(x, y, 15f), fill(GOLD))
            c.drawCircle(x, y, 5f, fill(NIGHT))
        }
    }

    /**
     * The big arched niche of the app's hero: a gold outer arch, a marble inner arch filled with dark stone and a
     * star jaali, stars in the spandrels, and (with [moonAge]) the moon as it is that night.
     */
    fun niche(c: Canvas, l: Float, r: Float, top: Float, bottom: Float, moonAge: Float? = null, lamp: Boolean = false) {
        val w = r - l
        val k = w / 278f
        val spring = top + 110f * k
        val outer = cuspedArch(l, r, spring, top, bottom)
        val inner = cuspedArch(l + 8f * k, r - 8f * k, spring, top + 10f * k, bottom)
        c.drawPath(outer, stroke(GOLD, 2.6f))
        c.drawPath(inner, fill(DEEP))
        c.withClip(inner) { jaali(this, RectF(l, top, r, bottom), 30f * k, withAlpha(MARBLE, 0.075f), 1.6f) }
        c.drawPath(inner, stroke(withAlpha(MARBLE, 0.9f), 3f))
        val cx = (l + r) / 2f
        when {
            moonAge != null -> moon(c, cx, top + 48f * k, 14f * k, moonAge)
            lamp -> lampShape(c, cx, top + 20f * k, 0.95f * k, lit = true, chainFrom = top + 10f * k)
        }
    }

    /** Stars in the two upper corners beside an arch. */
    fun spandrels(c: Canvas, l: Float, r: Float, y: Float, size: Float) {
        for (x in listOf(l, r)) {
            c.drawPath(starPath(x, y, size), stroke(GOLD, 2f))
            c.drawCircle(x, y, size * 0.28f, fill(GOLD))
        }
    }

    fun jaali(c: Canvas, area: RectF, cell: Float, color: Int, width: Float) {
        val p = stroke(color, width)
        var y = area.top - cell / 2
        while (y < area.bottom + cell) {
            var x = area.left - cell / 2
            while (x < area.right + cell) {
                c.drawPath(starPath(x, y, cell * 0.325f), p)
                val arm = cell * 0.175f
                c.drawLine(x, y - cell / 2, x, y - cell / 2 + arm, p)
                c.drawLine(x, y + cell / 2 - arm, x, y + cell / 2, p)
                c.drawLine(x - cell / 2, y, x - cell / 2 + arm, y, p)
                c.drawLine(x + cell / 2 - arm, y, x + cell / 2, y, p)
                x += cell
            }
            y += cell
        }
    }

    /** The moon at [age] days; a young or old crescent keeps a readable sliver. Lit on the right while waxing. */
    fun moon(c: Canvas, cx: Float, cy: Float, r: Float, age: Float) {
        val theta = 2.0 * PI * (age / 29.53)
        val waxing = theta <= PI
        val sign = if (waxing) 1f else -1f
        val k = min(cos(theta).toFloat(), 0.7f)
        c.drawCircle(cx, cy, r, fill(DEEP))
        val path = Path().apply {
            moveTo(cx, cy - r)
            arcTo(RectF(cx - r, cy - r, cx + r, cy + r), -90f, if (waxing) 180f else -180f, false)
            val steps = 28
            for (i in 0..steps) {
                val phi = Math.toRadians(90.0 - 180.0 * i / steps)
                lineTo(cx + sign * r * k * cos(phi).toFloat(), cy + r * sin(phi).toFloat())
            }
            close()
        }
        c.drawPath(path, fill(MARBLE))
        c.drawCircle(cx, cy, r, stroke(withAlpha(MARBLE, 0.35f), r * 0.06f))
    }

    /** A gold crescent and star, for places that need a moon whatever the date. */
    fun crescent(c: Canvas, cx: Float, cy: Float, r: Float, color: Int = GOLD) {
        val outer = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        val inner = Path().apply { addCircle(cx - r * 0.4f, cy - r * 0.2f, r * 0.85f, Path.Direction.CW) }
        outer.op(inner, Path.Op.DIFFERENCE)
        c.drawPath(outer, fill(color))
    }

    /** The qandeel lamp of the prayer row, in the share-image scale ([s] px per unit, 22 x 41 units). */
    fun lampShape(c: Canvas, cx: Float, top: Float, s: Float, lit: Boolean, color: Int = GOLD, chainFrom: Float? = null, glow: Boolean = lit) {
        val bodyTop = top + 3.5f * s
        val centreY = top + 18f * s
        if (chainFrom != null) c.drawLine(cx, chainFrom, cx, top, stroke(withAlpha(MARBLE, 0.5f), 0.9f * s))
        if (glow) {
            c.drawCircle(cx, centreY, 21f * s, fill(withAlpha(color, 0.13f)))
            c.drawCircle(cx, centreY, 15f * s, fill(withAlpha(color, 0.16f)))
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
        val paint = if (lit) fill(color) else stroke(color, 1.4f * s)
        c.drawPath(cap, paint)
        c.drawPath(shape, paint)
        val finial = Path().apply {
            moveTo(cx - 3f * s, top + 30f * s); lineTo(cx, top + 36f * s); lineTo(cx + 3f * s, top + 30f * s)
            moveTo(cx, top + 36f * s); lineTo(cx, top + 41f * s)
        }
        c.drawPath(finial, stroke(color, 1.2f * s))
        if (!lit) c.drawCircle(cx, centreY, 1.4f * s, fill(color))
    }

    /** Draws one of the app's line icons (24-unit grid) centred at ([cx], [cy]), [size] px across. */
    fun icon(c: Canvas, name: String, cx: Float, cy: Float, size: Float, color: Int) {
        val (d, w) = IconPaths.all[name] ?: IconPaths.all.getValue("Star")
        val path = PathParser.createPathFromPathData(d) ?: return
        val k = size / 24f
        path.transform(Matrix().apply { setScale(k, k); postTranslate(cx - size / 2, cy - size / 2) })
        c.drawPath(path, stroke(color, w * k))
    }

    /** An eight-point star medallion holding an icon; the badge of the app. */
    fun medallion(c: Canvas, cx: Float, cy: Float, r: Float, iconName: String, color: Int) {
        c.drawPath(starPath(cx, cy, r * 1.08f), fill(DEEP))
        c.drawPath(starPath(cx, cy, r * 1.08f), stroke(color, r * 0.045f))
        c.drawCircle(cx, cy, r * 0.62f, stroke(withAlpha(color, 0.55f), r * 0.025f))
        icon(c, iconName, cx, cy, r * 0.82f, color)
    }

    /** A marble rule broken by a gold diamond. */
    fun fleuron(c: Canvas, cx: Float, y: Float, half: Float) {
        val line = stroke(withAlpha(MARBLE, 0.35f), 2f)
        c.drawLine(cx - half, y, cx - 22f, y, line)
        c.drawLine(cx + 22f, y, cx + half, y, line)
        c.drawPath(diamondPath(cx, y, 9f), fill(GOLD))
    }

    /** A stone panel with an inlaid marble line. */
    fun panel(c: Canvas, l: Float, t: Float, r: Float, b: Float, lit: Boolean = false) {
        c.drawRoundRect(RectF(l, t, r, b), 8f, 8f, fill(if (lit) 0xFF5A2A1C.toInt() else PANEL))
        c.drawRect(l + 10f, t + 10f, r - 10f, b - 10f, stroke(withAlpha(if (lit) GOLD else MARBLE, if (lit) 0.55f else 0.16f), 2f).apply { strokeJoin = Paint.Join.MITER })
    }

    /** A gold line that fills to [frac], with a diamond at the point reached. */
    fun goldRule(c: Canvas, l: Float, r: Float, y: Float, frac: Float, rtl: Boolean = false) {
        val f = frac.coerceIn(0f, 1f)
        c.drawLine(l, y, r, y, stroke(withAlpha(DIM, 0.45f), 3f))
        val x = if (rtl) r - (r - l) * f else l + (r - l) * f
        if (rtl) c.drawLine(x, y, r, y, stroke(GOLD, 6f)) else c.drawLine(l, y, x, y, stroke(GOLD, 6f))
        c.drawPath(diamondPath(if (rtl) r else l, y, 9f), fill(GOLD))
        c.drawPath(diamondPath(if (rtl) l else r, y, 9f), stroke(DIM, 2.5f))
        c.drawPath(diamondPath(x, y, 15f), fill(GOLD))
    }

    /** The app's name, with the emblem above it from [top] (none when null), at the foot of every image. */
    fun signature(ctx: Context, c: Canvas, w: Int, h: Int, lang: Lang, tagline: String, top: Float? = h - 330f) {
        val cx = w / 2f
        if (top != null) {
            ContextCompat.getDrawable(ctx, R.drawable.ic_launcher_foreground)?.let {
                val s = 150
                it.setBounds((cx - s / 2).toInt(), top.toInt(), (cx + s / 2).toInt(), top.toInt() + s)
                it.draw(c)
            }
            centred(c, "Ramadan Rise", cx, top + 198f, 50f, MARBLE, Face.HEADING)
            centred(c, tagline, cx, top + 250f, 30f, DIM)
        } else {
            centred(c, "Ramadan Rise", cx, h - 118f, 46f, MARBLE, Face.HEADING)
            centred(c, tagline, cx, h - 70f, 28f, DIM)
        }
    }
}
