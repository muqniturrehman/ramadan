package com.ramadanrise.app.ui

import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.BuildConfig
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.alarm.Notifier
import com.ramadanrise.app.core.Content
import com.ramadanrise.app.core.DayBook
import com.ramadanrise.app.core.Duas
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Hijri
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.Phase
import com.ramadanrise.app.core.PhaseEngine
import com.ramadanrise.app.core.PhaseKind
import com.ramadanrise.app.core.PrayerKey
import com.ramadanrise.app.core.PrayerMark
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.RamadanPeriod
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.Spark
import com.ramadanrise.app.core.ThemeId
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.data.Repo
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** The phase (night, fasting, before Ramadan...) re-evaluated every second, recomposing only on change. */
@Composable
fun rememberPhase(s: AppSettings): Phase {
    val clock = LocalClock.current
    val zone = remember(s) { ZoneId.of(s.timeConfig().city.zone) }
    val phase by remember(s) { derivedStateOf { PhaseEngine.phase(zonedNow(clock.value, zone), s) } }
    return phase
}

/** Which Ramadan day each kind of check-in belongs to at this moment. */
data class CheckDays(val fast: Int?, val deeds: Int?, val taraweeh: Int?)

fun checkDays(phase: Phase): CheckDays {
    val calDay = phase.period.dayOf(phase.today.date)
    return when (phase.kind) {
        PhaseKind.FASTING -> CheckDays(phase.day, calDay, phase.day)
        PhaseKind.NIGHT -> CheckDays(phase.day?.minus(1)?.takeIf { it >= 1 }, calDay, phase.day)
        PhaseKind.CHAND_RAAT -> CheckDays(phase.day, calDay, null)
        else -> CheckDays(null, null, null)
    }
}

/** The day's ayah, hadith or reminder: the Ramadan day's in Ramadan, otherwise one for the season. */
fun sparkFor(phase: Phase): Spark {
    val day = phase.day ?: phase.period.dayOf(phase.today.date)
    if (day != null && phase.kind != PhaseKind.AFTER_RAMADAN) return Content.spark(day)
    // Eid week, and Shawwal (more than ~295 days before the next Ramadan), get the "keep it going" set.
    val afterRamadan = phase.kind == PhaseKind.AFTER_RAMADAN || phase.kind == PhaseKind.CHAND_RAAT ||
        (phase.kind == PhaseKind.BEFORE_RAMADAN && phase.period.daysUntilStart(phase.today.date) > 295)
    return Content.offSeasonSpark(phase.today.date.toEpochDay(), afterRamadan)
}

enum class SparkKind { AYAH, HADITH, REMINDER }

/** A quoted verse is an ayah, another quote with a source is a hadith; a paraphrase or plain message is a reminder. */
fun sparkKind(sp: Spark): SparkKind {
    val ref = sp.ref?.en ?: return SparkKind.REMINDER
    if ('“' !in sp.text.en) return SparkKind.REMINDER
    return if (ref.startsWith("Quran")) SparkKind.AYAH else SparkKind.HADITH
}

@Composable
fun TodayScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val flags by Repo.flags.collectAsStateWithLifecycle()
    val book by Repo.book.collectAsStateWithLifecycle()
    val phase = rememberPhase(s)
    val period = phase.period
    val log = logs[period.hijriYear] ?: RamadanLog(period.hijriYear)
    val days = checkDays(phase)
    val due = rememberDuePrayer(s, book)
    var fastSheet by remember { mutableStateOf(false) }
    var prayerSheet by remember { mutableStateOf<Salah?>(null) }
    var moonSheet by remember { mutableStateOf<MoonQuestion?>(null) }

    val fastDay = days.fast
    val fastOpen = fastDay != null && log.fast(fastDay) == FastMark.NONE
    val action: Pair<String, () -> Unit>? = when {
        fastOpen -> fastLabel(phase, fastDay!!) to { fastSheet = true }
        due != null -> L("Mark ${due.label.en}", "${due.label.ur} درج کریں") to { prayerSheet = due }
        else -> null
    }
    val moon = moonQuestion(phase, s, flags)
    val ramadanDays = phase.kind == PhaseKind.FASTING || phase.kind == PhaseKind.NIGHT

    TabPage(header = { TodayHeader(phase, s) }, action = action) {
        if (BuildConfig.DEBUG) item { TestModeBanner() }
        item { Countdown(phase, s) }
        moon?.let { q -> item { MoonBlock(q, phase) { moonSheet = q } } }
        when (phase.kind) {
            PhaseKind.FASTING, PhaseKind.NIGHT -> item { FastBlock(phase, fastDay, log) { fastSheet = true } }
            PhaseKind.CHAND_RAAT -> {
                item { ChandRaatBlock(log) }
                if (fastDay != null && log.fast(fastDay) == FastMark.NONE) item { FastBlock(phase, fastDay, log) { fastSheet = true } }
            }
            PhaseKind.BEFORE_RAMADAN -> item { RamadanSoonBlock(period, phase) }
            PhaseKind.AFTER_RAMADAN -> item { EidBlock(log) }
        }
        item { if (ramadanDays) NextPrayerBlock(s) else TodaysPrayersBlock(s, book, due) }
        item { ReminderBlock(phase) }
    }

    if (fastSheet && fastDay != null) {
        FastSheet(period, fastDay, log.fast(fastDay), isToday = period.dateOf(fastDay) == phase.today.date) { fastSheet = false }
    }
    prayerSheet?.let { salah -> PrayerSheet(phase.today.date, salah, s, book) { prayerSheet = null } }
    moonSheet?.let { q -> MoonSheet(q, phase, s) { moonSheet = null } }
}

