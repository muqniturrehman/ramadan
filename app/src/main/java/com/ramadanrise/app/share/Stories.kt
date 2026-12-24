package com.ramadanrise.app.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import androidx.compose.ui.graphics.toArgb
import com.ramadanrise.app.ui.Palettes
import com.ramadanrise.app.core.ThemeId
import com.ramadanrise.app.core.Badge
import com.ramadanrise.app.core.BadgeStats
import com.ramadanrise.app.core.Certificate
import com.ramadanrise.app.core.DayBook
import com.ramadanrise.app.core.Dua
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.PrayerMark
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.Tier
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.share.Art.Face
import com.ramadanrise.app.share.ShareCards.W
import com.ramadanrise.app.share.ShareCards.tx
import com.ramadanrise.app.ui.glyphName
import java.time.LocalDate

/**
 * 9:16 images for Instagram and WhatsApp stories (1080 x 1920), and printable certificates, in the app's
 * Sandstone look. Every image carries the app's name: that is how a seasonal app spreads without paid marketing.
 */
object Stories {
    const val H = 1920

    private fun tagline(lang: Lang) = tx(lang, "Prayer & fasting tracker · duas · Sehri alarm", "نماز و روزہ ٹریکر · دعائیں · سحری الارم")

    private fun start(ctx: Context): Pair<Bitmap, Canvas> {
        Art.init(ctx)
        val bmp = createBitmap(W, H)
        val c = Canvas(bmp)
        Art.page(c, W, H)
        return bmp to c
    }

    /** Today's five prayers as lamps, with the prayer and fasting streaks. */
    fun prayerDay(
        ctx: Context, lang: Lang, date: LocalDate, book: DayBook, prayerStreak: Int,
        ramadanDay: Int?, fastStreak: Int, hijriYear: Int,
    ): Bitmap {
        val (bmp, c) = start(ctx)
        val l = 100f
        val r = W - 100f
        val top = 130f
        val k = (r - l) / 278f
        Art.niche(c, l, r, top, 1210f, moonAge = ramadanDay?.toFloat())
        Art.spandrels(c, l + 30f, r - 30f, top + 34f, 16f)
        val heading = if (ramadanDay != null) tx(lang, "Ramadan $hijriYear · Day $ramadanDay", "رمضان $hijriYear · $ramadanDay رمضان")
        else Fmt.date(date, lang, "EEEE, d MMMM")
        var y = top + (if (ramadanDay != null) 62f * k + 70f else 60f * k)
        Art.eyebrow(c, heading, W / 2f, y, 32f)
        y += 82f
        Art.centred(c, tx(lang, "My prayers today", "آج کی میری نمازیں"), W / 2f, y, 64f, Art.MARBLE, Face.HEADING)
        val done = book.prayedOn(date)
        y += 200f
        Art.centred(c, "$done/5", W / 2f, y, 190f, Art.GOLD, Face.HEADING)
        y += 70f
        Art.centred(c, if (done == 5) tx(lang, "Alhamdulillah!", "الحمدللہ!") else tx(lang, "prayers", "نمازیں"), W / 2f, y, 44f, Art.DIM)

        // Five lamps on a beam; Urdu reads right to left, so Fajr hangs on the right.
        val beam = y + 70f
        c.drawLine(l + 90f, beam, r - 90f, beam, Art.stroke(Art.withAlpha(Art.MARBLE, 0.55f), 2.5f))
        val gap = 150f
        val x0 = W / 2f - gap * 2
        Salah.entries.forEachIndexed { i, salah ->
            val x = x0 + (if (lang == Lang.UR) 4 - i else i) * gap
            val mark = book.mark(date, salah)
            val color = when (mark) {
                PrayerMark.JAMAAT -> Art.JADE
                PrayerMark.LATE -> Art.DAWN
                PrayerMark.EXCUSED -> Art.SKY
                PrayerMark.MISSED -> Art.CARNELIAN
                else -> if (mark.prayed) Art.LIT else Art.withAlpha(Art.MARBLE, 0.45f)
            }
            Art.lampShape(c, x, beam + 26f, 3.6f, lit = mark.prayed, color = color, chainFrom = beam)
            Art.centred(c, salah.label.get(lang), x, beam + 26f + 41f * 3.6f + 52f, 32f, if (mark.prayed) Art.MARBLE else Art.DIM, if (mark.prayed) Face.MEDIUM else Face.BODY)
        }

        val pt = 1270f
        Art.panel(c, 100f, pt, 525f, pt + 230f)
        Art.panel(c, 555f, pt, 980f, pt + 230f)
        Art.icon(c, "Flame", 312f, pt + 60f, 52f, Art.GOLD)
        Art.centred(c, "$prayerStreak", 312f, pt + 155f, 72f, Art.MARBLE, Face.HEADING)
        Art.centred(c, tx(lang, "day prayer streak", "دن سے مسلسل نماز"), 312f, pt + 202f, 30f, Art.DIM)
        if (ramadanDay != null) {
            Art.icon(c, "Crescent", 767f, pt + 60f, 52f, Art.GOLD)
            Art.centred(c, "$fastStreak", 767f, pt + 155f, 72f, Art.MARBLE, Face.HEADING)
            Art.centred(c, tx(lang, "day fasting streak", "دن سے مسلسل روزے"), 767f, pt + 202f, 30f, Art.DIM)
        } else {
            val week = (0L..6L).count { book.complete(date.minusDays(it)) }
            Art.icon(c, "Star", 767f, pt + 60f, 52f, Art.GOLD)
            Art.centred(c, "$week/7", 767f, pt + 155f, 72f, Art.MARBLE, Face.HEADING)
            Art.centred(c, tx(lang, "perfect days this week", "اس ہفتے مکمل دن"), 767f, pt + 202f, 30f, Art.DIM)
        }
        Art.signature(ctx, c, W, H, lang, tagline(lang))
        return bmp
    }

