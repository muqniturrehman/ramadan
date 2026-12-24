package com.ramadanrise.app.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.BuildConfig
import com.ramadanrise.app.alarm.Notifier
import com.ramadanrise.app.core.AppSettings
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
import com.ramadanrise.app.core.PrayerMark
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.RamadanPeriod
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.Spark
import com.ramadanrise.app.core.ThemeId
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.core.Tx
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
    val nav = LocalNav.current
    val phase = rememberPhase(s)
    val period = phase.period
    val log = logs[period.hijriYear] ?: RamadanLog(period.hijriYear)
    val days = checkDays(phase)
    val due = rememberDuePrayer(s, book)
    var fastSheet by remember { mutableStateOf(false) }
    var prayerSheet by remember { mutableStateOf<Salah?>(null) }
    var moonSheet by remember { mutableStateOf<MoonQuestion?>(null) }

    val fastDay = days.fast
    // One main button: the prayer that is due, otherwise sharing the day. The fast has its own pill on its card.
    val action: Pair<String, () -> Unit> =
        if (due != null) L("Mark ${due.label.en}", "${due.label.ur} درج کریں") to { prayerSheet = due }
        else L("Share today", "آج کا دن شیئر کریں") to { nav.open(Page.SHARE, "today") }
    val moon = moonQuestion(phase, s, flags)

    TabPage(header = { TodaySky(phase, s) }, action = action, bleed = true, actionIcon = if (due == null) RiseIcons.Share else null) {
        if (BuildConfig.DEBUG) item { TestModeBanner() }
        moon?.let { q -> item { MoonBlock(q, phase) { moonSheet = q } } }
        when (phase.kind) {
            PhaseKind.FASTING, PhaseKind.NIGHT -> item { FastCard(phase, fastDay, log) { fastSheet = true } }
            PhaseKind.CHAND_RAAT -> {
                item { ChandRaatBlock(log) }
                if (fastDay != null && log.fast(fastDay) == FastMark.NONE) item { FastCard(phase, fastDay, log) { fastSheet = true } }
            }
            PhaseKind.BEFORE_RAMADAN -> item { RamadanSoonBlock(period, phase) }
            PhaseKind.AFTER_RAMADAN -> item { EidBlock(log) }
        }
        item { PrayerLanterns(s, book, due) { prayerSheet = it } }
        item { DayCard(phase) }
    }

    if (fastSheet && fastDay != null) {
        FastSheet(period, fastDay, log.fast(fastDay), isToday = period.dateOf(fastDay) == phase.today.date) { fastSheet = false }
    }
    prayerSheet?.let { salah -> PrayerSheet(phase.today.date, salah, s, book) { prayerSheet = null } }
    moonSheet?.let { q -> MoonSheet(q, phase, s) { moonSheet = null } }
}

// ----------------------------------------------------------------------- sky

/** What the countdown counts down to, the times it runs between, and the line under it. */
private data class Span(val label: String, val target: ZonedDateTime, val from: ZonedDateTime, val line: String)

@Composable
private fun rememberSpan(phase: Phase, s: AppSettings, now: ZonedDateTime): Span {
    val clock = LocalClock.current
    val is24 = LocalIs24.current
    val cfg = s.timeConfig()
    val t = phase.today
    val oddNight = phase.kind == PhaseKind.NIGHT && phase.day != null && phase.period.isOddLastTenNight(phase.day)
    return when {
        phase.kind == PhaseKind.FASTING && phase.target != null -> Span(
            L("Iftar in", "افطار میں"), phase.target, t.sehriEnd,
            L("Sehri ", "سحری ") + Fmt.time(t.sehriEnd, is24) + " · " + L("Iftar ", "افطار ") + Fmt.time(t.iftar, is24),
        )
        phase.kind == PhaseKind.NIGHT && phase.target != null -> {
            // After midnight the night began at yesterday's Iftar.
            val from = if (now.isBefore(t.sehriEnd)) remember(t.date, s) { TimesEngine.dayTimes(cfg, t.date.minusDays(1)).iftar } else t.iftar
            val sehri = Fmt.time(phase.target, is24)
            Span(
                L("Sehri ends in", "سحری ختم ہونے میں"), phase.target, from,
                when {
                    oddNight -> L("Tonight may be Laylatul Qadr", "آج کی رات شبِ قدر ہو سکتی ہے")
                    now.toLocalDate() == from.toLocalDate() -> L("Taraweeh tonight · Sehri ends $sehri", "آج رات تراویح · سحری $sehri تک")
                    else -> L("Sehri ends at $sehri", "سحری $sehri تک")
                },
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
                prev.key.label.str() + " " + Fmt.time(prev.time, is24) + " · " + next.key.label.str() + " " + Fmt.time(next.time, is24),
            )
        }
    }
}