@Composable
private fun fastLabel(phase: Phase, day: Int): String =
    if (phase.period.dateOf(day) == phase.today.date) L("Mark today's fast", "آج کا روزہ درج کریں")
    else L("Mark yesterday's fast", "کل کا روزہ درج کریں")

// -------------------------------------------------------------------- header

@Composable
private fun TodayHeader(phase: Phase, s: AppSettings) {
    val nav = LocalNav.current
    val lang = LocalLang.current
    val date = phase.today.date
    val weekday = Fmt.date(date, lang, if (lang == Lang.UR) "EEEE، d MMMM" else "EEEE, d MMMM")
    val inRamadan = phase.period.dayOf(date) != null
    TabHeader(
        title = if (inRamadan) Hijri.dayMonth(date, s) else weekday,
        subtitle = if (inRamadan) weekday else null,
    ) {
        Link(s.city().name.str(), { nav.push(Page.CITY) }, chevron = false)
    }
}

// ----------------------------------------------------------------- countdown

/** The countdown, with its progress bar and the two times it runs between. Ornament sits faintly behind it. */
@Composable
private fun Countdown(phase: Phase, s: AppSettings) {
    val clock = LocalClock.current
    val is24 = LocalIs24.current
    val nav = LocalNav.current
    val cfg = s.timeConfig()
    val zone = remember(s) { ZoneId.of(cfg.city.zone) }
    val now = zonedNow(clock.value, zone)
    val t = phase.today
    val oddNight = phase.kind == PhaseKind.NIGHT && phase.day != null && phase.period.isOddLastTenNight(phase.day)

    data class Span(val label: String, val target: ZonedDateTime, val from: ZonedDateTime, val left: String, val right: String)
    val span: Span = when {
        phase.kind == PhaseKind.FASTING && phase.target != null -> Span(
            L("Iftar in", "افطار میں"), phase.target, t.sehriEnd,
            L("Sehri ", "سحری ") + Fmt.time(t.sehriEnd, is24), L("Iftar ", "افطار ") + Fmt.time(t.iftar, is24),
        )
        phase.kind == PhaseKind.NIGHT && phase.target != null -> {
            // After midnight the night began at yesterday's Iftar.
            val from = if (now.isBefore(t.sehriEnd)) remember(t.date, s) { TimesEngine.dayTimes(cfg, t.date.minusDays(1)).iftar } else t.iftar
            Span(
                L("Sehri ends in", "سحری ختم ہونے میں"), phase.target, from,
                L("Iftar ", "افطار ") + Fmt.time(from, is24), L("Sehri ", "سحری ") + Fmt.time(phase.target, is24),
            )
        }
        else -> {
            val minute = clock.value / 60
            val next = remember(minute, s) { TimesEngine.nextPrayer(cfg, now) }
            val prev = remember(minute, s) {
                t.prayers.lastOrNull { !now.isBefore(it.time) }
                    ?: TimesEngine.dayTimes(cfg, t.date.minusDays(1)).prayers.last()
            }
            Span(
                L("${next.key.label.en} in", "${next.key.label.ur} میں"), next.time, prev.time,
                prev.key.label.str() + " " + Fmt.time(prev.time, is24), next.key.label.str() + " " + Fmt.time(next.time, is24),
            )
        }
    }
    val total = (span.target.toEpochSecond() - span.from.toEpochSecond()).coerceAtLeast(1)
    val fill = ((now.toEpochSecond() - span.from.toEpochSecond()).toFloat() / total).coerceIn(0f, 1f)
    val link: Pair<String, String>? = when {
        oddNight -> L("Laylatul Qadr dua", "شبِ قدر کی دعا") to "laylatul_qadr"
        phase.kind == PhaseKind.FASTING -> L("Iftar dua", "افطار کی دعا") to "iftar_sunnah"
        phase.kind == PhaseKind.NIGHT -> L("Intention for the fast", "روزے کی نیت") to "sehri_niyyah"
        else -> null
    }

    Box(
        Modifier.fillMaxWidth().padding(top = 28.dp).heightIn(min = if (link != null || oddNight) 250.dp else 210.dp),
        contentAlignment = Alignment.Center,
    ) {
        CountdownDecor(Modifier.matchParentSize())
        Column(Modifier.padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            MutedText(span.label, align = TextAlign.Center)
            FitText(Fmt.hms(span.target.toEpochSecond() - clock.value), CountdownStyle, RiseColors.Text)
            Spacer(Modifier.height(20.dp))
            DayBar(fill, Modifier.width(250.dp))
            Row(Modifier.width(250.dp).padding(top = 8.dp)) {
                MutedText(span.left, Modifier.weight(1f), maxLines = 1)
                MutedText(span.right, maxLines = 1)
            }
            if (oddNight) MutedText(L("Tonight may be Laylatul Qadr.", "آج کی رات شبِ قدر ہو سکتی ہے۔"), Modifier.padding(top = 8.dp), align = TextAlign.Center)
            link?.let { (label, id) -> Link(label, { nav.open(Page.DUA, id) }, Modifier.padding(top = 6.dp)) }
        }
    }
}