    /** A big streak number under a lamp, to show off. */
    fun streak(ctx: Context, lang: Lang, days: Int, label: Tx, best: Int): Bitmap {
        val (bmp, c) = start(ctx)
        val l = 130f
        val r = W - 130f
        Art.niche(c, l, r, 170f, 1180f, lamp = true)
        Art.spandrels(c, l + 30f, r - 30f, 204f, 16f)
        Art.icon(c, "Flame", W / 2f, 560f, 120f, Art.GOLD)
        Art.centred(c, "$days", W / 2f, 900f, 280f, Art.GOLD, Face.HEADING)
        Art.block(c, label.get(lang), 950f, 52f, Art.MARBLE, Face.HEADING, width = 660, canvasWidth = W)
        if (best > days) Art.centred(c, tx(lang, "Best: $best days", "بہترین: $best دن"), W / 2f, 1120f, 38f, Art.DIM)
        Art.fleuron(c, W / 2f, 1260f, 200f)
        Art.block(
            c, tx(lang, "“The most beloved deeds to Allah are the most regular, even if small.”\n— Sahih al-Bukhari 6464", "”اللہ کو سب سے محبوب وہ عمل ہے جو پابندی سے ہو، چاہے تھوڑا ہو۔“\n— صحیح بخاری 6464"),
            1310f, 40f, Art.DIM, Face.ITALIC, width = W - 240, canvasWidth = W,
        )
        Art.signature(ctx, c, W, H, lang, tagline(lang))
        return bmp
    }