/**
 * The top of Today: the sky as it is outside right now, with the countdown inside the sun's path. In Sandstone it
 * runs from edge to edge; Mushaf and Kashi show it through a framed window, like an illuminated page or a tile panel.
 */
@Composable
private fun TodaySky(phase: Phase, s: AppSettings) {
    val nav = LocalNav.current
    val clock = LocalClock.current
    val lang = LocalLang.current
    val cfg = s.timeConfig()
    val zone = remember(s) { ZoneId.of(cfg.city.zone) }
    val now = zonedNow(clock.value, zone)
    val t = phase.today
    val date = t.date
    val weekday = Fmt.date(date, lang, if (lang == Lang.UR) "EEEE، d MMMM" else "EEEE, d MMMM")
    val inRamadan = phase.period.dayOf(date) != null
    val hijri = Hijri.dayMonth(date, s)
    val title = if (inRamadan && hijri.isNotEmpty()) hijri else weekday
    val subtitle = if (inRamadan) weekday else hijri.ifEmpty { null }
    val span = rememberSpan(phase, s, now)
    val kind = remember(now.toEpochSecond() / 60, t) { skyAt(now, t) }
    val sunT: Float? = when {
        phase.kind == PhaseKind.FASTING -> {
            val total = (span.target.toEpochSecond() - span.from.toEpochSecond()).coerceAtLeast(1)
            ((now.toEpochSecond() - span.from.toEpochSecond()).toFloat() / total).coerceIn(0f, 1f)
        }
        phase.kind == PhaseKind.NIGHT -> null
        !now.isBefore(t.sunrise) && now.isBefore(t.maghrib) ->
            ((now.toEpochSecond() - t.sunrise.toEpochSecond()).toFloat() / (t.maghrib.toEpochSecond() - t.sunrise.toEpochSecond()).coerceAtLeast(1)).coerceIn(0f, 1f)
        else -> null
    }
    // The moon shows only in a sky with stars: in daylight a pale disc reads as a second sun.
    val moon = remember(now.toEpochSecond() / 3600) { moonPhaseAt(now.toEpochSecond()) }.takeIf { it.lit > .02f && kind.stars > 0 }
    val countdown = Fmt.hms(span.target.toEpochSecond() - clock.value)
    val city = s.city().name.str()

    if (!RiseColors.light) {
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        BoxWithConstraints(Modifier.fillMaxWidth().height(384.dp + top)) {
            val w = maxWidth
            SkyCanvas(kind, Modifier.matchParentSize(), sunT, moon, RiseColors.Night, cityHeight = if (w > 380.dp) 80.dp else 64.dp)
            Row(
                Modifier.fillMaxWidth().padding(start = Margin, end = Margin, top = top + 28.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = SkyInk.Title, style = MaterialTheme.typography.titleLarge.copy(fontSize = if (lang == Lang.UR) 22.sp else 20.sp).onSky(), maxLines = 1)
                    if (subtitle != null) Text(subtitle, color = SkyInk.Soft, style = MaterialTheme.typography.bodySmall.onSky(), modifier = Modifier.padding(top = 3.dp), maxLines = 1)
                }
                Spacer(Modifier.width(12.dp))
                CityPill(city, { nav.push(Page.CITY) }, glass = true)
            }
            SkyCountdown(span, countdown, Modifier.padding(top = top + (384.dp - 40.dp - (w / 2 - 23.dp) + 8.dp)), 68)
        }
    } else {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 14.dp, end = 14.dp, top = 28.dp)) {
            Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = RiseColors.Text, style = MaterialTheme.typography.headlineSmall.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize * 1.08f, lineHeight = MaterialTheme.typography.headlineSmall.lineHeight), maxLines = 1)
                    if (subtitle != null) Text(subtitle, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 3.dp), maxLines = 1)
                }
                Spacer(Modifier.width(12.dp))
                CityPill(city, { nav.push(Page.CITY) }, glass = false)
            }
            SkyWindow(Modifier.padding(top = 16.dp)) { w ->
                SkyCanvas(
                    kind, Modifier.matchParentSize(), sunT, moon,
                    if (RiseColors.theme == ThemeId.MUSHAF) Color(0xFF1B2350) else Color(0xFF081536),
                    cityHeight = if (w > 380.dp) 80.dp else 64.dp,
                )
                SkyCountdown(span, countdown, Modifier.padding(top = 296.dp - 40.dp - (w / 2 - 23.dp) + 8.dp), 62)
            }
        }
    }
}