/** A thin bar with a dot where now is. It fills from the side the language starts on. */
@Composable
private fun DayBar(fill: Float, modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val track = RiseColors.Hairline2
    val c = RiseColors.Progress
    Canvas(modifier.height(12.dp)) {
        val w = size.width
        val y = size.height / 2
        val r = 2.dp.toPx()
        val x = if (rtl) w * (1 - fill) else w * fill
        drawRoundRect(track, Offset(0f, y - r), Size(w, 2 * r), androidx.compose.ui.geometry.CornerRadius(r))
        if (rtl) drawRoundRect(c, Offset(x, y - r), Size(w - x, 2 * r), androidx.compose.ui.geometry.CornerRadius(r))
        else drawRoundRect(c, Offset(0f, y - r), Size(x, 2 * r), androidx.compose.ui.geometry.CornerRadius(r))
        drawCircle(c, 6.dp.toPx(), Offset(x.coerceIn(6.dp.toPx(), w - 6.dp.toPx()), y))
    }
}

/** Faint ornament behind the countdown: a pointed arch (Sandstone), a ruled frame (Mushaf), star tiles (Kashi). */
@Composable
private fun CountdownDecor(modifier: Modifier) {
    val theme = RiseColors.theme
    val c = RiseColors.Deco
    val page = RiseColors.Night
    Canvas(modifier) {
        val u = density
        val w = size.width
        val h = size.height
        when (theme) {
            ThemeId.SANDSTONE -> {
                val l = w / 2 - 150 * u
                // The sketch's two pointed arches, on a 300-wide grid centred on the countdown.
                fun arch(a: Float, top: Float, c1y: Float, c2x: Float, c2y: Float, apex: Float): Path = Path().apply {
                    moveTo(l + a * u, h)
                    lineTo(l + a * u, top * u)
                    cubicTo(l + a * u, c1y * u, l + c2x * u, c2y * u, l + 150 * u, apex * u)
                    cubicTo(l + (300 - c2x) * u, c2y * u, l + (300 - a) * u, c1y * u, l + (300 - a) * u, top * u)
                    lineTo(l + (300 - a) * u, h)
                }
                drawPath(arch(8f, 116f, 66f, 72f, 36f, 4f), c, style = Stroke(1.5f * u))
                drawPath(arch(24f, 120f, 78f, 82f, 52f, 22f), c, style = Stroke(1.5f * u))
            }
            ThemeId.MUSHAF -> {
                val sw = 1.2f * u
                drawRect(c, Offset(1 * u, 1 * u), Size(w - 2 * u, h - 2 * u), style = Stroke(sw))
                drawRect(c, Offset(8 * u, 8 * u), Size(w - 16 * u, h - 16 * u), style = Stroke(sw))
                listOf(8 * u, h - 8 * u).forEach { cy ->
                    val d = diamondPath(Offset(w / 2, cy), 8 * u)
                    drawPath(d, page)
                    drawPath(d, c, style = Stroke(sw))
                }
            }
            ThemeId.KASHI -> {
                val sw = 1.3f * u
                var cx = 15 * u
                while (cx + 9 * u <= w) {
                    listOf(10 * u, h - 10 * u).forEach { cy ->
                        val tl = Offset(cx - 6 * u, cy - 6 * u)
                        val sz = Size(12 * u, 12 * u)
                        drawRect(c, tl, sz, style = Stroke(sw))
                        rotate(45f, Offset(cx, cy)) { drawRect(c, tl, sz, style = Stroke(sw)) }
                    }
                    cx += 26 * u
                }
            }
        }
    }
}

