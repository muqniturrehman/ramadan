package com.ramadanrise.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.QiblaCalc
import com.ramadanrise.app.core.RamadanLog
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.core.DayBook
import com.ramadanrise.app.core.DayTimes
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.PrayerKey
import com.ramadanrise.app.core.PrayerMark
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.data.Repo
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** Reminders of why prayer matters, one a day. */
private val salahVirtues = listOf(
    Tx("“The first deed a servant will be asked about on the Day of Resurrection is his prayer.”", "”قیامت کے دن بندے سے سب سے پہلے نماز کا حساب لیا جائے گا۔“") to
        Tx("Sunan an-Nasa'i 465 (sahih)", "سنن نسائی 465 (صحیح)"),
    Tx("“The five prayers are like a river at your door in which you bathe five times a day — no dirt remains.”", "”پانچ نمازیں ایسی ہیں جیسے تمہارے دروازے پر نہر ہو جس میں تم روزانہ پانچ بار نہاؤ — کوئی میل باقی نہیں رہتا۔“") to
        Tx("Sahih Muslim 667", "صحیح مسلم 667"),
    Tx("“Prayer in congregation is twenty-seven times better than prayer alone.”", "”باجماعت نماز اکیلے کی نماز سے ستائیس درجے افضل ہے۔“") to
        Tx("Sahih al-Bukhari 645", "صحیح بخاری 645"),
    Tx("“Whoever prays the two cool prayers (Fajr and Asr) will enter Paradise.”", "”جو دو ٹھنڈی نمازیں (فجر اور عصر) پڑھے وہ جنت میں داخل ہوگا۔“") to
        Tx("Sahih al-Bukhari 574", "صحیح بخاری 574"),
    Tx("“The most beloved deed to Allah is prayer at its proper time.”", "”اللہ کو سب سے محبوب عمل وقت پر نماز پڑھنا ہے۔“") to
        Tx("Sahih al-Bukhari 527", "صحیح بخاری 527"),
    Tx("“Whoever prays Fajr is under the protection of Allah.”", "”جس نے فجر کی نماز پڑھی وہ اللہ کی حفاظت میں ہے۔“") to
        Tx("Sahih Muslim 657", "صحیح مسلم 657"),
)

@Composable
fun PrayersScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val book by Repo.book.collectAsStateWithLifecycle()
    val qaza by Repo.qaza.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    val clock = LocalClock.current
    val cfg = s.timeConfig()
    val zone = remember(s) { ZoneId.of(cfg.city.zone) }
    val now = zonedNow(clock.value, zone)
    val today = now.toLocalDate()
    val times = remember(today, s) { TimesEngine.dayTimes(cfg, today) }
    val due = rememberDuePrayer(s, book)
    val totals = remember(book) { book.totals() }
    val owed = qaza.owedTotal(totals)
    var sheet by remember { mutableStateOf<Salah?>(null) }
    val phase = rememberPhase(s)
    val log = logs[phase.period.hijriYear] ?: RamadanLog(phase.period.hijriYear)
    val dayKey = phase.period.dayOf(phase.today.date) ?: phase.today.date.toEpochDay().toInt()
    val dhikr = if (log.dhikrDay == dayKey) log.dhikrToday else 0
    val qibla = remember(s) { QiblaCalc.bearing(cfg.city.lat, cfg.city.lng).roundToInt() }

    TabPage(
        header = { PrayersHero(today, now, times, book, due, s) },
        action = if (due != null) L("Mark ${due.label.en}", "${due.label.ur} درج کریں") to { sheet = due }
        else L("Share today's prayers", "آج کی نمازیں شیئر کریں") to { nav.open(Page.SHARE, "today") },
        bleed = true,
        actionIcon = if (due == null) RiseIcons.Share else null,
    ) {
        item { PrayerList(today, today, now, times, book, due, Modifier.padding(top = 6.dp)) { sheet = it } }
        item { WeekBlock(today, now, times, book) }
        item {
            Column(Modifier.padding(top = 24.dp)) {
                SectionTitle(L("Tools", "اوزار"))
                val tiles = listOf(
                    ToolSpec(RiseIcons.Compass, L("Qibla", "قبلہ"), L("$qibla° from north", "شمال سے $qibla°"), Accent.sky) { nav.push(Page.QIBLA) },
                    ToolSpec(RiseIcons.Beads, L("Tasbeeh", "تسبیح"), if (dhikr > 0) L("$dhikr counted today", "آج $dhikr") else L("Count your dhikr", "ذکر گنیں"), RiseColors.Progress) { nav.push(Page.TASBEEH) },
                    ToolSpec(RiseIcons.Calendar, L("Timetable", "اوقات"), L("30 days, to share", "30 دن، شیئر کے لیے"), Accent.coral) { nav.push(Page.TIMETABLE) },
                    ToolSpec(RiseIcons.Clock, L("Qaza", "قضا"), if (owed == 0) L("Nothing to make up", "کوئی قضا نہیں") else L("$owed to make up", "$owed باقی"), RiseColors.Tap) { nav.push(Page.QAZA) },
                )
                TileGrid(tiles.size) { i, m -> ToolTile(tiles[i], m) }
            }
        }
    }
    sheet?.let { salah -> PrayerSheet(today, salah, s, book) { sheet = null } }
}