/** The countdown on the sky: what it counts to, the big numbers, and one line of times. */
@Composable
private fun SkyCountdown(span: Span, countdown: String, modifier: Modifier, size: Int) {
    val urdu = LocalLang.current == Lang.UR
    // The stack must fit between the top of the sun's arc and the skyline. Nastaliq's tall font box would push it
    // into the skyline, so the Urdu lines (and the big numbers' empty top and bottom) take less room.
    Column(modifier.fillMaxWidth().padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            span.label, color = SkyInk.Text, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = if (urdu) 17.sp else 15.sp, fontWeight = if (urdu) FontWeight.Normal else FontWeight.Medium).onSky(),
            modifier = if (urdu) Modifier.squash(24.dp) else Modifier,
        )
        FitText(
            countdown,
            numStyle(size.toFloat(), FontWeight.SemiBold).copy(letterSpacing = (-1).sp, lineHeight = size.sp, textAlign = TextAlign.Center).onSky(glow = true),
            SkyInk.Title, Modifier.padding(top = if (urdu) 2.dp else 4.dp).squash((size * 1.03f).dp), minSize = 36.sp,
        )
        Text(
            span.line, color = SkyInk.Text, textAlign = TextAlign.Center, maxLines = 1,
            modifier = if (urdu) Modifier.padding(top = 4.dp).squash(22.dp) else Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = if (urdu) 14.sp else 13.sp).onSky(),
        )
    }
}

/** The framed window the light looks show the sky through. */
@Composable
private fun SkyWindow(modifier: Modifier, content: @Composable BoxScope.(Dp) -> Unit) {
    if (RiseColors.theme == ThemeId.MUSHAF) {
        val lapis = Color(0xFF1F3C88)
        val gold = Color(0xFFB8892A)
        val page = RiseColors.Night
        Box(modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, lapis, RoundedCornerShape(32.dp))
                    .padding(4.dp)
                    .border(2.dp, gold, RoundedCornerShape(27.dp))
                    .padding(2.dp),
            ) {
                BoxWithConstraints(Modifier.fillMaxWidth().height(296.dp).clip(RoundedCornerShape(23.dp))) { content(maxWidth) }
            }
            listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd).forEach { a ->
                Canvas(Modifier.align(a).offset(x = if (a == Alignment.TopStart || a == Alignment.BottomStart) (-7).dp else 7.dp, y = if (a == Alignment.TopStart || a == Alignment.TopEnd) (-7).dp else 7.dp).size(18.dp)) {
                    val k = size.width / 24f
                    val star = Path().apply {
                        val pts = listOf(12f to 1.5f, 14.6f to 7.5f, 20.9f to 6.1f, 17.5f to 11.5f, 20.9f to 16.9f, 14.6f to 15.5f, 12f to 21.5f, 9.4f to 15.5f, 3.1f to 16.9f, 6.5f to 11.5f, 3.1f to 6.1f, 9.4f to 7.5f)
                        pts.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * k, y * k) else lineTo(x * k, y * k) }
                        close()
                    }
                    drawPath(star, gold)
                    drawCircle(page, 2.4f * k, Offset(12 * k, 11.5f * k))
                }
            }
        }
    } else {
        val cobalt = Color(0xFF1D47C9)
        val teal = Color(0xFF0E9483)
        Box(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .drawBehind {
                    val cell = 7.dp.toPx()
                    var y = 0f
                    var row = 0
                    while (y < size.height) {
                        var x = 0f
                        var col = 0
                        while (x < size.width) {
                            drawRect(if ((row + col) % 2 == 0) cobalt else teal, Offset(x, y), Size(cell, cell))
                            x += cell; col++
                        }
                        y += cell; row++
                    }
                }
                .padding(7.dp),
        ) {
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .height(296.dp)
                    .border(2.dp, Color.White, RoundedCornerShape(23.dp))
                    .clip(RoundedCornerShape(23.dp)),
            ) { content(maxWidth) }
        }
    }
}

// -------------------------------------------------------------------- fast