// -------------------------------------------------------------------- blocks

@Composable
private fun FastBlock(phase: Phase, day: Int?, log: RamadanLog, onChange: () -> Unit) {
    if (day == null) {
        // The eve of Ramadan: the first fast starts at Sehri.
        Block(L("Tomorrow's fast", "کل کا روزہ"), top = 28.dp) {
            MutedText(L("Ramadan Mubarak! The first fast begins at Sehri. Set your intention tonight.", "رمضان مبارک! پہلا روزہ سحری سے شروع ہوگا۔ آج رات نیت کر لیں۔"))
        }
        return
    }
    val mark = log.fast(day)
    val streak = log.streak(day)
    val today = phase.period.dateOf(day) == phase.today.date
    Block(if (today) L("Today's fast", "آج کا روزہ") else L("Yesterday's fast", "کل کا روزہ"), top = 28.dp) {
        MutedText(
            when (mark) {
                FastMark.NONE -> when {
                    phase.kind == PhaseKind.FASTING && streak > 0 -> L("Not marked yet. Mark it at iftar to keep your $streak-day streak.", "ابھی درج نہیں ہوا۔ $streak دن کا سلسلہ قائم رکھنے کے لیے افطار پر درج کریں۔")
                    phase.kind == PhaseKind.FASTING -> L("Not marked yet. Mark it at iftar.", "ابھی درج نہیں ہوا۔ افطار پر درج کریں۔")
                    streak > 0 -> L("Not marked yet. Mark it now to keep your $streak-day streak.", "ابھی درج نہیں ہوا۔ $streak دن کا سلسلہ قائم رکھنے کے لیے ابھی درج کریں۔")
                    else -> L("Not marked yet. How did it go?", "ابھی درج نہیں ہوا۔ روزہ کیسا رہا؟")
                }
                FastMark.FASTED -> L("You fasted, alhamdulillah. Your streak: $streak days.", "آپ نے روزہ رکھا، الحمدللہ۔ آپ کا سلسلہ: $streak دن۔")
                FastMark.EXCUSED -> L("Marked as excused. It counts the same as a fast. Your streak: $streak days.", "عذر درج ہے۔ یہ روزے کی طرح شمار ہوتا ہے۔ آپ کا سلسلہ: $streak دن۔")
                FastMark.MISSED -> L("Marked as missed. You can make it up after Ramadan.", "چھوٹا ہوا درج ہے۔ رمضان کے بعد قضا رکھ سکتے ہیں۔")
            },
        )
        if (mark != FastMark.NONE) Link(L("Change", "تبدیل کریں"), onChange)
    }
}

@Composable
private fun RamadanSoonBlock(period: RamadanPeriod, phase: Phase) {
    val nav = LocalNav.current
    val lang = LocalLang.current
    val daysLeft = period.daysUntilStart(phase.today.date)
    val start = Fmt.date(period.start, lang, "EEEE d MMMM")
    Block(
        if (daysLeft <= 1) L("Ramadan begins tomorrow", "رمضان کل سے شروع") else L("Ramadan in $daysLeft days", "رمضان $daysLeft دن میں"),
        top = 28.dp,
    ) {
        MutedText(L("Expected to begin on $start, once the moon is sighted.", "$start کو شروع ہونے کی توقع ہے، چاند نظر آنے پر۔"))
        Link(L("Get ready", "تیاری کریں"), { nav.push(Page.PREP) })
    }
}

