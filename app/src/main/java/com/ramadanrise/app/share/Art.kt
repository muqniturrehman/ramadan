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
import com.ramadanrise.app.core.ThemeId
import com.ramadanrise.app.core.Tier
import com.ramadanrise.app.ui.Palettes
import com.ramadanrise.app.ui.RiseColors
import com.ramadanrise.app.ui.tierColor
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The app's look, in the images people share: the same colours, frames, fonts and line icons as the screens, so a
 * story looks like the app it came from. Colours are read from the look in use each time an image is drawn:
 * the names are the roles they play in Sandstone (NIGHT is the page, GOLD the accent, MARBLE the text).
 */
internal object Art {
    private val pal get() = RiseColors.current
    val theme: ThemeId get() = pal.id
    val NIGHT: Int get() = pal.night.toArgb()
    val DEEP: Int get() = pal.nightDeep.toArgb()
    val PANEL: Int get() = pal.card.toArgb()
    val PANEL_HIGH: Int get() = pal.cardHigh.toArgb()
    val MARBLE: Int get() = pal.text.toArgb()
    val DIM: Int get() = pal.dim.toArgb()
    val MUTED: Int get() = pal.muted.toArgb()
    val GOLD: Int get() = pal.gold.toArgb()
    val JADE: Int get() = pal.mint.toArgb()
    val CARNELIAN: Int get() = pal.rose.toArgb()
    val DAWN: Int get() = pal.dawn.toArgb()
    val SKY: Int get() = pal.sky.toArgb()
    /** Frames, stars and dividers. */
    val ORNAMENT: Int get() = pal.ornament.toArgb()
    /** A lit lamp or a kept fast, and its edge on a light page. */
    val LIT: Int get() = pal.lit.toArgb()
    val LIT_EDGE: Int get() = pal.litEdge.toArgb()
    val INSCRIPTION: Int get() = pal.inscription.toArgb()
    val PATTERN: Int get() = pal.pattern.toArgb()
    val light: Boolean get() = pal.light

    /** A badge tier's colour, readable on this look's page. */
    fun tier(t: Tier): Int = tierColor(t).toArgb()

    enum class Face { HEADING, BODY, MEDIUM, BOLD, ITALIC, ARABIC }

    private class Fonts(
        val heading: Typeface, val body: Typeface, val medium: Typeface, val bold: Typeface,
        /** Null where the look's text face has no italic: quotes then slant the regular face. */
        val italic: Typeface?, val urdu: Typeface, val arabic: Typeface,
        val headingScale: Float = 1f, val bodyScale: Float = 1f,
    )

    private val fonts = java.util.concurrent.ConcurrentHashMap<ThemeId, Fonts>()

    /** Loads the look's bundled fonts once; every drawing entry point calls this first. */
    fun init(ctx: Context) {
        val id = theme
        if (fonts.containsKey(id)) return
        fun load(id: Int, fallback: Typeface) = runCatching { ResourcesCompat.getFont(ctx, id) }.getOrNull() ?: fallback
        val urdu = load(R.font.gulzar_regular, Typeface.DEFAULT)
        val arabic = load(R.font.amiri_regular, Typeface.SERIF)
        fonts[id] = when (id) {
            ThemeId.SANDSTONE -> Fonts(
                heading = load(R.font.marcellus_regular, Typeface.SERIF),
                body = load(R.font.alegreya_sans_regular, Typeface.DEFAULT),
                medium = load(R.font.alegreya_sans_medium, Typeface.DEFAULT),
                bold = load(R.font.alegreya_sans_bold, Typeface.DEFAULT_BOLD),
                italic = load(R.font.alegreya_sans_italic, Typeface.DEFAULT),
                urdu = urdu, arabic = arabic,
            )
            ThemeId.MUSHAF -> {
                val regular = load(R.font.markazi_regular, Typeface.SERIF)
                Fonts(
                    heading = load(R.font.markazi_semibold, Typeface.SERIF),
                    body = regular,
                    medium = load(R.font.markazi_medium, Typeface.SERIF),
                    bold = load(R.font.markazi_semibold, Typeface.SERIF),
                    italic = null,
                    urdu = urdu, arabic = arabic, headingScale = 1.1f, bodyScale = 1.17f,
                )
            }
            ThemeId.KASHI -> {
                val regular = load(R.font.readex_pro_regular, Typeface.DEFAULT)
                Fonts(
                    heading = load(R.font.reem_kufi_medium, Typeface.DEFAULT),
                    body = regular,
                    medium = load(R.font.readex_pro_medium, Typeface.DEFAULT),
                    bold = load(R.font.readex_pro_semibold, Typeface.DEFAULT_BOLD),
                    italic = null,
                    urdu = urdu, arabic = arabic, headingScale = 0.95f, bodyScale = 0.9f,
                )
            }
        }
    }

