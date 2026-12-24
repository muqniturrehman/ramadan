package com.ramadanrise.app.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.ramadanrise.app.R
import com.ramadanrise.app.core.BadgeStats
import com.ramadanrise.app.core.Badges
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.DayTimes
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Hijri
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.RamadanPeriod
import com.ramadanrise.app.core.Spark
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.ui.glyphName
import java.io.File
import androidx.core.graphics.createBitmap
import com.ramadanrise.app.BuildConfig

/**
 * Shareable images (WhatsApp status, family groups). Each one carries the app name,
 * which is how a seasonal app spreads without paid marketing.
 */
object ShareCards {
    /** The Play listing of this app. Follows applicationId, so changing the package name needs no edit here. */
    val STORE_ID: String = BuildConfig.APPLICATION_ID.removeSuffix(".debug")
    val STORE_URL: String = "https://play.google.com/store/apps/details?id=$STORE_ID"

    internal const val W = 1080

    internal fun tx(lang: Lang, en: String, ur: String) = if (lang == Lang.UR) ur else en

    private fun tagline(lang: Lang) = tx(lang, "Sehri & Iftar times · tracker · duas — on Google Play", "سحری و افطار کے اوقات · ٹریکر · دعائیں — گوگل پلے پر")

    /** Today's Sehri and Iftar with the day's Spark, inside the arch. */
    fun today(ctx: Context, s: AppSettings, period: RamadanPeriod, day: Int?, times: DayTimes, spark: Spark, is24: Boolean): Bitmap {
        Art.init(ctx)
        val lang = s.lang
        val h = 1350
        val bmp = createBitmap(W, h)
        val c = Canvas(bmp)
        Art.page(c, W, h)
        val l = 110f
        val r = W - 110f
        val top = 100f
        val k = (r - l) / 278f
        Art.niche(c, l, r, top, 1000f, moonAge = (day ?: Hijri.of(times.date, s)?.first)?.toFloat())
        Art.spandrels(c, l + 30f, r - 30f, top + 34f, 15f)
        val heading = if (day != null) tx(lang, "Ramadan ${period.hijriYear} · Day $day", "رمضان ${period.hijriYear} · $day رمضان")
        else Fmt.date(times.date, lang, "EEEE d MMMM yyyy")
        var y = top + 48f * k + 14f * k + 75f
        Art.eyebrow(c, heading, W / 2f, y, 32f)
        y += 52f
        Art.centred(c, "${s.city().name.get(lang)} · ${s.fiqh.label.get(lang)}", W / 2f, y, 32f, Art.DIM)
        y += 95f
        val left = W / 2f - 185f
        val right = W / 2f + 185f
        Art.centred(c, tx(lang, "Sehri ends", "سحری کا اختتام"), left, y, 34f, Art.DIM)
        Art.centred(c, tx(lang, "Iftar", "افطار"), right, y, 34f, Art.DIM)
        c.drawLine(W / 2f, y - 30f, W / 2f, y + 110f, Art.stroke(Art.withAlpha(Art.MARBLE, 0.3f), 2f))
        y += 100f
        Art.centred(c, Fmt.time(times.sehriEnd, is24), left, y, 84f, Art.MARBLE, Art.Face.HEADING)
        Art.centred(c, Fmt.time(times.iftar, is24), right, y, 84f, Art.GOLD, Art.Face.HEADING)
        y += 70f
        Art.fleuron(c, W / 2f, y, 150f)
        y += 40f
        // The Spark, shrunk a little if it is long, so it stays inside the niche.
        val text = spark.text.get(lang)
        val ref = spark.ref?.get(lang)
        var size = 40f
        fun height(sz: Float) = Art.layout(text, Art.paint(sz, Art.MARBLE, Art.Face.ITALIC, text), 660).height + (if (ref != null) 60 else 0)
        while (size > 28f && y + height(size) > 960f) size -= 2f
        y += Art.block(c, text, y, size, Art.MARBLE, Art.Face.ITALIC, 660, W)
        ref?.let { Art.block(c, "— $it", y + 14f, 28f, Art.DIM, width = 660, canvasWidth = W) }
        Art.signature(ctx, c, W, h, lang, tagline(lang), top = 1020f)
        return bmp
    }