@Composable
private fun ChandRaatBlock(log: RamadanLog) {
    val nav = LocalNav.current
    Block(L("Chand Raat Mubarak", "چاند رات مبارک"), top = 28.dp) {
        MutedText(
            L(
                "You completed Ramadan with ${log.fastedCount} fasts. Eid is expected tomorrow, in sha Allah. Pay Fitrana before the Eid prayer.",
                "آپ نے ${log.fastedCount} روزوں کے ساتھ رمضان مکمل کیا۔ ان شاء اللہ کل عید متوقع ہے۔ عید کی نماز سے پہلے فطرانہ ادا کریں۔",
            ),
        )
        Link(L("Fitrana", "فطرانہ"), { nav.push(Page.FITRANA) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EidBlock(log: RamadanLog) {
    val nav = LocalNav.current
    Block(L("Eid Mubarak", "عید مبارک"), top = 28.dp) {
        MutedText(
            L(
                "You kept ${log.fastedCount} fasts this Ramadan. Keep the habits alive: fast six days of Shawwal.",
                "آپ نے اس رمضان ${log.fastedCount} روزے رکھے۔ عادتیں قائم رکھیں: شوال کے چھ روزے رکھیں۔",
            ),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            Link(L("Share my Ramadan", "میرا رمضان شیئر کریں"), { nav.open(Page.SHARE, "journey") })
            Link(L("Certificates", "اسناد"), { nav.push(Page.CERTIFICATES) })
        }
    }
}

@Composable
private fun NextPrayerBlock(s: AppSettings) {
    val clock = LocalClock.current
    val is24 = LocalIs24.current
    val cfg = s.timeConfig()
    val minute = clock.value / 60
    val next = remember(minute, s) { TimesEngine.nextPrayer(cfg, zonedNow(clock.value, ZoneId.of(cfg.city.zone))) }
    val mins = ChronoUnit.MINUTES.between(zonedNow(clock.value, next.time.zone), next.time) + 1
    Block(L("Next prayer", "اگلی نماز")) {
        Row(Modifier.fillMaxWidth()) {
            BodyText(next.key.label.str(), Modifier.weight(1f))
            BodyText(Fmt.time(next.time, is24))
        }
        MutedText(inTime(mins), Modifier.padding(top = 2.dp))
    }
}

/** Outside Ramadan: which prayers are marked, and which one is due. */
@Composable
private fun TodaysPrayersBlock(s: AppSettings, book: DayBook, due: Salah?) {
    val clock = LocalClock.current
    val is24 = LocalIs24.current
    val cfg = s.timeConfig()
    val now = zonedNow(clock.value, ZoneId.of(cfg.city.zone))
    val date = now.toLocalDate()
    val marked = Salah.entries.filter { book.mark(date, it) != PrayerMark.NONE }
    val minute = clock.value / 60
    val next = remember(minute, s) { TimesEngine.nextPrayer(cfg, now) }
    val parts = buildList {
        when {
            marked.size == 5 -> add(L("All five prayers are marked, alhamdulillah.", "پانچوں نمازیں درج ہیں، الحمدللہ۔"))
            marked.isNotEmpty() -> add(
                L(
                    "${joinNames(marked.map { it.label.en }, "and")} ${if (marked.size == 1) "is" else "are"} marked.",
                    "${joinNames(marked.map { it.label.ur }, "اور")} درج ہیں۔",
                ),
            )
        }
        if (due != null) add(L("${due.label.en} is due now.", "${due.label.ur} کا وقت ہے۔"))
        else if (marked.size < 5 && next.key != PrayerKey.SUNRISE) {
            add(L("Next: ${next.key.label.en} at ${Fmt.time(next.time, is24)}.", "اگلی: ${next.key.label.ur}، ${Fmt.time(next.time, is24)}۔"))
        }
    }
    Block(L("Today's prayers", "آج کی نمازیں")) {
        MutedText(parts.joinToString(" ").ifEmpty { L("Nothing to mark yet.", "ابھی کچھ درج کرنے کو نہیں۔") })
    }
}

private fun joinNames(names: List<String>, and: String): String = when (names.size) {
    0 -> ""
    1 -> names[0]
    else -> names.dropLast(1).joinToString(if (and == "and") ", " else "، ") + " $and " + names.last()
}

/** "in 2 hours 5 minutes". */
@Composable
fun inTime(minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    if (LocalLang.current == Lang.UR) {
        return when {
            h > 0 && m > 0 -> "$h گھنٹے $m منٹ میں"
            h > 0 -> "$h گھنٹے میں"
            else -> "$m منٹ میں"
        }
    }
    fun unit(n: Long, one: String) = if (n == 1L) "1 $one" else "$n ${one}s"
    return when {
        h > 0 && m > 0 -> "in ${unit(h, "hour")} ${unit(m, "minute")}"
        h > 0 -> "in ${unit(h, "hour")}"
        else -> "in ${unit(m, "minute")}"
    }
}

/** The day's ayah, hadith or reminder, with the day's dua and a way to share it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderBlock(phase: Phase) {
    val nav = LocalNav.current
    val spark = sparkFor(phase)
    val title = when (sparkKind(spark)) {
        SparkKind.AYAH -> L("Today's ayah", "آج کی آیت")
        SparkKind.HADITH -> L("Today's hadith", "آج کی حدیث")
        SparkKind.REMINDER -> L("Today's reminder", "آج کی یاد دہانی")
    }
    Block(title) {
        BodyText(spark.text.str())
        spark.ref?.let { MutedText(it.str(), Modifier.padding(top = 6.dp)) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            Link(L("Dua of the day", "آج کی دعا"), { nav.open(Page.DUA, Duas.ofTheDay(phase.today.date).id) })
            Link(L("Share", "شیئر کریں"), { nav.open(Page.SHARE, "spark") })
        }
    }
}

// --------------------------------------------------------------------- sheets

/** Today's fast: three equal answers, so no answer looks like the "right" one. */
@Composable
fun FastSheet(period: RamadanPeriod, day: Int, current: FastMark, isToday: Boolean, onDismiss: () -> Unit) {
    val nav = LocalNav.current
    val view = LocalView.current
    val lang = LocalLang.current
    fun pick(m: FastMark) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        onDismiss()
        nav.celebrate(Repo.markFast(period.hijriYear, day, m))
    }
    RiseSheet(onDismiss) {
        TitleText(if (isToday) L("Today's fast", "آج کا روزہ") else L("Fast $day", "$day رمضان کا روزہ"))
        MutedText(
            Fmt.date(period.dateOf(day), lang, "EEEE d MMMM") + " · " + L("$day Ramadan", "$day رمضان"),
            Modifier.padding(top = 2.dp),
        )
        if (current != FastMark.NONE) {
            MutedText(
                L("Now marked: ", "ابھی درج: ") + when (current) {
                    FastMark.FASTED -> L("fasted", "روزہ رکھا")
                    FastMark.EXCUSED -> L("excused", "عذر")
                    else -> L("missed", "چھوٹ گیا")
                },
                Modifier.padding(top = 2.dp),
            )
        }
        Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RiseButton(L("I fasted", "میں نے روزہ رکھا"), { pick(FastMark.FASTED) })
            RiseButton(L("Excused", "عذر"), { pick(FastMark.EXCUSED) })
            RiseButton(L("I missed it", "چھوٹ گیا"), { pick(FastMark.MISSED) })
        }
        MutedText(
            L(
                "Excused is for illness, travel or another valid reason. It counts the same as a fast. The app never asks why, and your groups can't tell the difference.",
                "عذر بیماری، سفر یا کسی اور جائز وجہ کے لیے ہے۔ یہ روزے کی طرح شمار ہوتا ہے۔ ایپ کبھی وجہ نہیں پوچھتی، اور آپ کے گروپس کو فرق معلوم نہیں ہوتا۔",
            ),
            Modifier.padding(top = 16.dp),
        )
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
            if (current != FastMark.NONE) {
                Link(L("Clear", "صاف کریں"), { pick(FastMark.NONE) }, Modifier.padding(horizontal = 16.dp), chevron = false)
            }
            Link(L("Cancel", "منسوخ"), onDismiss, Modifier.padding(horizontal = 16.dp), chevron = false)
        }
    }
}

/** The prayer to mark now: the latest one whose time has started today and that is not marked yet. */
@Composable
fun rememberDuePrayer(s: AppSettings, book: DayBook): Salah? {
    val clock = LocalClock.current
    val cfg = s.timeConfig()
    val zone = remember(s) { ZoneId.of(cfg.city.zone) }
    val now = zonedNow(clock.value, zone)
    val date = now.toLocalDate()
    val times = remember(date, s) { TimesEngine.dayTimes(cfg, date) }
    val minute = clock.value / 60
    return remember(minute, book, times) {
        Salah.entries.lastOrNull { salah ->
            val start = times.prayers.first { it.key == salah.key }.time
            !now.isBefore(start) && book.mark(date, salah) == PrayerMark.NONE
        }
    }
}

/** How a marked prayer reads in a list. */
@Composable
fun markLabel(m: PrayerMark): String = when (m) {
    PrayerMark.PRAYED -> L("Prayed", "پڑھ لی")
    PrayerMark.JAMAAT -> L("With jamaat", "باجماعت")
    PrayerMark.LATE -> L("Prayed late", "دیر سے پڑھی")
    PrayerMark.MISSED -> L("Missed", "چھوٹ گئی")
    PrayerMark.EXCUSED -> L("Excused", "عذر")
    PrayerMark.NONE -> L("Not marked", "درج نہیں")
}

/** Mark one prayer. Like the fast, every answer is the same kind of button. */
@Composable
fun PrayerSheet(date: LocalDate, salah: Salah, s: AppSettings, book: DayBook, onDismiss: () -> Unit) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val view = LocalView.current
    val lang = LocalLang.current
    val is24 = LocalIs24.current
    val current = book.mark(date, salah)
    val time = remember(date, s) { TimesEngine.dayTimes(s.timeConfig(), date).prayers.first { it.key == salah.key }.time }
    fun pick(m: PrayerMark) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        onDismiss()
        Notifier.cancel(ctx, Notifier.prayerId(salah))
        nav.celebrate(Repo.setPrayer(date, salah, m))
    }
    RiseSheet(onDismiss) {
        TitleText(salah.label.str())
        MutedText(Fmt.date(date, lang, "EEEE d MMMM") + " · " + Fmt.time(time, is24), Modifier.padding(top = 2.dp))
        if (current != PrayerMark.NONE) MutedText(L("Now marked: ", "ابھی درج: ") + markLabel(current), Modifier.padding(top = 2.dp))
        Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RiseButton(L("Prayed", "پڑھ لی"), { pick(PrayerMark.PRAYED) })
            RiseButton(L("Prayed in jamaat", "باجماعت پڑھی"), { pick(PrayerMark.JAMAAT) })
            RiseButton(L("Prayed late", "دیر سے پڑھی"), { pick(PrayerMark.LATE) })
            RiseButton(L("Missed", "چھوٹ گئی"), { pick(PrayerMark.MISSED) })
            RiseButton(L("Excused", "عذر"), { pick(PrayerMark.EXCUSED) })
        }
        MutedText(
            L(
                "Jamaat brings 27 times the reward (Sahih al-Bukhari 645). A missed prayer goes to your qaza list. Excused is for menstruation, illness or travel, and keeps your streak.",
                "باجماعت نماز کا ثواب 27 گنا ہے (صحیح بخاری 645)۔ چھوٹی نماز قضا کی فہرست میں چلی جاتی ہے۔ عذر حیض، بیماری یا سفر کے لیے ہے، اور تسلسل قائم رہتا ہے۔",
            ),
            Modifier.padding(top = 16.dp),
        )
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
            if (current != PrayerMark.NONE) {
                Link(L("Clear", "صاف کریں"), { pick(PrayerMark.NONE) }, Modifier.padding(horizontal = 16.dp), chevron = false)
            }
            Link(L("Cancel", "منسوخ"), onDismiss, Modifier.padding(horizontal = 16.dp), chevron = false)
        }
    }
}

