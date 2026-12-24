package com.ramadanrise.app.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withRotation
import androidx.core.graphics.withTranslation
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
import com.ramadanrise.app.share.ShareCards.DIM
import com.ramadanrise.app.share.ShareCards.GOLD
import com.ramadanrise.app.share.ShareCards.MINT
import com.ramadanrise.app.share.ShareCards.TEXT
import com.ramadanrise.app.share.ShareCards.W
import com.ramadanrise.app.share.ShareCards.block
import com.ramadanrise.app.share.ShareCards.centred
import com.ramadanrise.app.share.ShareCards.logo
import com.ramadanrise.app.share.ShareCards.tx
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * 9:16 images for Instagram and WhatsApp stories (1080 x 1920), and printable certificates.
 * Every image carries the app's name: that is how a seasonal app spreads without paid marketing.
 */
object Stories {
    const val H = 1920
    private const val DEEP = 0xFF070B24.toInt()
    private const val PLUM = 0xFF241A57.toInt()
    private const val EMBER = 0xFFB4532A.toInt()

    /** Night sky: deep blue to plum with a warm horizon, stars and a crescent. */
    private fun sky(c: Canvas, h: Int = H, warm: Boolean = true) {
        val colors = if (warm) intArrayOf(DEEP, PLUM, EMBER) else intArrayOf(DEEP, PLUM, 0xFF3B2A7A.toInt())
        c.drawRect(
            0f, 0f, W.toFloat(), h.toFloat(),
            Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), colors, floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP) },
        )
        // A soft glow behind the content.
        c.drawCircle(
            W / 2f, h * 0.42f, W * 0.75f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(W / 2f, h * 0.42f, W * 0.75f, 0x33F5C451, 0x00F5C451, Shader.TileMode.CLAMP)
            },
        )
        val star = Paint(Paint.ANTI_ALIAS_FLAG)
        val seeds = listOf(
            70 to 140, 190 to 260, 330 to 110, 930 to 170, 1010 to 330, 860 to 80, 560 to 60,
            120 to 470, 980 to 560, 60 to 760, 1030 to 880, 240 to 640, 820 to 420,
        )
        seeds.forEachIndexed { i, (x, y) ->
            star.color = if (i % 3 == 0) 0xCCFFFFFF.toInt() else 0x77FFFFFF
            c.drawCircle(x.toFloat(), y.toFloat(), if (i % 4 == 0) 5f else 3f, star)
        }
        crescent(c, W - 150f, 190f, 70f)
    }

    private fun crescent(c: Canvas, cx: Float, cy: Float, r: Float, color: Int = GOLD) {
        val outer = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        val inner = Path().apply { addCircle(cx + r * 0.42f, cy - r * 0.18f, r * 0.86f, Path.Direction.CW) }
        outer.op(inner, Path.Op.DIFFERENCE)
        c.drawPath(outer, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    /** An eight-pointed star (two squares), the classic Islamic ornament. */
    private fun rubElHizb(c: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        for (angle in listOf(0f, 45f)) {
            c.withRotation(angle, cx, cy) { drawRect(cx - r, cy - r, cx + r, cy + r, paint) }
        }
    }

    private fun pill(c: Canvas, cx: Float, cy: Float, text: String, size: Float, fg: Int, bg: Int) {
        val p = ShareCards.paint(size, fg, true).apply { textAlign = Paint.Align.CENTER }
        val w = p.measureText(text) + size * 1.6f
        val h = size * 1.9f
        c.drawRoundRect(RectF(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2), h / 2, h / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
        c.drawText(text, cx, cy + size * 0.36f, p)
    }

    private fun storyFooter(ctx: Context, c: Canvas, lang: Lang, h: Int = H) {
        logo(ctx, c, W / 2, h - 300, 130)
        centred(c, "Ramadan Rise", W / 2f, h - 130f, 52f, TEXT, true)
        centred(c, tx(lang, "Prayer & fasting tracker · duas · Sehri alarm", "نماز و روزہ ٹریکر · دعائیں · سحری الارم"), W / 2f, h - 75f, 32f, DIM)
    }

    private fun card(c: Canvas, l: Float, t: Float, r: Float, b: Float, radius: Float = 44f, color: Int = 0x1FFFFFFF) {
        c.drawRoundRect(RectF(l, t, r, b), radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        c.drawRoundRect(
            RectF(l, t, r, b), radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; this.color = 0x33FFFFFF },
        )
    }

    private fun ring(c: Canvas, cx: Float, cy: Float, r: Float, frac: Float, stroke: Float, color: Int = GOLD) {
        val box = RectF(cx - r, cy - r, cx + r, cy + r)
        c.drawArc(box, 0f, 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = stroke; this.color = 0x2BFFFFFF })
        if (frac > 0f) {
            c.drawArc(
                box, -90f, 360f * min(1f, frac), false,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND; this.color = color },
            )
        }
    }

    /** Today's five prayers, fast and streak: "5/5 today". */
    fun prayerDay(
        ctx: Context, lang: Lang, date: LocalDate, book: DayBook, prayerStreak: Int,
        ramadanDay: Int?, fastStreak: Int, hijriYear: Int,
    ): Bitmap {
        val bmp = createBitmap(W, H)
        val c = Canvas(bmp)
        sky(c)
        val heading = if (ramadanDay != null) tx(lang, "Ramadan $hijriYear · Day $ramadanDay", "رمضان $hijriYear · $ramadanDay رمضان")
        else Fmt.date(date, lang, "EEEE, d MMMM")
        centred(c, heading, W / 2f, 300f, 46f, GOLD, true)
        val done = book.prayedOn(date)
        centred(c, tx(lang, "My prayers today", "آج کی میری نمازیں"), W / 2f, 380f, 64f, TEXT, true)

        ring(c, W / 2f, 700f, 230f, done / 5f, 44f)
        centred(c, "$done/5", W / 2f, 735f, 150f, TEXT, true)
        centred(c, if (done == 5) tx(lang, "Alhamdulillah!", "الحمدللہ!") else tx(lang, "prayers", "نمازیں"), W / 2f, 820f, 44f, DIM)

        // Five prayer medallions.
        val gap = 190f
        val startX = W / 2f - gap * 2
        Salah.entries.forEachIndexed { i, s ->
            // Urdu reads right to left, so Fajr starts on the right.
            val x = startX + (if (lang == Lang.UR) 4 - i else i) * gap
            val mark = book.mark(date, s)
            val fill = when {
                mark == PrayerMark.JAMAAT -> MINT
                mark.prayed -> GOLD
                else -> 0x22FFFFFF
            }
            c.drawCircle(x, 1080f, 66f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
            centred(c, if (mark.prayed) "✓" else "·", x, 1105f, 70f, if (mark.prayed) 0xFF1A1440.toInt() else DIM, true)
            centred(c, s.label.get(lang), x, 1200f, 34f, if (mark.prayed) TEXT else DIM, mark.prayed)
        }

        card(c, 90f, 1270f, 520f, 1480f)
        card(c, 560f, 1270f, 990f, 1480f)
        centred(c, "🔥 $prayerStreak", 305f, 1375f, 76f, TEXT, true)
        centred(c, tx(lang, "day prayer streak", "دن سے مسلسل نماز"), 305f, 1440f, 32f, DIM)
        if (ramadanDay != null) {
            centred(c, "🌙 $fastStreak", 775f, 1375f, 76f, TEXT, true)
            centred(c, tx(lang, "day fasting streak", "دن سے مسلسل روزے"), 775f, 1440f, 32f, DIM)
        } else {
            val week = (0L..6L).count { book.complete(date.minusDays(it)) }
            centred(c, "✨ $week/7", 775f, 1375f, 76f, TEXT, true)
            centred(c, tx(lang, "perfect days this week", "اس ہفتے مکمل دن"), 775f, 1440f, 32f, DIM)
        }
        storyFooter(ctx, c, lang)
        return bmp
    }

    /** A big streak number to show off. */
    fun streak(ctx: Context, lang: Lang, days: Int, label: Tx, best: Int): Bitmap {
        val bmp = createBitmap(W, H)
        val c = Canvas(bmp)
        sky(c)
        centred(c, "🔥", W / 2f, 640f, 300f, TEXT)
        centred(c, "$days", W / 2f, 960f, 300f, GOLD, true)
        centred(c, label.get(lang), W / 2f, 1060f, 60f, TEXT, true)
        if (best > days) centred(c, tx(lang, "Best: $best days", "بہترین: $best دن"), W / 2f, 1140f, 40f, DIM)
        block(
            c, tx(lang, "“The most beloved deeds to Allah are the most regular, even if small.”\n— Sahih al-Bukhari 6464", "”اللہ کو سب سے محبوب وہ عمل ہے جو پابندی سے ہو، چاہے تھوڑا ہو۔“\n— صحیح بخاری 6464"),
            1230f, 40f, DIM, width = W - 220,
        )
        storyFooter(ctx, c, lang)
        return bmp
    }

    private fun medal(c: Canvas, cx: Float, cy: Float, r: Float, tier: Tier?, emoji: String) {
        val color = tier?.argb?.toInt() ?: 0xFF6B6F9A.toInt()
        // Ribbon tails.
        val ribbon = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xFF8C2F39.toInt() }
        listOf(-1f, 1f).forEach { side ->
            val p = Path().apply {
                moveTo(cx + side * r * 0.25f, cy + r * 0.6f)
                lineTo(cx + side * r * 0.75f, cy + r * 1.75f)
                lineTo(cx + side * r * 0.45f, cy + r * 1.55f)
                lineTo(cx + side * r * 0.3f, cy + r * 1.85f)
                lineTo(cx + side * r * -0.05f, cy + r * 0.75f)
                close()
            }
            c.drawPath(p, ribbon)
        }
        // Scalloped rim.
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        val points = 24
        val path = Path()
        for (i in 0 until points * 2) {
            val a = PI * i / points
            val rr = if (i % 2 == 0) r * 1.1f else r * 1.0f
            val x = cx + (rr * cos(a)).toFloat()
            val y = cy + (rr * sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        c.drawPath(path, rim)
        c.drawCircle(
            cx, cy, r * 0.86f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.2f, intArrayOf(0xFF3A2E7A.toInt(), 0xFF120E33.toInt()), null, Shader.TileMode.CLAMP)
            },
        )
        c.drawCircle(cx, cy, r * 0.86f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = r * 0.05f; this.color = color })
        centred(c, emoji, cx, cy + r * 0.32f, r * 0.95f, TEXT)
    }

    /** A badge tier just earned. */
    fun badge(ctx: Context, lang: Lang, badge: Badge, tier: Tier, stats: BadgeStats): Bitmap {
        val bmp = createBitmap(W, H)
        val c = Canvas(bmp)
        sky(c)
        centred(c, tx(lang, "Badge unlocked!", "بیج حاصل!"), W / 2f, 330f, 64f, GOLD, true)
        medal(c, W / 2f, 720f, 250f, tier, badge.emoji)
        pill(c, W / 2f, 1250f, tier.label.get(lang).uppercase(), 40f, 0xFF1A1440.toInt(), tier.argb.toInt())
        centred(c, badge.title.get(lang), W / 2f, 1380f, 72f, TEXT, true)
        block(c, badge.measure.get(lang) + " · " + Fmt.num(badge.value(stats)), 1420f, 40f, DIM, width = W - 200)
        storyFooter(ctx, c, lang)
        return bmp
    }

    /** A dua with its meaning, virtue and reference. */
    fun dua(ctx: Context, lang: Lang, dua: Dua): Bitmap {
        val bmp = createBitmap(W, H)
        val c = Canvas(bmp)
        sky(c, warm = false)
        // Long titles wrap inside the margins instead of running off the edges.
        val titleP = ShareCards.paint(50f, GOLD, bold = true)
        val title = dua.cat.emoji + "  " + dua.title.get(lang)
        val tLayout = StaticLayout.Builder.obtain(title, 0, title.length, titleP, W - 200)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(0f, 1.1f).build()
        // Below the crescent in the corner; the card starts under the title.
        c.withTranslation(100f, 290f) { tLayout.draw(this) }

        val arabic = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 64f; color = TEXT; typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL) }
        val width = W - 200
        val arLayout = StaticLayout.Builder.obtain(dua.arabic, 0, dua.arabic.length, arabic, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.35f)
            .build()
        val meaning = dua.meaning.get(lang)
        val meaningP = ShareCards.paint(40f, DIM)
        val mLayout = StaticLayout.Builder.obtain(meaning, 0, meaning.length, meaningP, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(0f, 1.2f).build()
        val virtue = dua.virtue?.get(lang)

        // Fit the card to the text, up to the footer.
        val inner = arLayout.height + 60 + mLayout.height + (if (virtue != null) 220 else 0)
        val top = 290f + tLayout.height + 50f
        val bottom = min(top + inner + 140f, H - 360f)
        card(c, 70f, top, W - 70f, bottom, 56f)
        var y = top + 70f
        c.withTranslation((W - width) / 2f, y) { arLayout.draw(this) }
        y += arLayout.height + 50f
        c.drawRect(W / 2f - 60f, y, W / 2f + 60f, y + 4f, Paint().apply { color = GOLD })
        y += 40f
        c.withTranslation((W - width) / 2f, y) { mLayout.draw(this) }
        y += mLayout.height + 40f
        if (virtue != null && y < bottom - 120f) {
            block(c, "✨ " + virtue, y, 34f, GOLD, width = width)
        }
        centred(c, "— " + dua.source.get(lang), W / 2f, bottom + 70f, 34f, DIM)
        storyFooter(ctx, c, lang)
        return bmp
    }

    /** End-of-Ramadan summary for stories. */
    fun journey(ctx: Context, lang: Lang, hijriYear: Int, stats: BadgeStats, fastGoal: Int, quranGoal: Int, badgesEarned: Int): Bitmap {
        val bmp = createBitmap(W, H)
        val c = Canvas(bmp)
        sky(c)
        centred(c, tx(lang, "My Ramadan $hijriYear", "میرا رمضان $hijriYear"), W / 2f, 320f, 76f, GOLD, true)
        centred(c, tx(lang, "journey so far", "اب تک کا سفر"), W / 2f, 390f, 44f, DIM)
        ring(c, W / 2f, 690f, 210f, stats.fasted / fastGoal.coerceAtLeast(1).toFloat(), 40f)
        centred(c, "${stats.fasted}", W / 2f, 720f, 150f, TEXT, true)
        centred(c, tx(lang, "fasts of $fastGoal", "$fastGoal میں سے روزے"), W / 2f, 800f, 40f, DIM)
        val tiles = listOf(
            "📖" to (tx(lang, "${stats.quranJuz}/$quranGoal juz", "${stats.quranJuz}/$quranGoal پارے")),
            "🌃" to (tx(lang, "${stats.taraweeh} Taraweeh", "${stats.taraweeh} تراویح")),
            "🕌" to (tx(lang, "${stats.prayed} prayers", "${stats.prayed} نمازیں")),
            "📿" to (tx(lang, "${Fmt.num(stats.dhikr)} dhikr", "${Fmt.num(stats.dhikr)} اذکار")),
            "💝" to (tx(lang, "${stats.charityDays} days of charity", "${stats.charityDays} دن صدقہ")),
            "🏅" to (tx(lang, "$badgesEarned badges", "$badgesEarned بیج")),
        )
        tiles.forEachIndexed { i, (emoji, text) ->
            val col = i % 2
            val row = i / 2
            val l = 90f + col * 460f
            val t = 920f + row * 190f
            card(c, l, t, l + 430f, t + 160f)
            centred(c, emoji, l + 80f, t + 105f, 64f, TEXT)
            val p = ShareCards.paint(38f, TEXT, true)
            c.drawText(text, l + 150f, t + 95f, p)
        }
        storyFooter(ctx, c, lang)
        return bmp
    }

    // ------------------------------------------------------------- certificate

    const val CW = 1240
    const val CH = 1754

    private const val PAPER = 0xFFFBF5E6.toInt()
    private const val INK = 0xFF1E1A3D.toInt()
    private const val BROWN = 0xFF7A5A1E.toInt()
    private const val CERT_GOLD = 0xFFC9962B.toInt()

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

    private class CertLine(val text: String, val size: Float, val color: Int, val bold: Boolean = false, val gap: Float, val rule: Boolean = false, val width: Int = CW - 320)

    private const val RULE_GAP = 70f

    /** Draws centred, wrapped text at [top] and returns its height; with no canvas it only measures. */
    private fun certText(c: Canvas?, text: String, top: Float, size: Float, color: Int, serif: Boolean, bold: Boolean = false, width: Int = CW - 320): Float {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create(if (serif) Typeface.SERIF else Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.2f)
            .build()
        c?.withTranslation((CW - width) / 2f, top) { layout.draw(this) }
        return layout.height.toFloat()
    }

    /** A printable A4 certificate (1240 x 1754, 150 dpi). [name] may be blank. */
    fun certificate(ctx: Context, lang: Lang, cert: Certificate, hijriYear: Int, name: String, date: LocalDate): Bitmap {
        val bmp = createBitmap(CW, CH)
        val c = Canvas(bmp)
        c.drawColor(PAPER)
        // A faint pattern of stars across the paper.
        val faint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x10C9962B; style = Paint.Style.FILL }
        for (gx in 0..6) for (gy in 0..9) rubElHizb(c, 100f + gx * 175f, 100f + gy * 175f, 34f, faint)

        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CERT_GOLD; style = Paint.Style.STROKE; strokeWidth = 10f }
        val thin = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CERT_GOLD; style = Paint.Style.STROKE; strokeWidth = 3f }
        c.drawRect(50f, 50f, CW - 50f, CH - 50f, gold)
        c.drawRect(80f, 80f, CW - 80f, CH - 80f, thin)
        val corner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CERT_GOLD }
        listOf(80f to 80f, CW - 80f to 80f, 80f to CH - 80f, CW - 80f to CH - 80f).forEach { (x, y) ->
            rubElHizb(c, x, y, 34f, corner)
            c.drawCircle(x, y, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER })
        }

        logo(ctx, c, CW / 2, 130, 200)
        val who = name.trim()
        val achievement = cert.achievement.get(lang).replace("{year}", hijriYear.toString())
        val lines = buildList {
            add(CertLine(tx(lang, "CERTIFICATE OF ACHIEVEMENT", "سندِ کامیابی"), 46f, BROWN, bold = true, gap = 30f))
            add(CertLine(cert.emoji + "  " + cert.title.get(lang), 84f, INK, bold = true, gap = 50f, rule = true))
            if (who.isNotEmpty()) {
                add(CertLine(tx(lang, "This certifies that", "تصدیق کی جاتی ہے کہ"), 40f, BROWN, gap = 30f))
                add(CertLine(who, 96f, INK, bold = true, gap = 40f))
                add(CertLine(achievement, 46f, INK, gap = 70f))
            } else {
                add(CertLine(tx(lang, "Awarded for having", "اس کامیابی پر"), 40f, BROWN, gap = 30f))
                add(CertLine(if (lang == Lang.UR) achievement.removePrefix("نے ").trim() else achievement, 52f, INK, gap = 70f))
            }
            add(CertLine(certQuote(cert).get(lang), 36f, BROWN, gap = 0f, width = CW - 400))
        }
        // Long names, titles or quotes shrink the whole block a little so nothing runs into the seal.
        val top = 360f
        val bottom = CH - 330f - 110f - 50f
        fun height(k: Float) = lines.sumOf { l ->
            (certText(null, l.text, 0f, l.size * k, l.color, true, l.bold, l.width) + l.gap * k + if (l.rule) RULE_GAP * k else 0f).toDouble()
        }.toFloat()
        var k = 1f
        while (k > 0.6f && top + height(k) > bottom) k -= 0.05f
        var y = top
        for (l in lines) {
            y += certText(c, l.text, y, l.size * k, l.color, serif = true, bold = l.bold, width = l.width) + l.gap * k
            if (l.rule) {
                c.drawRect(CW / 2f - 160f, y, CW / 2f + 160f, y + 4f, Paint().apply { color = CERT_GOLD })
                y += RULE_GAP * k
            }
        }

        // Seal and date.
        val sealY = CH - 330f
        c.drawCircle(CW / 2f, sealY, 110f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CERT_GOLD })
        c.drawCircle(CW / 2f, sealY, 92f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f; color = PAPER })
        crescent(c, CW / 2f - 8f, sealY, 52f, PAPER)
        val small = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 34f; color = BROWN; textAlign = Paint.Align.CENTER; typeface = Typeface.SERIF }
        c.drawText(Fmt.date(date, lang, "d MMMM yyyy"), 300f, sealY + 12f, small)
        c.drawText(tx(lang, "$hijriYear AH", "$hijriYear ہجری"), CW - 300f, sealY + 12f, small)
        c.drawLine(170f, sealY + 40f, 430f, sealY + 40f, thin)
        c.drawLine(CW - 430f, sealY + 40f, CW - 170f, sealY + 40f, thin)
        val tiny = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 28f; color = BROWN; textAlign = Paint.Align.CENTER }
        c.drawText(tx(lang, "Date", "تاریخ"), 300f, sealY + 80f, tiny)
        c.drawText(tx(lang, "Hijri year", "ہجری سال"), CW - 300f, sealY + 80f, tiny)
        c.drawText(tx(lang, "Ramadan Rise · tracked with sincerity, between you and Allah", "Ramadan Rise · اخلاص کے ساتھ، آپ اور اللہ کے درمیان"), CW / 2f, CH - 130f, tiny)
        return bmp
    }
}