    /** "My Ramadan journey": fasts as the arcade of arches, streak, Quran and badges. */
    fun progress(ctx: Context, s: AppSettings, log: RamadanLog, period: RamadanPeriod, today: Int, stats: BadgeStats): Bitmap {
        Art.init(ctx)
        val lang = s.lang
        val h = 1350
        val bmp = createBitmap(W, h)
        val c = Canvas(bmp)
        Art.page(c, W, h)
        Art.eyebrow(c, tx(lang, "Ramadan ${period.hijriYear}", "رمضان ${period.hijriYear}"), W / 2f, 140f, 30f)
        Art.centred(c, tx(lang, "My Ramadan journey", "میرا رمضان کا سفر"), W / 2f, 215f, 60f, Art.MARBLE, Art.Face.HEADING)
        val goal = s.goals.fasts.coerceAtLeast(1)
        Art.centred(c, "${log.fastedCount}", W / 2f, 400f, 180f, Art.GOLD, Art.Face.HEADING)
        Art.centred(c, tx(lang, "of $goal fasts", "$goal میں سے روزے"), W / 2f, 462f, 38f, Art.DIM)
        val marks = (1..period.length).map { log.fast(it) }
        val arcadeH = Art.arcade(c, 120f, W - 120f, 510f, marks, today, rtl = lang == Lang.UR)
        Art.centred(c, tx(lang, "Each fast lights an arch", "ہر روزہ ایک محراب روشن کرتا ہے"), W / 2f, 510f + arcadeH + 55f, 28f, Art.DIM)

        val streak = log.streak(today)
        val pt = 770f
        Art.panel(c, 110f, pt, 525f, pt + 180f)
        Art.panel(c, 555f, pt, 970f, pt + 180f)
        Art.icon(c, "Flame", 317f, pt + 48f, 44f, Art.GOLD)
        Art.icon(c, "Book", 762f, pt + 48f, 44f, Art.GOLD)
        Art.centred(c, "$streak", 317f, pt + 128f, 62f, Art.MARBLE, Art.Face.HEADING)
        Art.centred(c, "${log.quranJuz}", 762f, pt + 128f, 62f, Art.MARBLE, Art.Face.HEADING)
        Art.centred(c, tx(lang, "day streak", "دن کا تسلسل"), 317f, pt + 162f, 28f, Art.DIM)
        Art.centred(c, tx(lang, "juz of Quran", "پارے قرآن"), 762f, pt + 162f, 28f, Art.DIM)

        val badges = Badges.all.filter { it.level(stats) > 0 }
        if (badges.isEmpty()) {
            Art.centred(c, tx(lang, "First badge coming soon, in sha Allah", "پہلا بیج جلد، ان شاء اللہ"), W / 2f, 1020f, 34f, Art.JADE, Art.Face.MEDIUM)
        } else {
            Art.centred(c, tx(lang, "${badges.size} badges earned", "${badges.size} بیج حاصل"), W / 2f, 992f, 34f, Art.JADE, Art.Face.MEDIUM)
            val shown = badges.take(8)
            val gap = 104f
            val x0 = W / 2f - gap * (shown.size - 1) / 2f
            shown.forEachIndexed { i, b ->
                val tier = b.tier(stats)
                val x = if (lang == Lang.UR) x0 + (shown.size - 1 - i) * gap else x0 + i * gap
                Art.medallion(c, x, 1062f, 38f, glyphName(b.emoji), tier?.argb?.toInt() ?: Art.GOLD)
            }
        }
        Art.centred(c, tx(lang, "Join me — let's rise together this Ramadan!", "میرے ساتھ شامل ہوں — اس رمضان مل کر بلند ہوں!"), W / 2f, 1150f, 34f, Art.GOLD)
        Art.signature(ctx, c, W, h, lang, tagline(lang), top = null)
        return bmp
    }