/** Quranic Arabic in Amiri, always right-to-left and centred. */
@Composable
fun ArabicText(text: String, size: Int = 24, color: Color = RiseColors.Text) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text, color = color, fontFamily = Amiri, fontSize = size.sp, lineHeight = (size * 1.85f).sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            style = TextStyle(lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)),
        )
    }
}

// --------------------------------------------------------------- moon sighting

enum class MoonQuestion { START, EID }

/** The two evenings the moon decides something: the start of Ramadan, and whether Eid is tomorrow. */
private fun moonQuestion(phase: Phase, s: AppSettings, flags: Set<String>): MoonQuestion? {
    val p = phase.period
    val date = phase.today.date
    val year = p.hijriYear
    if ((date == p.start.minusDays(1) || date == p.start) && "moonOk_$year" !in flags) return MoonQuestion.START
    if (p.dayOf(date) == 29 && s.lengthFor(year) == null) return MoonQuestion.EID
    return null
}

@Composable
private fun MoonBlock(q: MoonQuestion, phase: Phase, onAnswer: () -> Unit) {
    val lang = LocalLang.current
    val start = Fmt.date(phase.period.start, lang, "EEEE d MMMM")
    Block(if (q == MoonQuestion.START) L("Moon sighting", "رویتِ ہلال") else L("Is Eid tomorrow?", "کیا کل عید ہے؟"), top = 28.dp) {
        MutedText(
            if (q == MoonQuestion.START) L(
                "We expect the first fast on $start. If your country announced another day, tell us so alarms ring on the right morning.",
                "پہلا روزہ $start کو متوقع ہے۔ اگر آپ کے ملک میں کسی اور دن کا اعلان ہوا ہے تو بتائیں تاکہ الارم صحیح صبح بجے۔",
            ) else L(
                "After tonight's moon-sighting announcement, tell us, so no Sehri alarm rings on Eid morning.",
                "آج رات چاند کے اعلان کے بعد بتائیں، تاکہ عید کی صبح سحری کا الارم نہ بجے۔",
            ),
        )
        Link(L("Answer", "جواب دیں"), onAnswer)
    }
}