/** The day's fast: a ring for the day, how it stands, and a pill to mark or change it. */
@Composable
private fun FastCard(phase: Phase, day: Int?, log: RamadanLog, onMark: () -> Unit) {
    if (day == null) {
        // The eve of Ramadan: the first fast starts at Sehri.
        InfoCard(
            L("Tomorrow's fast", "کل کا روزہ"),
            L("Ramadan Mubarak! The first fast begins at Sehri. Set your intention tonight.", "رمضان مبارک! پہلا روزہ سحری سے شروع ہوگا۔ آج رات نیت کر لیں۔"),
        )
        return
    }
    val clock = LocalClock.current
    val mark = log.fast(day)
    val streak = log.streak(day)
    val today = phase.period.dateOf(day) == phase.today.date
    val t = phase.today
    val fill = when {
        mark != FastMark.NONE -> 1f
        today && phase.kind == PhaseKind.FASTING ->
            ((clock.value - t.sehriEnd.toEpochSecond()).toFloat() / (t.iftar.toEpochSecond() - t.sehriEnd.toEpochSecond()).coerceAtLeast(1)).coerceIn(0f, 1f)
        else -> 1f
    }
    val ring = when (mark) {
        FastMark.FASTED -> RiseColors.Progress
        FastMark.EXCUSED -> RiseColors.Excused
        FastMark.MISSED -> RiseColors.Dim
        FastMark.NONE -> RiseColors.Tap
    }
    val title = when (mark) {
        FastMark.NONE -> if (today && phase.kind == PhaseKind.FASTING) L("Day $day · fasting", "روزہ $day · جاری") else L("Day $day · not marked yet", "روزہ $day · ابھی درج نہیں")
        FastMark.FASTED -> L("Day $day kept", "روزہ $day مکمل")
        FastMark.EXCUSED -> L("Day $day · excused", "روزہ $day · شرعی عذر")
        FastMark.MISSED -> L("Day $day · missed", "روزہ $day · رہ گیا")
    }
    val sub = when {
        mark == FastMark.MISSED -> L("You can make it up after Ramadan", "رمضان کے بعد قضا رکھ سکتے ہیں")
        streak > 0 -> L("$streak-day streak", "$streak دن کا تسلسل")
        mark == FastMark.NONE && today -> L("Mark it at Iftar", "افطار پر درج کریں")
        mark == FastMark.NONE -> L("How did it go?", "روزہ کیسا رہا؟")
        else -> L("Counts the same as a fast", "روزے کی طرح شمار ہوتا ہے")
    }
    Row(
        Modifier
            .padding(top = 18.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(RiseColors.Card)
            .border(1.dp, RiseColors.Hairline, RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DayRing(day, fill, ring)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = RiseColors.Text, style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize * .94f), maxLines = 2)
            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                if (streak > 0 && mark != FastMark.MISSED) {
                    Icon(RiseIcons.FlameFilled, null, tint = Color(0xFFF2A23A), modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(sub, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, maxLines = 2)
            }
        }
        Spacer(Modifier.width(10.dp))
        TonalPill(if (mark == FastMark.NONE) L("Mark fast", "درج کریں") else L("Change", "تبدیل کریں"), onMark)
    }
}

// ----------------------------------------------------------------- prayers

/** Five lanterns, one per prayer. Each lights up when it's marked; the one that's due pulses. */
@Composable
private fun PrayerLanterns(s: AppSettings, book: DayBook, due: Salah?, onPick: (Salah) -> Unit) {
    val clock = LocalClock.current
    val is24 = LocalIs24.current
    val cfg = s.timeConfig()
    val zone = remember(s) { ZoneId.of(cfg.city.zone) }
    val now = zonedNow(clock.value, zone)
    val date = now.toLocalDate()
    val times = remember(date, s) { TimesEngine.dayTimes(cfg, date) }
    val done = Salah.entries.count { val m = book.mark(date, it); m.prayed || m == PrayerMark.EXCUSED }
    val next = Salah.entries.firstOrNull { now.isBefore(times.prayers.first { p -> p.key == it.key }.time) }
    Column(Modifier.padding(top = 24.dp)) {
        SectionTitle(L("Today's prayers", "آج کی نمازیں"), end = L("$done of 5", "5 میں سے $done"))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Salah.entries.forEach { salah ->
                val m = book.mark(date, salah)
                val start = times.prayers.first { it.key == salah.key }.time
                val started = !now.isBefore(start)
                val state = when {
                    m.prayed -> LanternState.LIT
                    m == PrayerMark.EXCUSED -> LanternState.EXCUSED
                    salah == due -> LanternState.DUE
                    else -> LanternState.UNLIT
                }
                val status = when {
                    m == PrayerMark.JAMAAT -> L("Jamaat", "جماعت")
                    m == PrayerMark.PRAYED -> L("Prayed", "ادا")
                    m == PrayerMark.LATE -> L("Late", "تاخیر")
                    m == PrayerMark.MISSED -> L("Missed", "قضا")
                    m == PrayerMark.EXCUSED -> L("Excused", "عذر")
                    salah == due -> L("Now", "ابھی")
                    started -> L("Mark", "درج کریں")
                    salah == next -> inShort(ChronoUnit.MINUTES.between(now, start) + 1).let { if (LocalLang.current == Lang.UR) it else it.replace(" min", "m").replace(" h", "h") }
                    else -> ""
                }
                val statusColor = when {
                    started && m == PrayerMark.NONE -> RiseColors.Tap
                    m == PrayerMark.JAMAAT -> RiseColors.ProgressInk
                    else -> RiseColors.Dim
                }
                val time = Fmt.time(start, is24)
                val desc = salah.label.str() + ", " + time + if (status.isNotEmpty()) ", $status" else ""
                Column(
                    Modifier
                        .width(66.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = started || m != PrayerMark.NONE, role = Role.Button) { onPick(salah) }
                        .semantics(mergeDescendants = true) { contentDescription = desc }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Lantern(state, width = 40.dp, badge = m == PrayerMark.JAMAAT)
                    Text(salah.label.str(), color = RiseColors.Text, style = MaterialTheme.typography.labelMedium.copy(fontSize = if (LocalLang.current == Lang.UR) 14.sp else 13.sp), modifier = Modifier.padding(top = 4.dp), maxLines = 1)
                    Text(time, color = RiseColors.Dim, style = numStyle(12f, FontWeight.Normal), maxLines = 1)
                    Text(status, color = statusColor, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), maxLines = 1, modifier = Modifier.heightIn(min = 16.dp))
                }
            }
        }
    }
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