    /** The whole month's Sehri/Iftar table, the image people forward in family groups. */
    fun timetable(ctx: Context, s: AppSettings, period: RamadanPeriod, is24: Boolean): Bitmap {
        Art.init(ctx)
        val lang = s.lang
        val rowH = 52
        val top = 340
        val h = top + period.length * rowH + 200
        val bmp = createBitmap(W, h)
        val c = Canvas(bmp)
        Art.page(c, W, h)
        ContextCompat.getDrawable(ctx, R.drawable.ic_launcher_foreground)?.let {
            it.setBounds(70, 60, 230, 220)
            it.draw(c)
        }
        val title = tx(lang, "Ramadan ${period.hijriYear} Timetable", "رمضان ${period.hijriYear} نظام الاوقات")
        Art.centred(c, title, W / 2f + 70f, 130f, 54f, Art.GOLD, Art.Face.HEADING)
        Art.centred(c, "${s.city().name.get(lang)} · ${s.fiqh.label.get(lang)}", W / 2f + 70f, 188f, 34f, Art.MARBLE)
        Art.centred(
            c, tx(lang, "Dates follow moon sighting · Sehri & Iftar include a 1-min safety margin", "تاریخیں رویتِ ہلال کے مطابق · سحری و افطار میں 1 منٹ احتیاط شامل"),
            W / 2f, 250f, 25f, Art.DIM,
        )
        val rtl = lang == Lang.UR
        val colsLtr = floatArrayOf(150f, 410f, 690f, 925f)
        val cols = if (rtl) colsLtr.reversedArray().map { W - it }.reversed().toFloatArray() else colsLtr
        val head = listOf(tx(lang, "Day", "روزہ"), tx(lang, "Date", "تاریخ"), tx(lang, "Sehri ends", "سحری"), tx(lang, "Iftar", "افطار"))
        head.forEachIndexed { i, label -> Art.eyebrow(c, label, cols[i], 312f, 24f) }
        val cfg = s.timeConfig()
        val zebra = Art.fill(Art.withAlpha(Art.PANEL, 0.85f))
        val sep = Art.fill(Art.withAlpha(Art.GOLD, 0.55f))
        for (d in 1..period.length) {
            val y = top + (d - 1) * rowH
            if (d % 2 == 0) c.drawRect(70f, y.toFloat(), W - 70f, (y + rowH).toFloat(), zebra)
            if (d == 11 || d == 21) c.drawRect(70f, y.toFloat() - 1.5f, W - 70f, y.toFloat() + 1.5f, sep)
            val date = period.dateOf(d)
            val t = TimesEngine.dayTimes(cfg, date)
            val base = y + rowH * 0.68f
            Art.centred(c, "$d", cols[0], base, 30f, Art.MARBLE, Art.Face.HEADING)
            if (period.isOddLastTenNight(d)) c.drawPath(Art.starPath(cols[0] + if (rtl) -38f else 38f, base - 10f, 9f), Art.fill(Art.GOLD))
            Art.centred(c, Fmt.date(date, lang, "EEE d MMM"), cols[1], base, 29f, Art.MARBLE)
            Art.centred(c, Fmt.time(t.sehriEnd, is24), cols[2], base, 31f, Art.MARBLE, Art.Face.HEADING)
            Art.centred(c, Fmt.time(t.iftar, is24), cols[3], base, 31f, Art.GOLD, Art.Face.HEADING)
        }
        val noteY = top + period.length * rowH + 40f
        c.drawPath(Art.starPath(W / 2f - 290f, noteY - 9f, 9f), Art.fill(Art.GOLD))
        Art.centred(c, tx(lang, "odd nights of the last ten — seek Laylatul Qadr", "آخری عشرے کی طاق راتیں — شبِ قدر تلاش کریں"), W / 2f + 12f, noteY, 26f, Art.DIM)
        Art.centred(c, "Ramadan Rise", W / 2f, h - 100f, 42f, Art.MARBLE, Art.Face.HEADING)
        Art.centred(c, tagline(lang), W / 2f, h - 58f, 26f, Art.DIM)
        return bmp
    }

    /** Saves [bmp] to the cache and opens the share sheet. */
    fun share(ctx: Context, bmp: Bitmap, name: String, message: String) {
        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "$name.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".share", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_TEXT, "$message\n$STORE_URL")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        val chooser = Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(chooser)
    }

    fun shareText(ctx: Context, message: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "$message\n$STORE_URL")
        ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