    private val arabicScript = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\uFB50-\\uFDFF\\uFE70-\\uFEFF]")

    /** Urdu text goes in Nastaliq whatever face was asked for: none of the Latin fonts has the script. */
    fun isUrdu(text: String) = arabicScript.containsMatchIn(text)

    fun paint(size: Float, color: Int, face: Face = Face.BODY, text: String = ""): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        val f = fonts[theme]
        val urdu = isUrdu(text) && face != Face.ARABIC
        textSize = size * when {
            f == null || urdu || face == Face.ARABIC -> 1f
            face == Face.HEADING -> f.headingScale
            else -> f.bodyScale
        }
        this.color = color
        typeface = when {
            f == null -> if (face == Face.HEADING || face == Face.BOLD) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            face == Face.ARABIC -> f.arabic
            isUrdu(text) -> f.urdu
            face == Face.HEADING -> f.heading
            face == Face.MEDIUM -> f.medium
            face == Face.BOLD -> f.bold
            face == Face.ITALIC -> f.italic ?: f.body.also { textSkewX = -0.2f }
            else -> f.body
        }
    }

    /** A wrapped, centred paragraph; Nastaliq needs its tall line box trimmed so lines don't drift apart. */
    fun layout(text: String, p: TextPaint, width: Int, spacing: Float = 1.18f): StaticLayout {
        val urdu = isUrdu(text) && p.typeface == fonts[theme]?.urdu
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
    fun eyebrow(c: Canvas, text: String, x: Float, y: Float, size: Float, color: Int = INSCRIPTION) {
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
     * The thirty fasts as on the Today screen, in the look in use: arches, gilded stars or tiles for fasts kept, a
     * calm colour for excused days, rose outlines for missed ones, dashed for days not logged. Returns the height.
     */
    fun arcade(c: Canvas, l: Float, r: Float, top: Float, marks: List<FastMark>, today: Int?, rtl: Boolean, perRow: Int = 15): Float {
        val cell = (r - l) / perRow
        val (w, h, g) = when (theme) {
            ThemeId.SANDSTONE -> (cell * 0.7f).let { Triple(it, it * 1.5f, it * 0.75f) }
            ThemeId.MUSHAF -> (cell * 0.92f).let { Triple(it, it, it * 0.3f) }
            ThemeId.KASHI -> (cell * 0.9f).let { Triple(it, it, cell * 0.1f) }
        }
        val line = 2.6f
        marks.forEachIndexed { i, mark ->
            val row = i / perRow
            val colRaw = i % perRow
            val col = if (rtl) perRow - 1 - colRaw else colRaw
            val x0 = l + col * cell + (cell - w) / 2f
            val y0 = top + row * (h + g)
            val day = i + 1
            val p = when (theme) {
                ThemeId.SANDSTONE -> pointedArch(x0, x0 + w, y0 + w * 0.62f, y0, y0 + h)
                ThemeId.MUSHAF -> starPath(x0 + w / 2f, y0 + h / 2f, w / 2f)
                ThemeId.KASHI -> Path().apply { addRect(x0, y0, x0 + w, y0 + h, Path.Direction.CW) }
            }
            when {
                mark == FastMark.FASTED -> when (theme) {
                    ThemeId.SANDSTONE -> c.drawPath(p, fill(GOLD))
                    ThemeId.MUSHAF -> {
                        c.drawPath(p, fill(LIT))
                        c.drawPath(p, stroke(LIT_EDGE, line * 0.8f))
                    }
                    ThemeId.KASHI -> kashiTile(c, x0, y0, w)
                }
                mark == FastMark.EXCUSED -> when (theme) {
                    ThemeId.SANDSTONE -> c.drawPath(p, fill(withAlpha(MARBLE, 0.82f)))
                    ThemeId.MUSHAF -> c.drawPath(p, fill(withAlpha(SKY, 0.85f)))
                    ThemeId.KASHI -> kashiTile(c, x0, y0, w, star = PATTERN, cross = withAlpha(PATTERN, 0.45f), dot = DEEP)
                }
                mark == FastMark.MISSED -> {
                    c.drawPath(p, fill(withAlpha(CARNELIAN, 0.14f)))
                    c.drawPath(p, stroke(withAlpha(CARNELIAN, 0.85f), line))
                }
                today != null && day == today -> {
                    c.drawPath(p, stroke(GOLD, line * 1.3f))
                    c.drawCircle(x0 + w / 2f, y0 + h * (if (theme == ThemeId.SANDSTONE) 0.6f else 0.5f), w * 0.13f, fill(GOLD))
                }
                today != null && day > today -> c.drawPath(p, stroke(withAlpha(MARBLE, if (light) 0.22f else 0.28f), line))
                else -> c.drawPath(p, stroke(withAlpha(DIM, 0.7f), line).apply { pathEffect = android.graphics.DashPathEffect(floatArrayOf(line * 2.5f, line * 2f), 0f) })
            }
        }
        val rows = (marks.size + perRow - 1) / perRow
        return rows * h + (rows - 1) * g
    }

    /** "Each fast lights an arch", in the words of the look in use. */
    fun arcadeCaption(lang: Lang): String = when (theme) {
        ThemeId.SANDSTONE -> if (lang == Lang.UR) "ہر روزہ ایک محراب روشن کرتا ہے" else "Each fast lights an arch"
        ThemeId.MUSHAF -> if (lang == Lang.UR) "ہر روزہ ایک ستارہ سنہرا کرتا ہے" else "Each fast gilds a star"
        ThemeId.KASHI -> if (lang == Lang.UR) "ہر روزہ ایک ٹائل جوڑتا ہے" else "Each fast lays a tile"
    }

    // ------------------------------------------------------------- tiles

    private fun crossPath(cx: Float, cy: Float, u: Float): Path {
        val pts = floatArrayOf(0f, -10f, 3f, -6f, 3f, -3f, 6f, -3f, 10f, 0f, 6f, 3f, 3f, 3f, 3f, 6f, 0f, 10f, -3f, 6f, -3f, 3f, -6f, 3f, -10f, 0f, -6f, -3f, -3f, -3f, -3f, -6f)
        return Path().apply {
            moveTo(cx + pts[0] * u, cy + pts[1] * u)
            var i = 2
            while (i < pts.size) { lineTo(cx + pts[i] * u, cy + pts[i + 1] * u); i += 2 }
            close()
        }
    }

    /** One star-and-cross tile of Lahore's kashi work, [s] px square (40 units to a tile). */
    fun kashiTile(c: Canvas, left: Float, top: Float, s: Float, star: Int = Palettes.Kashi.gold.toArgb(), cross: Int = Palettes.Kashi.pattern.toArgb(), ground: Int = Palettes.Kashi.nightDeep.toArgb(), dot: Int? = Palettes.Kashi.lit.toArgb()) {
        val u = s / 40f
        c.withClip(RectF(left, top, left + s, top + s)) {
            drawRect(left, top, left + s, top + s, fill(ground))
            for (cx in floatArrayOf(0f, 40f)) for (cy in floatArrayOf(0f, 40f)) drawPath(crossPath(left + cx * u, top + cy * u, u), fill(cross))
            drawPath(starPath(left + 20 * u, top + 20 * u, 15 * u), fill(star))
            drawPath(starPath(left + 20 * u, top + 20 * u, 7.5f * u), fill(ground))
            if (dot != null) drawCircle(left + 20 * u, top + 20 * u, 2.6f * u, fill(dot))
        }
    }

    /** A row of tiles [size] px tall across [l]..[r] at [top], with cobalt rules above and below. */
    fun frieze(c: Canvas, l: Float, r: Float, top: Float, size: Float, rule: Float = 4f) {
        val cobalt = Palettes.Kashi.gold.toArgb()
        c.withClip(RectF(l, top, r, top + size + 2 * rule)) {
            var x = l - ((r - l) % size) / 2f
            while (x < r) { kashiTile(this, x, top + rule, size); x += size }
        }
        c.drawRect(l, top, r, top + rule, fill(cobalt))
        c.drawRect(l, top + rule + size, r, top + 2 * rule + size, fill(cobalt))
    }

    /** The same band standing upright, for the sides of a frame. */
    fun friezeUp(c: Canvas, left: Float, t: Float, b: Float, size: Float, rule: Float = 4f) {
        val cobalt = Palettes.Kashi.gold.toArgb()
        c.withClip(RectF(left, t, left + size + 2 * rule, b)) {
            var y = t - ((b - t) % size) / 2f
            while (y < b) { kashiTile(this, left + rule, y, size); y += size }
        }
        c.drawRect(left, t, left + rule, b, fill(cobalt))
        c.drawRect(left + rule + size, t, left + 2 * rule + size, b, fill(cobalt))
    }

    /** The sura-heading cartouche of a Mushaf, [w] x [h] around ([cx], [cy]). */
    fun cartouche(cx: Float, cy: Float, w: Float, h: Float): Path {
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

    // ------------------------------------------------------------ ornaments

    /**
     * The page: sandstone with a marble and a gold rule and stars at the corners; paper inside gilded and lapis
     * rulings (Mushaf); or white glaze between tile friezes (Kashi).
     */
    fun page(c: Canvas, w: Int, h: Int) {
        when (theme) {
            ThemeId.SANDSTONE -> Unit
            ThemeId.MUSHAF -> {
                c.drawColor(NIGHT)
                val miter = { p: Paint -> p.apply { strokeCap = Paint.Cap.BUTT; strokeJoin = Paint.Join.MITER } }
                c.drawRect(26f, 26f, w - 26f, h - 26f, miter(stroke(withAlpha(GOLD, 0.8f), 2f)))
                c.drawRect(38f, 38f, w - 38f, h - 38f, miter(stroke(ORNAMENT, 9f)))
                c.drawRect(50f, 50f, w - 50f, h - 50f, miter(stroke(withAlpha(GOLD, 0.8f), 2f)))
                for ((x, y) in listOf(38f to 38f, w - 38f to 38f, 38f to h - 38f, w - 38f to h - 38f)) {
                    c.drawPath(starPath(x, y, 22f), fill(ORNAMENT))
                    c.drawCircle(x, y, 7f, fill(NIGHT))
                }
                for (y in listOf(h / 2f)) for (x in listOf(38f, w - 38f)) {
                    c.drawPath(diamondPath(x, y, 15f), fill(ORNAMENT))
                    c.drawCircle(x, y, 4.5f, fill(GOLD))
                }
                return
            }
            ThemeId.KASHI -> {
                c.drawColor(NIGHT)
                val s = 42f
                frieze(c, 0f, w.toFloat(), 0f, s, 4f)
                frieze(c, 0f, w.toFloat(), h - s - 8f, s, 4f)
                // Cobalt and turquoise lines down the sides, between the friezes.
                for (x in listOf(14f, w - 14f)) c.drawLine(x, s + 8f, x, h - s - 8f, stroke(withAlpha(GOLD, 0.6f), 2.5f).apply { strokeCap = Paint.Cap.BUTT })
                for (x in listOf(24f, w - 24f)) c.drawLine(x, s + 8f, x, h - s - 8f, stroke(withAlpha(PATTERN, 0.7f), 1.5f).apply { strokeCap = Paint.Cap.BUTT })
                return
            }
        }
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
        val cx = (l + r) / 2f
        when (theme) {
            ThemeId.SANDSTONE -> Unit
            ThemeId.MUSHAF -> {
                // An illuminated panel: gilded and lapis rulings, and a lapis cartouche holding the moon or a star.
                c.drawRect(l, top, r, bottom, fill(DEEP))
                val miter = { p: Paint -> p.apply { strokeCap = Paint.Cap.BUTT; strokeJoin = Paint.Join.MITER } }
                c.drawRect(l, top, r, bottom, miter(stroke(ORNAMENT, 6f)))
                c.drawRect(l + 12f, top + 12f, r - 12f, bottom - 12f, miter(stroke(withAlpha(GOLD, 0.75f), 2f)))
                val cy = top + 44f * k
                val cart = cartouche(cx, cy, w * 0.72f, 36f * k)
                c.drawPath(cart, fill(GOLD))
                c.drawPath(cart, stroke(ORNAMENT, 3f))
                c.drawCircle(cx, cy, 17f * k, fill(DEEP))
                c.drawCircle(cx, cy, 17f * k, stroke(ORNAMENT, 3f))
                if (moonAge != null) moon(c, cx, cy, 12.5f * k, moonAge)
                else {
                    c.drawPath(starPath(cx, cy, 12f * k), fill(ORNAMENT))
                    c.drawCircle(cx, cy, 3.5f * k, fill(DEEP))
                }
                for (dx in listOf(-70f, 70f)) c.drawPath(diamondPath(cx + dx * k, cy, 4.5f * k), fill(ORNAMENT))
                return
            }
            ThemeId.KASHI -> {
                // A white glaze panel under a frieze of tiles, framed in cobalt and turquoise.
                c.drawRect(l, top, r, bottom, fill(DEEP))
                val tile = 22f * k
                frieze(c, l, r, top, tile, 4f)
                c.drawRect(l, top, r, bottom, stroke(GOLD, 4f).apply { strokeJoin = Paint.Join.MITER })
                c.drawRect(l + 10f, top + 10f, r - 10f, bottom - 10f, stroke(PATTERN, 2f).apply { strokeJoin = Paint.Join.MITER })
                when {
                    moonAge != null -> moon(c, cx, top + 44f * k, 12f * k, moonAge)
                    lamp -> lampShape(c, cx, top + tile + 11f + 3f * k, 0.8f * k, lit = true, chainFrom = top + tile + 8f)
                }
                return
            }
        }
        val spring = top + 110f * k
        val outer = cuspedArch(l, r, spring, top, bottom)
        val inner = cuspedArch(l + 8f * k, r - 8f * k, spring, top + 10f * k, bottom)
        c.drawPath(outer, stroke(GOLD, 2.6f))
        c.drawPath(inner, fill(DEEP))
        c.withClip(inner) { jaali(this, RectF(l, top, r, bottom), 30f * k, withAlpha(MARBLE, 0.075f), 1.6f) }
        c.drawPath(inner, stroke(withAlpha(MARBLE, 0.9f), 3f))
        when {
            moonAge != null -> moon(c, cx, top + 48f * k, 14f * k, moonAge)
            lamp -> lampShape(c, cx, top + 20f * k, 0.95f * k, lit = true, chainFrom = top + 10f * k)
        }
    }

    /** Stars in the two upper corners beside an arch (Sandstone only: the other looks have no arch). */
    fun spandrels(c: Canvas, l: Float, r: Float, y: Float, size: Float) {
        if (theme != ThemeId.SANDSTONE) return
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
        c.drawCircle(cx, cy, r, fill(pal.moonShade.toArgb()))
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
        c.drawPath(path, fill(pal.moonLit.toArgb()))
        c.drawCircle(cx, cy, r, stroke(withAlpha(if (light) LIT_EDGE else MARBLE, 0.4f), r * 0.06f))
    }

    /** A gold crescent and star, for places that need a moon whatever the date. */
    fun crescent(c: Canvas, cx: Float, cy: Float, r: Float, color: Int = GOLD) {
        val outer = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        val inner = Path().apply { addCircle(cx - r * 0.4f, cy - r * 0.2f, r * 0.85f, Path.Direction.CW) }
        outer.op(inner, Path.Op.DIFFERENCE)
        c.drawPath(outer, fill(color))
    }

    /** The qandeel lamp of the prayer row, in the share-image scale ([s] px per unit, 22 x 41 units). */
    fun lampShape(c: Canvas, cx: Float, top: Float, s: Float, lit: Boolean, color: Int = LIT, chainFrom: Float? = null, glow: Boolean = lit) {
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
        if (lit && light && color == LIT) {
            c.drawPath(cap, stroke(LIT_EDGE, 0.9f * s))
            c.drawPath(shape, stroke(LIT_EDGE, 0.9f * s))
        }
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
    fun medallion(c: Canvas, cx: Float, cy: Float, r: Float, iconName: String, color: Int, ground: Int = DEEP) {
        c.drawPath(starPath(cx, cy, r * 1.08f), fill(ground))
        c.drawPath(starPath(cx, cy, r * 1.08f), stroke(color, r * 0.045f))
        c.drawCircle(cx, cy, r * 0.62f, stroke(withAlpha(color, 0.55f), r * 0.025f))
        icon(c, iconName, cx, cy, r * 0.82f, color)
    }

    /** A marble rule broken by a gold diamond. */
    fun fleuron(c: Canvas, cx: Float, y: Float, half: Float) {
        val line = stroke(withAlpha(MARBLE, 0.35f), 2f)
        c.drawLine(cx - half, y, cx - 22f, y, line)
        c.drawLine(cx + 22f, y, cx + half, y, line)
        c.drawPath(diamondPath(cx, y, 9f), fill(ORNAMENT))
    }

    /** A panel with the look's frame: a marble inlay, a gilded ruling, or grout with glazed corner squares. */
    fun panel(c: Canvas, l: Float, t: Float, r: Float, b: Float, lit: Boolean = false) {
        when (theme) {
            ThemeId.SANDSTONE -> {
                c.drawRoundRect(RectF(l, t, r, b), 8f, 8f, fill(if (lit) PANEL_HIGH else PANEL))
                c.drawRect(l + 10f, t + 10f, r - 10f, b - 10f, stroke(withAlpha(if (lit) GOLD else MARBLE, if (lit) 0.55f else 0.16f), 2f).apply { strokeJoin = Paint.Join.MITER })
            }
            ThemeId.MUSHAF -> {
                c.drawRect(l, t, r, b, fill(DEEP))
                c.drawRect(l, t, r, b, stroke(withAlpha(MARBLE, 0.14f), 2f).apply { strokeJoin = Paint.Join.MITER })
                c.drawRect(l + 9f, t + 9f, r - 9f, b - 9f, stroke(withAlpha(ORNAMENT, if (lit) 1f else 0.7f), if (lit) 4f else 2.5f).apply { strokeJoin = Paint.Join.MITER })
            }
            ThemeId.KASHI -> {
                c.drawRect(l, t, r, b, fill(DEEP))
                c.drawRect(l + 1.5f, t + 1.5f, r - 1.5f, b - 1.5f, stroke(if (lit) GOLD else withAlpha(MARBLE, 0.18f), if (lit) 4f else 2.5f).apply { strokeJoin = Paint.Join.MITER })
                val sq = 13f
                for ((x, y) in listOf(l to t, r - sq to t, l to b - sq, r - sq to b - sq)) c.drawRect(x, y, x + sq, y + sq, fill(if (lit) LIT else withAlpha(GOLD, 0.55f)))
            }
        }
    }

    /** A gold line that fills to [frac], with a diamond at the point reached. */
    fun goldRule(c: Canvas, l: Float, r: Float, y: Float, frac: Float, rtl: Boolean = false) {
        val f = frac.coerceIn(0f, 1f)
        c.drawLine(l, y, r, y, stroke(withAlpha(DIM, 0.45f), 3f))
        val x = if (rtl) r - (r - l) * f else l + (r - l) * f
        val gold = LIT
        if (rtl) c.drawLine(x, y, r, y, stroke(gold, 6f)) else c.drawLine(l, y, x, y, stroke(gold, 6f))
        c.drawPath(diamondPath(if (rtl) r else l, y, 9f), fill(gold))
        c.drawPath(diamondPath(if (rtl) l else r, y, 9f), stroke(DIM, 2.5f))
        c.drawPath(diamondPath(x, y, 15f), fill(gold))
        if (light) c.drawPath(diamondPath(x, y, 15f), stroke(LIT_EDGE, 2.5f))
    }

    /** The app's name, with the emblem above it from [top] (none when null), at the foot of every image. */
    fun signature(ctx: Context, c: Canvas, w: Int, h: Int, lang: Lang, tagline: String, top: Float? = h - 330f) {
        val cx = w / 2f
        if (top != null) {
            if (light) {
                // The icon stays in sandstone in every look; on paper or glaze it sits on its own tile.
                val half = 50f
                c.drawRoundRect(RectF(cx - half, top + 75f - half, cx + half, top + 75f + half), 24f, 24f, fill(Palettes.Sandstone.card.toArgb()))
            }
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