// --------------------------------------------------------------- the day's card

private data class DayItem(
    val tab: String,
    val arabic: String?,
    val text: String,
    val ref: String?,
    val share: String,
    val links: List<Pair<String, () -> Unit>>,
)

/** The spark nearest to the day's of a kind, so each day has an ayah and a hadith side by side. */
private fun nearestSpark(phase: Phase, kind: SparkKind): Pair<Spark, String>? {
    val day = phase.day ?: phase.period.dayOf(phase.today.date)
    if (day != null && phase.kind != PhaseKind.AFTER_RAMADAN) {
        for (k in 1..30) for (d in listOf(day + k, day - k)) {
            if (d !in 1..30) continue
            val sp = Content.spark(d)
            if (sparkKind(sp) == kind) return sp to "spark:r:$d"
        }
        return null
    }
    val afterRamadan = phase.kind == PhaseKind.AFTER_RAMADAN || phase.kind == PhaseKind.CHAND_RAAT ||
        (phase.kind == PhaseKind.BEFORE_RAMADAN && phase.period.daysUntilStart(phase.today.date) > 295)
    val e = phase.today.date.toEpochDay()
    for (k in 1..60) for (d in listOf(e + k, e - k)) {
        val sp = Content.offSeasonSpark(d, afterRamadan)
        if (sparkKind(sp) == kind) return sp to "spark:o:$d:${if (afterRamadan) 1 else 0}"
    }
    return null
}