/** When the prayer that's due stops being on time: the start of the next one (Isha runs to Fajr). */
private fun endOf(salah: Salah, times: DayTimes, cfg: com.ramadanrise.app.core.TimeConfig): ZonedDateTime = when (salah) {
    Salah.FAJR -> times.sunrise
    Salah.DHUHR -> times.asr
    Salah.ASR -> times.maghrib
    Salah.MAGHRIB -> times.isha
    Salah.ISHA -> TimesEngine.dayTimes(cfg, times.date.plusDays(1)).fajr
}

/**
 * The top of Prayers: a dusk sky with a ring of five parts, one per prayer, lit as they're marked, and what to do
 * now: the prayer that's due and when its time ends, or the next one and when it starts.
 */
@Composable
private fun PrayersHero(today: LocalDate, now: ZonedDateTime, times: DayTimes, book: DayBook, due: Salah?, s: AppSettings) {
    val lang = LocalLang.current
    val is24 = LocalIs24.current
    val cfg = s.timeConfig()
    val sub = Fmt.date(today, lang, if (lang == Lang.UR) "EEEE، d MMMM" else "EEEE, d MMMM") + " · " + cfg.city.name.str()
    val count = Salah.entries.count { val m = book.mark(today, it); m.prayed || m == PrayerMark.EXCUSED }
    val nextSalah = Salah.entries.firstOrNull { now.isBefore(times.prayers.first { p -> p.key == it.key }.time) }
    val (label, name, line) = when {
        due != null -> Triple(
            L("Now", "ابھی"), due.label.str(),
            L("Pray before ${Fmt.time(endOf(due, times, cfg), is24)}", "${Fmt.time(endOf(due, times, cfg), is24)} سے پہلے پڑھیں"),
        )
        nextSalah != null -> {
            val at = times.prayers.first { it.key == nextSalah.key }.time
            Triple(L("Next", "اگلی"), nextSalah.label.str(), L("At ${Fmt.time(at, is24)}", "${Fmt.time(at, is24)} پر") + " · " + inShort(ChronoUnit.MINUTES.between(now, at) + 1))
        }
        else -> {
            val fajr = TimesEngine.dayTimes(cfg, today.plusDays(1)).fajr
            Triple(L("Next", "اگلی"), Salah.FAJR.label.str(), L("Tomorrow at ${Fmt.time(fajr, is24)}", "کل ${Fmt.time(fajr, is24)} پر"))
        }
    }
    val segs = Salah.entries.map { salah ->
        val m = book.mark(today, salah)
        when {
            m == PrayerMark.JAMAAT -> RiseColors.Progress
            m.prayed -> RiseColors.Tap
            m == PrayerMark.EXCUSED -> RiseColors.Excused
            salah == due -> RiseColors.Tap.copy(alpha = .45f)
            else -> Color(0x38FFDCB4)
        }
    }
    val dusk = Brush.verticalGradient(listOf(Color(0xFF172B5E), Color(0xFF3A3466), RiseColors.Night))
    val ring: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PrayerRing(segs, count)
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                Text(label, color = SkyInk.Soft, style = MaterialTheme.typography.bodySmall)
                Text(name, color = SkyInk.Title, style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp, lineHeight = 40.sp), maxLines = 1)
                Text(line, color = SkyInk.Text.copy(alpha = .85f), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
    if (!RiseColors.light) {
        Box(Modifier.fillMaxWidth().background(dusk)) {
            StarsCanvas(Modifier.fillMaxWidth().height(150.dp), 10, 9, .5f)
            Column(Modifier.statusBarsPadding().padding(start = Margin, end = Margin, top = 28.dp, bottom = 26.dp)) {
                Text(L("Prayers", "نماز"), color = SkyInk.Title, style = MaterialTheme.typography.headlineMedium)
                Text(sub, color = SkyInk.Soft, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 3.dp))
                Spacer(Modifier.height(18.dp))
                ring()
            }
        }
    } else {
        Column(Modifier.statusBarsPadding().padding(start = Margin, end = Margin, top = 28.dp, bottom = 20.dp)) {
            TitleOnPage(L("Prayers", "نماز"), sub)
            Box(
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF172B5E), Color(0xFF3A3466))))
                    .padding(18.dp),
            ) {
                StarsCanvas(Modifier.matchParentSize(), 10, 9, .5f)
                ring()
            }
        }
    }
}

