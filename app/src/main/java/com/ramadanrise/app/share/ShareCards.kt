package com.ramadanrise.app.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.ramadanrise.app.R
import com.ramadanrise.app.core.BadgeStats
import com.ramadanrise.app.core.Badges
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.DayTimes
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.RamadanPeriod
import com.ramadanrise.app.core.Spark
import com.ramadanrise.app.core.TimesEngine
import java.io.File
import kotlin.math.min
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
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
    internal const val NIGHT = 0xFF0B1030.toInt()
    internal const val INDIGO = 0xFF2B2160.toInt()
    internal const val DAWN = 0xFFE58E3A.toInt()
    internal const val GOLD = 0xFFF5C451.toInt()
    internal const val TEXT = 0xFFEEF0FF.toInt()
    internal const val DIM = 0xFFB8BEE6.toInt()
    internal const val CARD = 0x26FFFFFF
    internal const val MINT = 0xFF4FD1A5.toInt()

    internal fun tx(lang: Lang, en: String, ur: String) = if (lang == Lang.UR) ur else en

    internal fun background(c: Canvas, h: Int) {
        val p = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(NIGHT, INDIGO, DAWN), floatArrayOf(0f, 0.65f, 1f), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, W.toFloat(), h.toFloat(), p)
        // A few stars in the night sky, kept clear of the titles.
        val star = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x99FFFFFF.toInt() }
        val seeds = listOf(80 to 90, 220 to 160, 940 to 120, 1010 to 250, 400 to 70, 700 to 170, 120 to 330, 1000 to 380)
        for ((x, y) in seeds) c.drawCircle(x.toFloat(), y.toFloat(), 3.5f, star)
    }

    internal fun logo(ctx: Context, c: Canvas, cx: Int, top: Int, size: Int) {
        ContextCompat.getDrawable(ctx, R.drawable.ic_launcher_foreground)?.let {
            it.setBounds(cx - size / 2, top, cx + size / 2, top + size)
            it.draw(c)
        }
    }

    internal fun paint(size: Float, color: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    /** Draws centred, wrapped text and returns its height. */
    internal fun block(c: Canvas, text: String, top: Float, size: Float, color: Int, bold: Boolean = false, width: Int = W - 160): Float {
        val p = paint(size, color, bold)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.18f)
            .build()
        c.withTranslation((W - width) / 2f, top) { layout.draw(this) }
        return layout.height.toFloat()
    }

    internal fun centred(c: Canvas, text: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false) {
        val p = paint(size, color, bold).apply { textAlign = Paint.Align.CENTER }
        c.drawText(text, x, y, p)
    }

    internal fun footer(c: Canvas, h: Int, lang: Lang) {
        centred(c, "Ramadan Rise", W / 2f, h - 110f, 46f, TEXT, true)
        centred(c, tx(lang, "Sehri & Iftar times · tracker · duas — on Google Play", "سحری و افطار کے اوقات · ٹریکر · دعائیں — گوگل پلے پر"), W / 2f, h - 55f, 30f, TEXT)
    }

    internal fun box(c: Canvas, l: Float, t: Float, r: Float, b: Float, color: Int = CARD) {
        c.drawRoundRect(RectF(l, t, r, b), 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    /** Today's Sehri and Iftar with the day's Spark. */
    fun today(ctx: Context, s: AppSettings, period: RamadanPeriod, day: Int?, times: DayTimes, spark: Spark, is24: Boolean): Bitmap {
        val lang = s.lang
        val h = 1350
        val bmp = createBitmap(W, h)
        val c = Canvas(bmp)
        background(c, h)
        logo(ctx, c, W / 2, 40, 220)
        val heading = if (day != null) tx(lang, "Ramadan ${period.hijriYear} · Day $day", "رمضان ${period.hijriYear} · $day رمضان")
        else Fmt.date(times.date, lang, "EEEE d MMMM yyyy")
        centred(c, heading, W / 2f, 320f, 50f, GOLD, true)
        centred(c, "${s.city().name.get(lang)} · ${s.fiqh.label.get(lang)}", W / 2f, 380f, 34f, DIM)

        box(c, 80f, 430f, 520f, 680f)
        box(c, 560f, 430f, 1000f, 680f)
        centred(c, tx(lang, "Sehri ends", "سحری کا اختتام"), 300f, 500f, 36f, DIM)
        centred(c, Fmt.time(times.sehriEnd, is24), 300f, 600f, 76f, TEXT, true)
        centred(c, tx(lang, "Iftar", "افطار"), 780f, 500f, 36f, DIM)
        centred(c, Fmt.time(times.iftar, is24), 780f, 600f, 76f, GOLD, true)

        var y = 740f
        y += block(c, spark.text.get(lang), y, 40f, TEXT)
        spark.ref?.let { block(c, "— " + it.get(lang), y + 20f, 30f, DIM) }
        footer(c, h, lang)
        return bmp
    }

    /** "My Ramadan journey" progress card. */
    fun progress(ctx: Context, s: AppSettings, log: RamadanLog, period: RamadanPeriod, today: Int, stats: BadgeStats): Bitmap {
        val lang = s.lang
        val h = 1350
        val bmp = createBitmap(W, h)
        val c = Canvas(bmp)
        background(c, h)
        logo(ctx, c, W / 2, 30, 160)
        centred(c, tx(lang, "My Ramadan ${period.hijriYear} journey", "میرا رمضان ${period.hijriYear} کا سفر"), W / 2f, 250f, 54f, GOLD, true)

        // Progress ring for fasts.
        val goal = s.goals.fasts.coerceAtLeast(1)
        val frac = min(1f, log.fastedCount / goal.toFloat())
        val ring = RectF(W / 2f - 220f, 300f, W / 2f + 220f, 740f)
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 40f; color = 0x33FFFFFF }
        val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 40f; strokeCap = Paint.Cap.ROUND; color = GOLD
        }
        c.drawArc(ring, 0f, 360f, false, track)
        c.drawArc(ring, -90f, 360f * frac, false, arc)
        centred(c, "${log.fastedCount}", W / 2f, 560f, 150f, TEXT, true)
        centred(c, tx(lang, "of $goal fasts", "$goal میں سے روزے"), W / 2f, 630f, 40f, DIM)

        val streak = log.streak(today)
        box(c, 80f, 790f, 520f, 960f)
        box(c, 560f, 790f, 1000f, 960f)
        centred(c, "🔥 $streak", 300f, 880f, 64f, TEXT, true)
        centred(c, tx(lang, "day streak", "دن کا تسلسل"), 300f, 935f, 32f, DIM)
        centred(c, "📖 ${log.quranJuz}", 780f, 880f, 64f, TEXT, true)
        centred(c, tx(lang, "juz of Quran", "پارے قرآن"), 780f, 935f, 32f, DIM)

        val badges = Badges.all.filter { it.level(stats) > 0 }
        val badgeLine = if (badges.isEmpty()) tx(lang, "First badge coming soon, in sha Allah", "پہلا بیج جلد، ان شاء اللہ")
        else badges.joinToString(" ") { it.emoji }
        centred(c, tx(lang, "Badges earned: ${badges.size}", "حاصل کردہ بیج: ${badges.size}"), W / 2f, 1035f, 36f, MINT, true)
        block(c, badgeLine, 1060f, 52f, TEXT)
        centred(c, tx(lang, "Join me — let's rise together this Ramadan!", "میرے ساتھ شامل ہوں — اس رمضان مل کر بلند ہوں!"), W / 2f, 1170f, 36f, GOLD)
        footer(c, h, lang)
        return bmp
    }

    /** The whole month's Sehri/Iftar table, the image people forward in family groups. */
    fun timetable(ctx: Context, s: AppSettings, period: RamadanPeriod, is24: Boolean): Bitmap {
        val lang = s.lang
        val rowH = 52
        val top = 330
        val h = top + period.length * rowH + 190
        val bmp = createBitmap(W, h)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(NIGHT, INDIGO), null, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, W.toFloat(), h.toFloat(), bg)
        logo(ctx, c, 150, 20, 170)
        val title = tx(lang, "Ramadan ${period.hijriYear} Timetable", "رمضان ${period.hijriYear} نظام الاوقات")
        centred(c, title, W / 2f + 60f, 110f, 54f, GOLD, true)
        centred(c, "${s.city().name.get(lang)} · ${s.fiqh.label.get(lang)}", W / 2f + 60f, 170f, 36f, TEXT)
        centred(
            c, tx(lang, "Dates follow moon sighting · Sehri & Iftar include a 1-min safety margin", "تاریخیں رویتِ ہلال کے مطابق · سحری و افطار میں 1 منٹ احتیاط شامل"),
            W / 2f, 230f, 26f, DIM,
        )
        val cols = floatArrayOf(130f, 400f, 690f, 930f)
        val head = listOf(tx(lang, "Day", "روزہ"), tx(lang, "Date", "تاریخ"), tx(lang, "Sehri ends", "سحری"), tx(lang, "Iftar", "افطار"))
        head.forEachIndexed { i, label -> centred(c, label, cols[i], 300f, 32f, GOLD, true) }
        val cfg = s.timeConfig()
        val zebra = Paint().apply { color = 0x14FFFFFF }
        val sep = Paint().apply { color = 0x55F5C451 }
        for (d in 1..period.length) {
            val y = top + (d - 1) * rowH
            if (d % 2 == 0) c.drawRect(60f, y.toFloat(), W - 60f, (y + rowH).toFloat(), zebra)
            if (d == 11 || d == 21) c.drawRect(60f, y.toFloat() - 2f, W - 60f, y.toFloat() + 2f, sep)
            val date = period.dateOf(d)
            val t = TimesEngine.dayTimes(cfg, date)
            val base = y + rowH * 0.68f
            val oddNight = period.isOddLastTenNight(d)
            centred(c, if (oddNight) "$d ✨" else "$d", cols[0], base, 30f, TEXT, true)
            centred(c, Fmt.date(date, lang, "EEE d MMM"), cols[1], base, 30f, TEXT)
            centred(c, Fmt.time(t.sehriEnd, is24), cols[2], base, 32f, TEXT, true)
            centred(c, Fmt.time(t.iftar, is24), cols[3], base, 32f, GOLD, true)
        }
        footer(c, h, lang)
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