    /** A badge tier just earned: the badge's medallion in the tier's colour. */
    fun badge(ctx: Context, lang: Lang, badge: Badge, tier: Tier, stats: BadgeStats): Bitmap {
        val (bmp, c) = start(ctx)
        val color = Art.tier(tier)
        Art.eyebrow(c, tx(lang, "Badge unlocked", "بیج حاصل"), W / 2f, 300f, 40f)
        Art.fleuron(c, W / 2f, 350f, 170f)
        // Rays of small diamonds around the medallion.
        for (i in 0 until 16) {
            val a = Math.toRadians(i * 22.5)
            val rr = if (i % 2 == 0) 345f else 320f
            c.drawPath(Art.diamondPath(W / 2f + (rr * Math.cos(a)).toFloat(), 760f + (rr * Math.sin(a)).toFloat(), if (i % 2 == 0) 10f else 6f), Art.fill(Art.withAlpha(color, 0.8f)))
        }
        Art.medallion(c, W / 2f, 760f, 250f, glyphName(badge.emoji), color)
        // The tier on a cartouche.
        val label = tier.label.get(lang)
        val p = Art.paint(38f, Art.DEEP, Face.HEADING, label).apply { textAlign = Paint.Align.CENTER; if (!Art.isUrdu(label)) letterSpacing = 0.16f }
        val text = if (Art.isUrdu(label)) label else label.uppercase()
        val tw = p.measureText(text) + 90f
        c.drawRect(W / 2f - tw / 2, 1120f, W / 2f + tw / 2, 1190f, Art.fill(color))
        c.drawRect(W / 2f - tw / 2 + 7f, 1127f, W / 2f + tw / 2 - 7f, 1183f, Art.stroke(Art.withAlpha(Art.DEEP, 0.5f), 2f))
        c.drawText(text, W / 2f, 1169f, p)
        Art.block(c, badge.title.get(lang), 1240f, 72f, Art.MARBLE, Face.HEADING, width = W - 200, canvasWidth = W)
        Art.block(c, badge.measure.get(lang) + " · " + Fmt.num(badge.value(stats)), 1350f, 40f, Art.DIM, width = W - 200, canvasWidth = W)
        Art.signature(ctx, c, W, H, lang, tagline(lang))
        return bmp
    }

    /** A dua in the mihrab: title, the Arabic under a lamp, its meaning, virtue and source. */
    fun dua(ctx: Context, lang: Lang, dua: Dua): Bitmap {
        val (bmp, c) = start(ctx)
        val width = W - 260
        Art.eyebrow(c, dua.cat.label.get(lang), W / 2f, 150f, 30f)
        val title = dua.title.get(lang)
        val titleH = Art.block(c, title, 175f, 54f, Art.MARBLE, Face.HEADING, width = W - 200, canvasWidth = W, spacing = 1.05f)

        val meaning = dua.meaning.get(lang)
        val virtue = dua.virtue?.get(lang)
        val source = dua.source.get(lang)
        val nicheTop = 175f + titleH + 40f
        val floor = H - 370f
        // Shrink the Arabic and the meaning together until everything fits above the signature.
        var s = 1f
        fun arabicH(k: Float) = Art.layout(dua.arabic, Art.paint(64f * k, Art.MARBLE, Face.ARABIC), width - 60, 1.5f).height
        fun meaningH(k: Float) = Art.layout(meaning, Art.paint(40f * k, Art.MARBLE, text = meaning), width, 1.2f).height
        fun virtueH(k: Float) = if (virtue == null) 0 else Art.layout(virtue, Art.paint(32f * k, Art.GOLD, text = virtue), width - 60, 1.18f).height + 110
        fun total(k: Float) = 230f + arabicH(k) + 90f + 60f + meaningH(k) + 40f + virtueH(k)
        while (s > 0.55f && nicheTop + total(s) > floor) s -= 0.05f
        // A last line of one word looks unfinished: set the Arabic a little smaller (at most 15%) to pull it up.
        fun lonelyLastWord(k: Float): Boolean {
            val l = Art.layout(dua.arabic, Art.paint(64f * k, Art.MARBLE, Face.ARABIC), width - 60, 1.5f)
            if (l.lineCount < 2) return false
            return !dua.arabic.substring(l.getLineStart(l.lineCount - 1), l.getLineEnd(l.lineCount - 1)).trim().contains(' ')
        }
        var ak = s
        while (lonelyLastWord(ak) && ak > s * 0.85f) ak -= 0.03f
        if (lonelyLastWord(ak)) ak = s
        val nicheBottom = nicheTop + 230f + arabicH(ak) + 90f
        Art.niche(c, 90f, W - 90f, nicheTop, nicheBottom, lamp = true)
        var y = nicheTop + 230f
        y += Art.block(c, dua.arabic, y, 64f * ak, Art.MARBLE, Face.ARABIC, width = width - 60, canvasWidth = W, spacing = 1.5f)
        Art.eyebrow(c, source, W / 2f, y + 52f, 26f)
        y = nicheBottom + 60f
        y += Art.block(c, meaning, y, 40f * s, Art.MARBLE, width = width, canvasWidth = W, spacing = 1.2f)
        if (virtue != null) {
            y += 50f
            Art.fleuron(c, W / 2f, y, 140f)
            y += 40f
            Art.block(c, virtue, y, 32f * s, Art.GOLD, width = width - 60, canvasWidth = W)
        }
        Art.signature(ctx, c, W, H, lang, tagline(lang))
        return bmp
    }