/**
 * The day's ayah, a hadith and a dua for this moment of the day, as three tabs on one card. On the odd nights of the
 * last ten, the card becomes the Laylatul Qadr dua.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayCard(phase: Phase) {
    val nav = LocalNav.current
    val oddNight = phase.kind == PhaseKind.NIGHT && phase.day != null && phase.period.isOddLastTenNight(phase.day)
    if (oddNight) {
        QadrCard()
        return
    }
    val spark = sparkFor(phase)
    val kind = sparkKind(spark)
    fun label(k: SparkKind) = when (k) {
        SparkKind.AYAH -> Tx("Ayah", "آیت")
        SparkKind.HADITH -> Tx("Hadith", "حدیث")
        SparkKind.REMINDER -> Tx("Reminder", "یاد دہانی")
    }
    val other = if (kind == SparkKind.AYAH) SparkKind.HADITH else SparkKind.AYAH
    val second = remember(phase.today.date, phase.kind) { nearestSpark(phase, other) }
    val duaId = when (phase.kind) {
        PhaseKind.FASTING -> "iftar_sunnah"
        PhaseKind.NIGHT -> "sehri_niyyah"
        else -> Duas.ofTheDay(phase.today.date).id
    }
    val dua = Duas.byId(duaId) ?: Duas.ofTheDay(phase.today.date)
    val allDuas = L("All ${Duas.all.size} duas", "تمام ${Duas.all.size} دعائیں")
    val items = buildList {
        add(DayItem(label(kind).str(), null, spark.text.str(), spark.ref?.str(), "spark", emptyList()))
        if (second != null) add(DayItem(label(other).str(), null, second.first.text.str(), second.first.ref?.str(), second.second, emptyList()))
        add(
            DayItem(
                L("Dua", "دعا"), dua.arabic, dua.meaning.str(), dua.source.str(), "dua:${dua.id}",
                listOf(L("Open", "کھولیں") to { nav.open(Page.DUA, dua.id) }, allDuas to { nav.push(Page.DUAS) }),
            ),
        )
    }
    var pick by rememberSaveable { mutableIntStateOf(0) }
    val cur = items[pick.coerceIn(0, items.lastIndex)]
    SurfaceCard(Modifier.padding(top = 24.dp), padding = 18.dp) {
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEachIndexed { i, it ->
                val on = i == pick
                Box(
                    Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (on) RiseColors.Tap.copy(alpha = .16f) else Color.Transparent)
                        .border(1.5.dp, if (on) RiseColors.Tap else RiseColors.Hairline2, RoundedCornerShape(22.dp))
                        .selectable(selected = on, role = Role.Tab) { pick = i }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(it.tab, color = if (on) RiseColors.TonalInk else RiseColors.Dim, style = MaterialTheme.typography.labelLarge.copy(fontSize = if (LocalLang.current == Lang.UR) 16.sp else 15.sp), maxLines = 1)
                }
            }
        }
        DayItemBody(cur)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayItemBody(cur: DayItem) {
    val nav = LocalNav.current
    if (cur.arabic != null) Box(Modifier.padding(top = 14.dp)) { ArabicText(cur.arabic, 22) }
    Text(cur.text, color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 12.dp))
    if (cur.ref != null) Text(cur.ref, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
    FlowRow(
        Modifier.padding(top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        TonalPill(L("Share", "شیئر"), { nav.open(Page.SHARE, cur.share) }, icon = RiseIcons.Share)
        cur.links.forEach { (label, go) -> Link(label, go) }
    }
}

/** On the odd nights of the last ten: the dua the Prophet ﷺ taught for Laylatul Qadr, on a card that glows. */
@Composable
private fun QadrCard() {
    val dua = Duas.byId("laylatul_qadr") ?: return
    val gold = Color(0xFFF2B53A)
    val nav = LocalNav.current
    Column(
        Modifier
            .padding(top = 24.dp)
            .fillMaxWidth()
            .drawBehind {
                val r = 26.dp.toPx()
                drawRoundRect(gold.copy(alpha = .12f), Offset(-4.dp.toPx(), -4.dp.toPx()), Size(size.width + 8.dp.toPx(), size.height + 8.dp.toPx()), CornerRadius(r))
            }
            .clip(RoundedCornerShape(22.dp))
            .background(RiseColors.Card)
            .border(1.dp, gold.copy(alpha = .55f), RoundedCornerShape(22.dp))
            .padding(18.dp),
    ) {
        Text(
            L("TONIGHT MAY BE LAYLATUL QADR", "آج کی رات شبِ قدر ہو سکتی ہے"), color = RiseColors.Tap,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = if (LocalLang.current == Lang.UR) 0.sp else 1.2.sp),
        )
        Text(L("“Better than a thousand months” (Quran 97:3)", "”ہزار مہینوں سے بہتر“ (القرآن 97:3)"), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        DayItemBody(
            DayItem(
                "", dua.arabic, dua.meaning.str(), dua.source.str(), "dua:${dua.id}",
                listOf(L("Open the dua", "دعا کھولیں") to { nav.open(Page.DUA, dua.id) }),
            ),
        )
    }
}

// ------------------------------------------------------------- season cards