@Composable
private fun MoonSheet(q: MoonQuestion, phase: Phase, s: AppSettings, onDismiss: () -> Unit) {
    val lang = LocalLang.current
    val p = phase.period
    val year = p.hijriYear
    val shift = s.shiftFor(year)
    RiseSheet(onDismiss) {
        if (q == MoonQuestion.START) {
            TitleText(L("When is the first fast?", "پہلا روزہ کب ہے؟"))
            MutedText(L("Pick the day your country announced.", "وہ دن چنیں جس کا آپ کے ملک میں اعلان ہوا۔"), Modifier.padding(top = 2.dp))
            Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(-1, 0, 1).forEach { d ->
                    RiseButton(Fmt.date(p.start.plusDays(d.toLong()), lang, "EEEE d MMMM"), {
                        if (d != 0) Repo.setMoonCorrection(year, shift = shift + d)
                        Repo.setFlag("moonOk_$year")
                        onDismiss()
                    })
                }
            }
        } else {
            TitleText(L("Is Eid tomorrow?", "کیا کل عید ہے؟"))
            MutedText(L("Answer after the moon-sighting announcement.", "چاند کے اعلان کے بعد جواب دیں۔"), Modifier.padding(top = 2.dp))
            Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RiseButton(L("Yes, Eid is tomorrow", "جی، کل عید ہے"), { Repo.setMoonCorrection(year, length = 29); onDismiss() })
                RiseButton(L("No, one more fast", "نہیں، ایک روزہ اور"), { Repo.setMoonCorrection(year, length = 30); onDismiss() })
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
            Link(L("Not yet", "ابھی نہیں"), onDismiss, chevron = false)
        }
    }
}