    /** End-of-Ramadan summary for stories. */
    fun journey(ctx: Context, lang: Lang, hijriYear: Int, stats: BadgeStats, fastGoal: Int, quranGoal: Int, badgesEarned: Int): Bitmap {
        val (bmp, c) = start(ctx)
        val l = 130f
        val r = W - 130f
        Art.niche(c, l, r, 150f, 900f, moonAge = 14f)
        Art.spandrels(c, l + 30f, r - 30f, 184f, 16f)
        Art.eyebrow(c, tx(lang, "Ramadan $hijriYear", "رمضان $hijriYear"), W / 2f, 420f, 32f)
        Art.centred(c, tx(lang, "My Ramadan", "میرا رمضان"), W / 2f, 505f, 72f, Art.MARBLE, Face.HEADING)
        Art.centred(c, "${stats.fasted}", W / 2f, 700f, 170f, Art.GOLD, Face.HEADING)
        Art.centred(c, tx(lang, "fasts of $fastGoal", "$fastGoal میں سے روزے"), W / 2f, 765f, 40f, Art.DIM)
        Art.goldRule(c, 260f, W - 260f, 830f, stats.fasted / fastGoal.coerceAtLeast(1).toFloat(), rtl = lang == Lang.UR)
        val tiles = listOf(
            "Book" to tx(lang, "${stats.quranJuz}/$quranGoal juz", "${stats.quranJuz}/$quranGoal پارے"),
            "NightStar" to tx(lang, "${stats.taraweeh} Taraweeh", "${stats.taraweeh} تراویح"),
            "Dome" to tx(lang, "${stats.prayed} prayers", "${stats.prayed} نمازیں"),
            "Beads" to tx(lang, "${Fmt.num(stats.dhikr)} dhikr", "${Fmt.num(stats.dhikr)} اذکار"),
            "Heart" to tx(lang, "${stats.charityDays} days of charity", "${stats.charityDays} دن صدقہ"),
            "Medal" to tx(lang, "$badgesEarned badges", "$badgesEarned بیج"),
        )
        val rtl = lang == Lang.UR
        tiles.forEachIndexed { i, (iconName, text) ->
            val col = if (rtl) 1 - i % 2 else i % 2
            val row = i / 2
            val tl = 100f + col * 450f
            val tt = 960f + row * 190f
            Art.panel(c, tl, tt, tl + 430f, tt + 165f)
            val iconX = if (rtl) tl + 430f - 75f else tl + 75f
            Art.icon(c, iconName, iconX, tt + 82f, 50f, Art.GOLD)
            val p = Art.paint(36f, Art.MARBLE, Face.MEDIUM, text).apply { textAlign = if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT }
            c.drawText(text, if (rtl) tl + 430f - 135f else tl + 135f, tt + 95f, p)
        }
        Art.signature(ctx, c, W, H, lang, tagline(lang))
        return bmp
    }