/** A card with a title, a line of text and up to two actions: a pill, then a link. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InfoCard(title: String, text: String, pill: Pair<String, () -> Unit>? = null, link: Pair<String, () -> Unit>? = null, icon: ImageVector? = null) {
    SurfaceCard(Modifier.padding(top = 18.dp), padding = 18.dp) {
        Text(title, color = RiseColors.Text, style = MaterialTheme.typography.titleMedium)
        Text(text, color = RiseColors.Dim, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
        if (pill != null || link != null) {
            FlowRow(
                Modifier.padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                pill?.let { (l, go) -> TonalPill(l, go, icon = icon) }
                link?.let { (l, go) -> Link(l, go) }
            }
        }
    }
}

@Composable
private fun RamadanSoonBlock(period: RamadanPeriod, phase: Phase) {
    val nav = LocalNav.current
    val lang = LocalLang.current
    val daysLeft = period.daysUntilStart(phase.today.date)
    val start = Fmt.date(period.start, lang, "EEEE d MMMM")
    InfoCard(
        if (daysLeft <= 1) L("Ramadan begins tomorrow", "رمضان کل سے شروع") else L("Ramadan in $daysLeft days", "رمضان $daysLeft دن میں"),
        L("Expected to begin on $start, once the moon is sighted.", "$start کو شروع ہونے کی توقع ہے، چاند نظر آنے پر۔"),
        pill = L("Get ready", "تیاری کریں") to { nav.push(Page.PREP) },
    )
}

@Composable
private fun ChandRaatBlock(log: RamadanLog) {
    val nav = LocalNav.current
    InfoCard(
        L("Chand Raat Mubarak", "چاند رات مبارک"),
        L(
            "You completed Ramadan with ${log.fastedCount} fasts. Eid is expected tomorrow, in sha Allah. Pay Fitrana before the Eid prayer.",
            "آپ نے ${log.fastedCount} روزوں کے ساتھ رمضان مکمل کیا۔ ان شاء اللہ کل عید متوقع ہے۔ عید کی نماز سے پہلے فطرانہ ادا کریں۔",
        ),
        pill = L("Fitrana", "فطرانہ") to { nav.push(Page.FITRANA) },
    )
}

@Composable
private fun EidBlock(log: RamadanLog) {
    val nav = LocalNav.current
    InfoCard(
        L("Eid Mubarak", "عید مبارک"),
        L(
            "You kept ${log.fastedCount} fasts this Ramadan. Keep the habits alive: fast six days of Shawwal.",
            "آپ نے اس رمضان ${log.fastedCount} روزے رکھے۔ عادتیں قائم رکھیں: شوال کے چھ روزے رکھیں۔",
        ),
        pill = L("Share my Ramadan", "میرا رمضان شیئر کریں") to { nav.open(Page.SHARE, "journey") },
        link = L("Certificates", "اسناد") to { nav.push(Page.CERTIFICATES) },
        icon = RiseIcons.Share,
    )
}

// --------------------------------------------------------------------- sheets

/** A sheet's heading and the line under it. */
@Composable
fun SheetTitle(title: String, sub: String? = null) {
    Text(title, color = RiseColors.Text, style = MaterialTheme.typography.titleLarge)
    if (sub != null) Text(sub, color = RiseColors.Dim, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
}

/** Clear (when something is marked) and Cancel, centred under a sheet's answers. */
@Composable
private fun SheetFoot(canClear: Boolean, onClear: () -> Unit, onCancel: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
        if (canClear) Link(L("Clear", "صاف کریں"), onClear, Modifier.padding(horizontal = 16.dp), chevron = false)
        Link(L("Cancel", "منسوخ"), onCancel, Modifier.padding(horizontal = 16.dp), chevron = false)
    }
}