/** A tab's title on the page itself, in the look's heading font, with a line under it. */
@Composable
fun TitleOnPage(title: String, sub: String?) {
    Text(title, color = RiseColors.Text, style = MaterialTheme.typography.headlineMedium)
    if (sub != null) Text(sub, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 3.dp))
}

/** Five arcs around the day's count, one per prayer, in the order they're prayed. */
@Composable
private fun PrayerRing(segs: List<Color>, count: Int) {
    Box(Modifier.size(128.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(128.dp)) {
            val k = size.width / 128f
            val r = 54f * k
            val sw = 11f * k
            val tl = Offset(center.x - r, center.y - r)
            val sz = Size(2 * r, 2 * r)
            // Each prayer gets 15% of the circle; the round caps close most of the gap.
            segs.forEachIndexed { i, c ->
                val start = -90f + 9f + i * 72f
                drawArc(c, start, 360f * .15f, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // "2/5" reads left to right in Urdu too.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$count", color = SkyInk.Title, style = numStyle(34f, FontWeight.SemiBold).copy(lineHeight = 36.sp))
                    Text("/5", color = SkyInk.Title.copy(alpha = .6f), style = numStyle(18f, FontWeight.Medium), modifier = Modifier.padding(bottom = 3.dp))
                }
            }
            Text(L("today", "آج"), color = SkyInk.Soft, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/**
 * A day's prayers and sunrise on one card, one row each: a small lantern, the name, the time, and how it stands.
 * A prayer whose time has come opens the sheet to mark it; sunrise and prayers still to come are plain rows.
 */
@Composable
private fun PrayerList(
    date: LocalDate,
    today: LocalDate,
    now: ZonedDateTime,
    times: DayTimes,
    book: DayBook,
    due: Salah?,
    modifier: Modifier = Modifier,
    onPick: (Salah) -> Unit,
) {
    val is24 = LocalIs24.current
    val next = times.prayers.firstOrNull { it.key != PrayerKey.SUNRISE && it.time.isAfter(now) }?.key
    RowCard(modifier) {
        times.prayers.forEach { slot ->
            val salah = Salah.of(slot.key)
            val time = Fmt.time(slot.time, is24)
            if (salah == null) {
                Column {
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) { Icon(RiseIcons.Sunrise, null, tint = RiseColors.Muted, modifier = Modifier.size(20.dp)) }
                        Spacer(Modifier.width(14.dp))
                        Text(slot.key.label.str(), color = RiseColors.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(time, color = RiseColors.Muted, style = numStyle(15f, FontWeight.Normal), modifier = Modifier.width(78.dp))
                        Text(L("Fajr time ends", "فجر کا وقت ختم"), color = RiseColors.Muted, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.width(114.dp))
                    }
                    Hairline()
                }
                return@forEach
            }
            val mark = book.mark(date, salah)
            val started = date.isBefore(today) || !now.isBefore(slot.time)
            val isDue = date == today && salah == due
            val state = when {
                mark.prayed -> LanternState.LIT
                mark == PrayerMark.EXCUSED -> LanternState.EXCUSED
                isDue -> LanternState.DUE
                else -> LanternState.UNLIT
            }
            val click = if (started || mark != PrayerMark.NONE) Modifier.clickable(role = Role.Button) { onPick(salah) } else Modifier
            Column {
                Row(Modifier.fillMaxWidth().then(click).heightIn(min = 64.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Lantern(state, width = 24.dp, badge = mark == PrayerMark.JAMAAT)
                    Spacer(Modifier.width(14.dp))
                    Text(salah.label.str(), color = RiseColors.Text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1)
                    Text(time, color = RiseColors.Dim, style = numStyle(15f, FontWeight.Normal), modifier = Modifier.width(78.dp), maxLines = 1)
                    Row(Modifier.width(114.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        when {
                            mark != PrayerMark.NONE -> StatusChip(
                                shortMark(mark),
                                when (mark) {
                                    PrayerMark.JAMAAT -> ChipKind.JAMAAT
                                    PrayerMark.MISSED -> ChipKind.QUIET
                                    else -> ChipKind.DONE
                                },
                            )
                            isDue -> StatusChip(L("Due now", "ابھی"), ChipKind.DUE)
                            started -> StatusChip(L("Mark", "درج کریں"), ChipKind.ACTION)
                            slot.key == next && date == today ->
                                Text(inShort(ChronoUnit.MINUTES.between(now, slot.time) + 1), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        }
                        if (started || mark != PrayerMark.NONE) {
                            Spacer(Modifier.width(4.dp))
                            Chevron(color = RiseColors.Muted, size = 18.dp)
                        } else Spacer(Modifier.width(22.dp))
                    }
                }
                Hairline()
            }
        }
    }
}

/** A mark in one word, for chips. */
@Composable
fun shortMark(m: PrayerMark): String = when (m) {
    PrayerMark.PRAYED -> L("Prayed", "ادا")
    PrayerMark.JAMAAT -> L("Jamaat", "جماعت")
    PrayerMark.LATE -> L("Late", "تاخیر")
    PrayerMark.MISSED -> L("Missed", "قضا")
    PrayerMark.EXCUSED -> L("Excused", "عذر")
    PrayerMark.NONE -> ""
}

/** A small tick in the progress colour: something is done. Never tappable on its own. */
@Composable
fun Tick(modifier: Modifier = Modifier, size: Dp = 18.dp, color: Color = RiseColors.Progress) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 24f
        val p = Path().apply {
            moveTo(5f * u, 12.5f * u)
            lineTo(9.5f * u, 17f * u)
            lineTo(19f * u, 7.5f * u)
        }
        drawPath(p, color, style = Stroke(2.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** "in 2 h 5 min". */
@Composable
fun inShort(minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (LocalLang.current == Lang.UR) {
        when {
            h > 0 && m > 0 -> "$h گھنٹے $m منٹ میں"
            h > 0 -> "$h گھنٹے میں"
            else -> "$m منٹ میں"
        }
    } else {
        when {
            h > 0 && m > 0 -> "in $h h $m min"
            h > 0 -> "in $h h"
            else -> "in $m min"
        }
    }
}

/** The last seven days: five dots a day, one per prayer, in the colour of how it was marked. Not tappable. */
@Composable
private fun WeekBlock(today: LocalDate, now: ZonedDateTime, times: DayTimes, book: DayBook) {
    val nav = LocalNav.current
    val lang = LocalLang.current
    val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val full = days.count { book.complete(it) && book.prayedOn(it) > 0 }
    val best = remember(book) { book.bestStreak() }
    val fajr = days.count { val m = book.mark(it, Salah.FAJR); m == PrayerMark.PRAYED || m == PrayerMark.JAMAAT }
    val empty = if (RiseColors.light) RiseColors.Hairline2 else Color(0x38FFDCB4)
    val prog = RiseColors.Progress
    val tap = RiseColors.Tap
    val excused = RiseColors.Excused
    SurfaceCard(Modifier.padding(top = 22.dp), padding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("This week", "یہ ہفتہ"), color = RiseColors.Text, style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize * .9f), modifier = Modifier.weight(1f))
            Icon(RiseIcons.Star, null, tint = RiseColors.TonalInk, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                if (full == 1) L("1 perfect day", "1 مکمل دن") else L("$full perfect days", "$full مکمل دن"),
                color = RiseColors.TonalInk, style = MaterialTheme.typography.bodySmall,
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            days.forEach { d ->
                val isToday = d == today
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isToday) tap.copy(alpha = .10f) else Color.Transparent)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Salah.entries.forEach { salah ->
                        val m = book.mark(d, salah)
                        val started = !isToday || !now.isBefore(times.prayers.first { it.key == salah.key }.time)
                        Canvas(Modifier.size(12.dp)) {
                            val r = size.minDimension / 2
                            when {
                                m == PrayerMark.JAMAAT -> drawCircle(prog, r)
                                m.prayed -> drawCircle(tap, r)
                                m == PrayerMark.EXCUSED -> drawCircle(excused, r)
                                m == PrayerMark.MISSED -> drawCircle(empty, r)
                                isToday && started -> drawCircle(tap, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                                else -> drawCircle(empty, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                            }
                        }
                    }
                    Text(
                        Fmt.date(d, lang, "EEEEE"), color = if (isToday) tap else RiseColors.Dim,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (lang == Lang.UR) FontWeight.Normal else if (isToday) FontWeight.SemiBold else FontWeight.Medium),
                        maxLines = 1, textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Text(
            L("Best streak: $best days · Fajr on time: $fajr of 7", "بہترین تسلسل: $best دن · فجر وقت پر: 7 میں سے $fajr"),
            color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp),
        )
        Link(L("Earlier days", "پچھلے دن"), { nav.push(Page.EARLIER) }, Modifier.padding(top = 2.dp))
    }
}

// ----------------------------------------------------------------- earlier days

/** Mark prayers on earlier days, and see your totals. */
@Composable
fun EarlierDaysScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val book by Repo.book.collectAsStateWithLifecycle()
    val clock = LocalClock.current
    val lang = LocalLang.current
    val cfg = s.timeConfig()
    val zone = remember(s) { ZoneId.of(cfg.city.zone) }
    val now = zonedNow(clock.value, zone)
    val today = now.toLocalDate()
    var picked by rememberSaveable { mutableLongStateOf(today.minusDays(1).toEpochDay()) }
    val date = LocalDate.ofEpochDay(picked.coerceAtMost(today.toEpochDay()))
    val times = remember(date, s) { TimesEngine.dayTimes(cfg, date) }
    var sheet by remember { mutableStateOf<Salah?>(null) }
    val totals = remember(book) { book.totals() }
    val streak = book.streak(today)
    val best = remember(book) { book.bestStreak() }
    val jamaatPct = if (totals.prayed > 0) totals.jamaat * 100 / totals.prayed else 0

    PageFrame(L("Earlier days", "پچھلے دن")) {
        item {
            Column {
                TitleText(
                    when (date) {
                        today -> L("Today", "آج")
                        today.minusDays(1) -> L("Yesterday", "کل")
                        else -> Fmt.date(date, lang, "EEEE")
                    },
                )
                MutedText(Fmt.date(date, lang, "d MMMM yyyy"))
                Row(Modifier.fillMaxWidth()) {
                    Link(L("Day before", "اس سے پہلے کا دن"), { picked = date.minusDays(1).toEpochDay() }, chevron = false)
                    Spacer(Modifier.weight(1f))
                    Link(L("Day after", "اگلا دن"), { picked = date.plusDays(1).toEpochDay() }, enabled = date.isBefore(today))
                }
            }
        }
        item { PrayerList(date, today, now, times, book, null) { sheet = it } }
        item {
            Section(L("Your salah", "آپ کی نماز"), top = 20.dp) {
                InfoRow(L("Days in a row with all five", "مسلسل دن، پانچوں نمازیں"), "$streak")
                InfoRow(L("Best run", "بہترین سلسلہ"), "$best")
                InfoRow(L("Full days", "مکمل دن"), "${totals.perfectDays}")
                InfoRow(L("Prayers marked", "درج نمازیں"), Fmt.num(totals.prayed.toLong()))
                InfoRow(L("Fajr prayed", "فجر ادا کی"), "${totals.fajr}")
                InfoRow(L("In jamaat", "باجماعت"), "$jamaatPct%")
            }
        }
        item {
            val (text, ref) = salahVirtues[Math.floorMod(today.toEpochDay(), salahVirtues.size.toLong()).toInt()]
            Block(L("Why it matters", "نماز کی اہمیت"), top = 12.dp) {
                BodyText(text.str())
                MutedText(ref.str(), Modifier.padding(top = 6.dp))
            }
        }
    }
    sheet?.let { salah -> PrayerSheet(date, salah, s, book) { sheet = null } }
}

// ------------------------------------------------------------------------ qaza

/** An estimate of old missed prayers, and a count of the ones made up. */
@Composable
fun QazaScreen() {
    val qaza by Repo.qaza.collectAsStateWithLifecycle()
    val book by Repo.book.collectAsStateWithLifecycle()
    val totals = remember(book) { book.totals() }
    val view = LocalView.current
    var sheet by remember { mutableStateOf(false) }
    val owed = qaza.owedTotal(totals)
    PageFrame(
        L("Qaza prayers", "قضا نمازیں"),
        action = if (owed > 0) L("I made one up", "میں نے ایک قضا ادا کی") to { sheet = true } else null,
    ) {
        item {
            Column {
                MutedText(L("To make up", "باقی قضا"))
                Text("$owed", color = RiseColors.Text, style = CountdownStyle)
                MutedText(
                    L(
                        "Missed prayers you mark are added here. Add older ones as an estimate. Each time you pray one, tap “I made one up”.",
                        "آپ کی درج کی گئی چھوٹی نمازیں یہاں شامل ہوتی ہیں۔ پرانی قضا کا اندازہ شامل کریں۔ ہر قضا پڑھنے پر ”میں نے ایک قضا ادا کی“ دبائیں۔",
                    ),
                    Modifier.padding(top = 6.dp),
                )
            }
        }
        Salah.entries.forEachIndexed { i, salah ->
            item {
                Section(salah.label.str(), sub = L("${qaza.owed(salah, totals)} to make up · ${qaza.madeUp[i]} made up", "${qaza.owed(salah, totals)} باقی · ${qaza.madeUp[i]} ادا"), top = 16.dp) {
                    Stepper(L("Older ones (estimate)", "پرانی (اندازہ)"), qaza.estimate[i], { v -> Repo.setQaza(qaza.withEstimate(salah, v)) }, 0..99_999, step = 1)
                }
            }
        }
        item {
            MutedText(
                L(
                    "Not sure how many you owe? Scholars advise a careful estimate that leaves no doubt. Ask a scholar you trust about your situation.",
                    "معلوم نہیں کتنی باقی ہیں؟ علماء ایسا محتاط اندازہ لگانے کا مشورہ دیتے ہیں جس میں شک نہ رہے۔ اپنی صورتحال کے لیے کسی معتبر عالم سے پوچھیں۔",
                ),
                Modifier.padding(top = 12.dp),
            )
        }
    }
    if (sheet) {
        RiseSheet({ sheet = false }) {
            TitleText(L("Which prayer did you make up?", "کون سی قضا ادا کی؟"))
            Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Salah.entries.forEachIndexed { i, salah ->
                    RiseButton(salah.label.str(), {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        Repo.setQaza(qaza.withMadeUp(salah, qaza.madeUp[i] + 1))
                        sheet = false
                    }, enabled = qaza.owed(salah, totals) > 0)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
                Link(L("Cancel", "منسوخ"), { sheet = false }, chevron = false)
            }
        }
    }
}

/** A coloured dot with a label, for legends. */
@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(10.dp)) { drawCircle(color, size.minDimension / 2, Offset(size.width / 2, size.height / 2)) }
        Spacer(Modifier.width(6.dp))
        Text(label, color = RiseColors.Muted, style = MaterialTheme.typography.bodyLarge)
    }
}