    // ------------------------------------------------------------- certificate

    const val CW = 1240
    const val CH = 1754

    /** A certificate is always printed on paper; each look gives it its own inks and band. */
    private class CertInks(val paper: Int, val ink: Int, val brown: Int, val gold: Int, val band: Int)

    private val inks: CertInks
        get() = when (Art.theme) {
            ThemeId.SANDSTONE -> CertInks(0xFFF5EFE4.toInt(), 0xFF3A1A12.toInt(), 0xFF7A4A32.toInt(), 0xFFB8862E.toInt(), 0xFF5A2A1C.toInt())
            ThemeId.MUSHAF -> CertInks(0xFFF8F1E1.toInt(), 0xFF1F1A14.toInt(), 0xFF5A4D3B.toInt(), 0xFFA47F2C.toInt(), 0xFF1E3A6E.toInt())
            ThemeId.KASHI -> CertInks(0xFFFBFAF6.toInt(), 0xFF14213D.toInt(), 0xFF4A5670.toInt(), 0xFF1D3C8F.toInt(), 0xFF1D3C8F.toInt())
        }

    private fun certQuote(cert: Certificate): Tx = when (cert) {
        Certificate.RAMADAN -> Tx(
            "“Whoever fasts Ramadan out of faith and hoping for reward, his past sins are forgiven.” — Sahih al-Bukhari 38",
            "”جس نے ایمان اور ثواب کی نیت سے رمضان کے روزے رکھے، اس کے پچھلے گناہ معاف کر دیے گئے۔“ — صحیح بخاری 38",
        )
        Certificate.KHATAM -> Tx(
            "“The best of you are those who learn the Quran and teach it.” — Sahih al-Bukhari 5027",
            "”تم میں سب سے بہتر وہ ہے جو قرآن سیکھے اور سکھائے۔“ — صحیح بخاری 5027",
        )
        Certificate.TARAWEEH -> Tx(
            "“Whoever stands in prayer in Ramadan out of faith and hoping for reward, his past sins are forgiven.” — Sahih al-Bukhari 37",
            "”جو رمضان میں ایمان اور ثواب کی نیت سے قیام کرے، اس کے پچھلے گناہ معاف کر دیے گئے۔“ — صحیح بخاری 37",
        )
        Certificate.QADR -> Tx(
            "“Whoever stands in prayer on Laylatul Qadr out of faith and hoping for reward, his past sins are forgiven.” — Sahih al-Bukhari 1901",
            "”جو شبِ قدر میں ایمان اور ثواب کی نیت سے قیام کرے، اس کے پچھلے گناہ معاف کر دیے گئے۔“ — صحیح بخاری 1901",
        )
        Certificate.SALAH_40 -> Tx(
            "“The most beloved deed to Allah is prayer at its proper time.” — Sahih al-Bukhari 527",
            "”اللہ کو سب سے محبوب عمل وقت پر نماز پڑھنا ہے۔“ — صحیح بخاری 527",
        )
    }

    private class CertLine(val text: String, val size: Float, val color: Int, val face: Face, val gap: Float, val rule: Boolean = false, val width: Int = CW - 420, val caps: Boolean = false)

    private const val RULE_GAP = 70f

    /** Draws centred, wrapped text at [top] and returns its height; with no canvas it only measures. */
    private fun certText(c: Canvas?, line: CertLine, top: Float, k: Float): Float {
        val text = if (line.caps && !Art.isUrdu(line.text)) line.text.uppercase() else line.text
        val p = Art.paint(line.size * k, line.color, line.face, text).apply { if (line.caps && !Art.isUrdu(text)) letterSpacing = 0.14f }
        val layout = Art.layout(text, p, line.width, 1.2f)
        c?.withTranslation((CW - line.width) / 2f, top) { layout.draw(this) }
        return layout.height.toFloat()
    }