/** Today's fast: three equal answers, so no answer looks like the "right" one. */
@Composable
fun FastSheet(period: RamadanPeriod, day: Int, current: FastMark, isToday: Boolean, onDismiss: () -> Unit) {
    val nav = LocalNav.current
    val view = LocalView.current
    val lang = LocalLang.current
    fun pick(m: FastMark) {
        Moments.tap(view)
        onDismiss()
        nav.celebrate(Repo.markFast(period.hijriYear, day, m))
    }
    val options = listOf(
        Triple(FastMark.FASTED, L("I fasted", "روزہ رکھا"), RiseIcons.Tick to AnswerTint.done),
        Triple(FastMark.EXCUSED, L("Excused", "شرعی عذر"), RiseIcons.Leaf to AnswerTint.excused),
        Triple(FastMark.MISSED, L("I missed it", "رہ گیا"), RiseIcons.Cross to AnswerTint.missed),
    )
    RiseSheet(onDismiss) {
        SheetTitle(
            if (isToday) L("Today's fast", "آج کا روزہ") else L("Fast $day", "$day رمضان کا روزہ"),
            Fmt.date(period.dateOf(day), lang, if (lang == Lang.UR) "EEEE، d MMMM" else "EEEE, d MMMM") + " · " + L("Day $day of ${period.length}", "${period.length} میں سے $day واں روزہ"),
        )
        TileGrid(options.size, Modifier.padding(top = 18.dp)) { i, m ->
            val (mark, label, look) = options[i]
            ChoiceTile(label, look.first, look.second, { pick(mark) }, m, selected = current == mark)
        }
        MutedText(
            L(
                "Excused is for illness, travel or another valid reason. It counts the same as a fast. The app never asks why, and your groups can't tell the difference.",
                "عذر بیماری، سفر یا کسی اور جائز وجہ کے لیے ہے۔ یہ روزے کی طرح شمار ہوتا ہے۔ ایپ کبھی وجہ نہیں پوچھتی، اور آپ کے گروپس کو فرق معلوم نہیں ہوتا۔",
            ),
            Modifier.padding(top = 16.dp),
        )
        SheetFoot(current != FastMark.NONE, { pick(FastMark.NONE) }, onDismiss)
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
    PrayerMark.PRAYED -> L("Prayed", "ادا کی")
    PrayerMark.JAMAAT -> L("In jamaat", "جماعت سے")
    PrayerMark.LATE -> L("Prayed late", "تاخیر سے")
    PrayerMark.MISSED -> L("Missed", "قضا ہو گئی")
    PrayerMark.EXCUSED -> L("Excused", "شرعی عذر")
    PrayerMark.NONE -> L("Not marked", "درج نہیں")
}

/** Mark one prayer. Like the fast, every answer is the same kind of tile. */
@Composable
fun PrayerSheet(date: LocalDate, salah: Salah, s: AppSettings, book: DayBook, onDismiss: () -> Unit) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val view = LocalView.current
    val lang = LocalLang.current
    val is24 = LocalIs24.current
    val clock = LocalClock.current
    val current = book.mark(date, salah)
    val time = remember(date, s) { TimesEngine.dayTimes(s.timeConfig(), date).prayers.first { it.key == salah.key }.time }
    val today = zonedNow(clock.value, time.zone).toLocalDate() == date
    fun pick(m: PrayerMark) {
        Moments.tap(view)
        onDismiss()
        Notifier.cancel(ctx, Notifier.prayerId(salah))
        nav.celebrate(Repo.setPrayer(date, salah, m))
    }
    val options = listOf(
        Triple(PrayerMark.PRAYED, L("Prayed", "ادا کی"), RiseIcons.Tick to AnswerTint.done),
        Triple(PrayerMark.JAMAAT, L("In jamaat", "جماعت سے"), RiseIcons.Together to AnswerTint.jamaat),
        Triple(PrayerMark.LATE, L("Late", "تاخیر سے"), RiseIcons.Clock to AnswerTint.late),
        Triple(PrayerMark.MISSED, L("Missed", "قضا ہو گئی"), RiseIcons.Cross to AnswerTint.missed),
        Triple(PrayerMark.EXCUSED, L("Excused", "شرعی عذر"), RiseIcons.Leaf to AnswerTint.excused),
    )
    RiseSheet(onDismiss) {
        SheetTitle(
            salah.label.str() + " · " + Fmt.time(time, is24),
            (if (today) "" else Fmt.date(date, lang, if (lang == Lang.UR) "EEEE، d MMMM" else "EEEE, d MMMM") + " · ") + L("How did you pray?", "نماز کیسے ادا کی؟"),
        )
        TileGrid(options.size, Modifier.padding(top = 18.dp)) { i, m ->
            val (mark, label, look) = options[i]
            ChoiceTile(label, look.first, look.second, { pick(mark) }, m, selected = current == mark)
        }
        MutedText(
            L(
                "Jamaat brings 27 times the reward (Sahih al-Bukhari 645). A missed prayer goes to your qaza list. Excused is for menstruation, illness or travel, and keeps your streak.",
                "باجماعت نماز کا ثواب 27 گنا ہے (صحیح بخاری 645)۔ چھوٹی نماز قضا کی فہرست میں چلی جاتی ہے۔ عذر حیض، بیماری یا سفر کے لیے ہے، اور تسلسل قائم رہتا ہے۔",
            ),
            Modifier.padding(top = 16.dp),
        )
        SheetFoot(current != PrayerMark.NONE, { pick(PrayerMark.NONE) }, onDismiss)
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
    InfoCard(
        if (q == MoonQuestion.START) L("Moon sighting", "رویتِ ہلال") else L("Is Eid tomorrow?", "کیا کل عید ہے؟"),
        if (q == MoonQuestion.START) L(
            "We expect the first fast on $start. If your country announced another day, tell us so alarms ring on the right morning.",
            "پہلا روزہ $start کو متوقع ہے۔ اگر آپ کے ملک میں کسی اور دن کا اعلان ہوا ہے تو بتائیں تاکہ الارم صحیح صبح بجے۔",
        ) else L(
            "After tonight's moon-sighting announcement, tell us, so no Sehri alarm rings on Eid morning.",
            "آج رات چاند کے اعلان کے بعد بتائیں، تاکہ عید کی صبح سحری کا الارم نہ بجے۔",
        ),
        pill = L("Answer", "جواب دیں") to onAnswer,
        icon = RiseIcons.MoonThin,
    )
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
            RowCard {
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