// --------------------------------------------------------------- get ready

private data class PrepItem(val key: String, val en: String, val ur: String, val page: Page?)

private val prepItems = listOf(
    PrepItem("prep_goals", "Set your Ramadan goals", "رمضان کے اہداف طے کریں", Page.GOALS),
    PrepItem("prep_alarm", "Test your Sehri alarm", "سحری الارم ٹیسٹ کریں", Page.ALARMS),
    PrepItem("prep_widget", "Add the countdown widget to your home screen", "ہوم اسکرین پر کاؤنٹ ڈاؤن ویجٹ لگائیں", null),
    PrepItem("prep_duas", "Learn the Sehri, Iftar and Ashra duas", "سحری، افطار اور عشروں کی دعائیں سیکھیں", Page.DUAS),
    PrepItem("prep_zakat", "Work out your Zakat", "اپنی زکوٰۃ کا حساب لگائیں", Page.ZAKAT),
)

/** "Get ready": a short checklist before Ramadan. Each row opens the place to do it. */
@Composable
fun PrepScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val flags by Repo.flags.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val phase = rememberPhase(s)
    val done = prepItems.count { it.key in flags }
    // Owed fasts from the previous Ramadan, if the user tracked it here.
    val owed = logs.values.filter { it.hijriYear < phase.period.hijriYear }.maxByOrNull { it.hijriYear }?.owedFasts ?: 0
    PageFrame(L("Get ready", "تیاری")) {
        item { MutedText(L("$done of ${prepItems.size} done. Each row opens the place to do it.", "${prepItems.size} میں سے $done مکمل۔ ہر قطار اسی جگہ لے جاتی ہے۔")) }
        item {
            Column {
                Hairline()
                prepItems.forEach { item ->
                    LinkRow(
                        L(item.en, item.ur),
                        onClick = {
                            if (item.page != null) {
                                if (item.key != "prep_alarm") Repo.setFlag(item.key)
                                nav.push(item.page)
                            } else {
                                Repo.setFlag(item.key)
                                showWidgetHelp(ctx)
                            }
                        },
                        value = if (item.key in flags) L("Done", "مکمل") else null,
                    )
                }
            }
        }
        if (owed > 0) {
            item {
                MutedText(
                    L(
                        "You have $owed fasts to make up from last Ramadan. Make them up before this one, and log them in Journey.",
                        "پچھلے رمضان کے $owed روزے باقی ہیں۔ اس رمضان سے پہلے رکھ لیں، اور سفر میں درج کریں۔",
                    ),
                )
            }
        }
    }
}

/** Asks the launcher to pin the widget where supported; otherwise the user adds it by long-pressing the home screen. */
private fun showWidgetHelp(ctx: Context) {
    val mgr = android.appwidget.AppWidgetManager.getInstance(ctx)
    val provider = android.content.ComponentName(ctx, com.ramadanrise.app.widget.RiseWidget::class.java)
    if (mgr != null && mgr.isRequestPinAppWidgetSupported) {
        mgr.requestPinAppWidget(provider, null, null)
    } else {
        android.widget.Toast.makeText(
            ctx,
            if (Repo.settings.value.lang == Lang.UR) "ہوم اسکرین کو دبا کر رکھیں › ویجٹس › رمضان رائز"
            else "Long-press your home screen › Widgets › Ramadan Rise",
            android.widget.Toast.LENGTH_LONG,
        ).show()
    }
}