    /** A printable A4 certificate (1240 x 1754, 150 dpi), marble paper in a sandstone band. [name] may be blank. */
    fun certificate(ctx: Context, lang: Lang, cert: Certificate, hijriYear: Int, name: String, date: LocalDate): Bitmap {
        Art.init(ctx)
        val bmp = createBitmap(CW, CH)
        val c = Canvas(bmp)
        val look = inks
        val paper = look.paper
        val ink = look.ink
        val brown = look.brown
        val certGold = look.gold
        val band = look.band
        c.drawColor(paper)
        val miter = { p: Paint -> p.apply { strokeCap = Paint.Cap.BUTT; strokeJoin = Paint.Join.MITER } }
        if (Art.theme == ThemeId.KASHI) {
            // A border of glazed tiles, as round a mosque panel, with a turquoise line inside it.
            val s = 46f
            Art.frieze(c, 40f, CW - 40f, 40f, s, 4f)
            Art.frieze(c, 40f, CW - 40f, CH - 40f - s - 8f, s, 4f)
            Art.friezeUp(c, 40f, 40f + s + 8f, CH - 40f - s - 8f, s, 4f)
            Art.friezeUp(c, CW - 40f - s - 8f, 40f + s + 8f, CH - 40f - s - 8f, s, 4f)
            c.drawRect(112f, 112f, CW - 112f, CH - 112f, miter(Art.stroke(Palettes.Kashi.pattern.toArgb(), 2.5f)))
        } else {
            // A band (sandstone, or lapis for the Mushaf) with gold rules, and stars at its corners.
            c.drawRect(62f, 62f, CW - 62f, CH - 62f, miter(Art.stroke(band, 44f)))
            c.drawRect(62f, 62f, CW - 62f, CH - 62f, miter(Art.stroke(certGold, 2.5f)))
            c.drawRect(98f, 98f, CW - 98f, CH - 98f, miter(Art.stroke(certGold, 3f)))
            c.drawRect(110f, 110f, CW - 110f, CH - 110f, miter(Art.stroke(Art.withAlpha(band, 0.5f), 1.5f)))
            for ((x, y) in listOf(62f to 62f, CW - 62f to 62f, 62f to CH - 62f, CW - 62f to CH - 62f)) {
                c.drawPath(Art.starPath(x, y, 30f), Art.fill(certGold))
                c.drawCircle(x, y, 10f, Art.fill(band))
            }
        }
        when (Art.theme) {
            // The text sits inside a cusped arch, like a mihrab.
            ThemeId.SANDSTONE -> {
                c.drawPath(Art.cuspedArch(170f, CW - 170f, 470f, 150f, CH - 170f, close = false), Art.stroke(certGold, 3f))
                c.drawPath(Art.cuspedArch(186f, CW - 186f, 470f, 168f, CH - 186f, close = false), Art.stroke(Art.withAlpha(band, 0.45f), 1.5f))
            }
            // A gilded inner ruling and a lapis cartouche behind the medallion, like a sura heading.
            ThemeId.MUSHAF -> {
                c.drawRect(160f, 160f, CW - 160f, CH - 160f, miter(Art.stroke(certGold, 3f)))
                c.drawRect(172f, 172f, CW - 172f, CH - 172f, miter(Art.stroke(Art.withAlpha(band, 0.45f), 1.5f)))
                val cart = Art.cartouche(CW / 2f, 330f, 720f, 150f)
                c.drawPath(cart, Art.fill(band))
                c.drawPath(cart, Art.stroke(certGold, 4f))
                for (dx in listOf(-230f, 230f)) c.drawPath(Art.diamondPath(CW / 2f + dx, 330f, 14f), Art.fill(certGold))
            }
            ThemeId.KASHI -> {
                c.drawRect(160f, 160f, CW - 160f, CH - 160f, miter(Art.stroke(Art.withAlpha(band, 0.35f), 2f)))
            }
        }

        Art.medallion(c, CW / 2f, 330f, 78f, glyphName(cert.emoji), certGold, ground = paper)
        val who = name.trim()
        val achievement = cert.achievement.get(lang).replace("{year}", hijriYear.toString())
        val lines = buildList {
            add(CertLine(tx(lang, "Certificate of achievement", "سندِ کامیابی"), 36f, brown, Face.HEADING, gap = 26f, caps = true))
            add(CertLine(cert.title.get(lang), 80f, ink, Face.HEADING, gap = 44f, rule = true))
            if (who.isNotEmpty()) {
                add(CertLine(tx(lang, "This certifies that", "تصدیق کی جاتی ہے کہ"), 40f, brown, Face.ITALIC, gap = 24f))
                add(CertLine(who, 92f, ink, Face.HEADING, gap = 36f))
                add(CertLine(achievement, 44f, ink, Face.BODY, gap = 64f))
            } else {
                add(CertLine(tx(lang, "Awarded for having", "اس کامیابی پر"), 40f, brown, Face.ITALIC, gap = 26f))
                add(CertLine(if (lang == Lang.UR) achievement.removePrefix("نے ").trim() else achievement, 50f, ink, Face.BODY, gap = 64f))
            }
            add(CertLine(certQuote(cert).get(lang), 34f, brown, Face.ITALIC, gap = 0f, width = CW - 480))
        }
        // Long names, titles or quotes shrink the whole block a little so nothing runs into the seal.
        val top = 450f
        val bottom = CH - 340f - 120f - 40f
        fun height(k: Float) = lines.sumOf { l -> (certText(null, l, 0f, k) + l.gap * k + if (l.rule) RULE_GAP * k else 0f).toDouble() }.toFloat()
        var k = 1f
        while (k > 0.6f && top + height(k) > bottom) k -= 0.05f
        var y = top
        for (l in lines) {
            y += certText(c, l, y, k) + l.gap * k
            if (l.rule) {
                val line = Art.stroke(Art.withAlpha(brown, 0.45f), 2f)
                c.drawLine(CW / 2f - 170f, y, CW / 2f - 24f, y, line)
                c.drawLine(CW / 2f + 24f, y, CW / 2f + 170f, y, line)
                c.drawPath(Art.diamondPath(CW / 2f, y, 10f), Art.fill(certGold))
                y += RULE_GAP * k
            }
        }

        // Seal and date.
        val sealY = CH - 340f
        c.drawPath(Art.starPath(CW / 2f, sealY, 112f), Art.fill(certGold))
        c.drawCircle(CW / 2f, sealY, 72f, Art.stroke(paper, 3f))
        Art.crescent(c, CW / 2f + 6f, sealY, 44f, paper)
        c.drawText(Fmt.date(date, lang, "d MMMM yyyy"), 330f, sealY + 12f, Art.paint(34f, brown, Face.HEADING, Fmt.date(date, lang, "d MMMM yyyy")).apply { textAlign = Paint.Align.CENTER })
        val hijri = tx(lang, "$hijriYear AH", "$hijriYear ہجری")
        c.drawText(hijri, CW - 330f, sealY + 12f, Art.paint(34f, brown, Face.HEADING, hijri).apply { textAlign = Paint.Align.CENTER })
        val thin = Art.stroke(certGold, 2.5f)
        c.drawLine(200f, sealY + 40f, 460f, sealY + 40f, thin)
        c.drawLine(CW - 460f, sealY + 40f, CW - 200f, sealY + 40f, thin)
        fun tiny(text: String, x: Float, y: Float) = c.drawText(text, x, y, Art.paint(28f, brown, Face.BODY, text).apply { textAlign = Paint.Align.CENTER })
        tiny(tx(lang, "Date", "تاریخ"), 330f, sealY + 82f)
        tiny(tx(lang, "Hijri year", "ہجری سال"), CW - 330f, sealY + 82f)
        tiny(tx(lang, "Ramadan Rise · tracked with sincerity, between you and Allah", "Ramadan Rise · اخلاص کے ساتھ، آپ اور اللہ کے درمیان"), CW / 2f, CH - 140f)
        return bmp
    }
}
