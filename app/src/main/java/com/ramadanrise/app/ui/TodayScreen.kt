package com.ramadanrise.app.ui

import com.ramadanrise.app.BuildConfig
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.view.HapticFeedbackConstants
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.core.ThemeId
import com.ramadanrise.app.core.BadgeStats
import com.ramadanrise.app.core.Badges
import com.ramadanrise.app.core.DayBook
import com.ramadanrise.app.core.DayTimes
import com.ramadanrise.app.core.Duas
import com.ramadanrise.app.core.Habit
import com.ramadanrise.app.core.Hijri
import com.ramadanrise.app.core.PrayerMark
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.Content
import com.ramadanrise.app.core.Deed
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.Fiqh
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.Phase
import com.ramadanrise.app.core.PhaseEngine
import com.ramadanrise.app.core.PhaseKind
import com.ramadanrise.app.core.PrayerKey
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.RamadanPeriod
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.alarm.Notifier
import com.ramadanrise.app.data.Celebration
import com.ramadanrise.app.data.Repo
import java.time.ZoneId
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

@Composable
fun TodayScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val flags by Repo.flags.collectAsStateWithLifecycle()
    val book by Repo.book.collectAsStateWithLifecycle()
    val duaCounts by Repo.duaCounts.collectAsStateWithLifecycle()
    val phase = rememberPhase(s)
    val period = phase.period
    val log = logs[period.hijriYear] ?: RamadanLog(period.hijriYear)
    val nav = LocalNav.current
    val days = checkDays(phase)
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val today = phase.today.date
    val stats = remember(log, book, duaCounts) { BadgeStats.of(log, book, duaCounts) }
    val ramadanNow = phase.kind == PhaseKind.NIGHT || phase.kind == PhaseKind.FASTING
    val name = s.displayName.trim()

    Column(Modifier.fillMaxSize()) {
        TabHeader(
            if (name.isEmpty()) L("Assalamu alaikum", "السلام علیکم") else L("Assalamu alaikum, $name", "السلام علیکم، $name"),
            subtitle = Fmt.date(today, lang, if (lang == Lang.UR) "EEEE d MMMM" else "EEE d MMM") + " · " + Hijri.format(today, s),
        ) {
            IconAction(RiseIcons.Pin, L("City: ", "شہر: ") + s.city().name.str()) { nav.push(Page.CITY) }
            IconAction(RiseIcons.Bell, L("Notifications", "نوٹیفکیشنز")) { nav.push(Page.NOTIFICATIONS) }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (BuildConfig.DEBUG) item { TestModeBanner() }
            item { if (phase.kind == PhaseKind.BEFORE_RAMADAN) NextPrayerHero(s, period, phase) else Hero(phase, s, log) }
            if (ramadanNow || phase.kind == PhaseKind.CHAND_RAAT || s.alarms.everyDay ||
                (phase.kind == PhaseKind.BEFORE_RAMADAN && period.daysUntilStart(today) <= 3)
            ) {
                item { TimesStrip(phase, s) }
            }
            moonPrompt(phase, s, flags)?.let { prompt -> item { prompt() } }
            if (ramadanNow || phase.kind == PhaseKind.CHAND_RAAT) {
                item { ArcadeCard(period, log, phase) }
            }
            if (days.fast != null) {
                item { FastCheckIn(period, days.fast, log, phase.kind == PhaseKind.FASTING && days.fast == phase.day) }
            }
            item { TodayPrayersCard(s, book) }
            if (days.deeds != null || days.taraweeh != null) {
                if (days.deeds != null) item { ChallengeCard(period, days.deeds, log) }
                item { DeedsCard(period, days, log, s) }
            }
            item { HabitsCard(today, book, ramadan = days.deeds != null) }
            item { DuaOfDayCard(today, book, duaCounts) }
            val sparkDay = phase.day ?: period.dayOf(today)
            item {
                if (sparkDay != null && phase.kind != PhaseKind.AFTER_RAMADAN) {
                    SparkCard(sparkDay) { nav.open(Page.SHARE, "today") }
                } else {
                    OffSeasonSpark(phase)
                }
            }
            if (days.deeds != null || days.taraweeh != null) {
                item { ProgressCard(period, days, log, s) }
            }
            item { NextBadgeCard(stats) }
            ashraOrQadr(phase)?.let { card -> item { card() } }
            if (phase.kind == PhaseKind.BEFORE_RAMADAN) {
                item { PrepCard(phase, logs, flags) }
            }
            if (phase.kind == PhaseKind.AFTER_RAMADAN || phase.kind == PhaseKind.CHAND_RAAT) {
                item { JourneySummaryCard(period, log, stats) }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(2.dp)).clickable { nav.open(Page.SHARE, "today") }.padding(12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(RiseIcons.Share, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(L("Share today's progress as a story", "آج کی پیش رفت اسٹوری میں شیئر کریں"), color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

// ------------------------------------------------------------ next prayer hero

/** Tonight's moon for the hero: the Hijri day, or a fresh crescent around Eid. */
fun heroMoon(date: java.time.LocalDate, s: AppSettings, kind: PhaseKind? = null): Float? = when (kind) {
    PhaseKind.CHAND_RAAT -> 1.3f
    else -> Hijri.of(date, s)?.first?.let { moonAge(it) }
}
/** Outside Ramadan the hero counts down to the next prayer, with the sun's path through the day, inside the arch. */
@Composable
fun NextPrayerHero(s: AppSettings, period: RamadanPeriod?, phase: Phase?) {
    val clock = LocalClock.current
    val is24 = LocalIs24.current
    val cfg = s.timeConfig()
    val zone = remember(s) { ZoneId.of(cfg.city.zone) }
    val minute = clock.value / 60
    val now = zonedNow(clock.value, zone)
    val next = remember(minute, s) { TimesEngine.nextPrayer(cfg, zonedNow(clock.value, zone)) }
    val times = remember(minute / 60, s, now.toLocalDate()) { TimesEngine.dayTimes(cfg, now.toLocalDate()) }
    val moon = remember(now.toLocalDate(), s) { heroMoon(now.toLocalDate(), s) }
    ArchHero(moonAge = moon) {
        Eyebrow(L("Next prayer", "اگلی نماز"), align = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(next.key.label.str(), color = RiseColors.Text, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(Fmt.time(next.time, is24), color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(6.dp))
        FitText(Fmt.hms(next.time.toEpochSecond() - clock.value), CountdownStyle.copy(fontSize = 44.sp), RiseColors.Text)
        Spacer(Modifier.height(8.dp))
        SunPath(times, now)
        if (period != null && phase != null) {
            Spacer(Modifier.height(10.dp))
            val daysLeft = period.daysUntilStart(phase.today.date)
            Text(
                L("Ramadan ${period.hijriYear} in $daysLeft days", "رمضان ${period.hijriYear}، $daysLeft دن میں"),
                color = RiseColors.Gold, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center,
            )
            Text(
                Fmt.date(period.start, LocalLang.current, "d MMMM yyyy") + L(" · expected", " · متوقع"),
                color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
            )
        }
    }
}
@Composable
fun SunPath(t: DayTimes, now: java.time.ZonedDateTime) {
    val start = t.fajr.toEpochSecond()
    val end = t.isha.toEpochSecond()
    val f = ((now.toEpochSecond() - start).toFloat() / (end - start)).coerceIn(0f, 1f)
    val night = now.isBefore(t.fajr) || now.isAfter(t.isha)
    val marks = listOf(t.fajr, t.sunrise, t.dhuhr, t.asr, t.maghrib, t.isha).map { ((it.toEpochSecond() - start).toFloat() / (end - start)).coerceIn(0f, 1f) }
    val rtl = LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(52.dp)) {
        val w = size.width
        val h = size.height
        fun pt(frac: Float): androidx.compose.ui.geometry.Offset {
            val x = if (rtl) 1f - frac else frac
            val a = Math.PI * (1 - x)
            return androidx.compose.ui.geometry.Offset(
                (w / 2 + (w / 2 - 12.dp.toPx()) * kotlin.math.cos(a)).toFloat(),
                (h - 6.dp.toPx() - (h - 14.dp.toPx()) * kotlin.math.sin(a)).toFloat(),
            )
        }
        val path = androidx.compose.ui.graphics.Path()
        for (i in 0..60) {
            val p = pt(i / 60f)
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(
            path, RiseColors.Text.copy(alpha = 0.4f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 2.dp.toPx(),
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
            ),
        )
        marks.forEach { drawPath(diamondPath(pt(it), 3.5.dp.toPx()), RiseColors.Text.copy(alpha = 0.75f)) }
        val sun = pt(f)
        if (night) {
            drawCircle(RiseColors.Text, 7.dp.toPx(), sun)
        } else {
            drawCircle(RiseColors.Gold.copy(alpha = 0.22f), 14.dp.toPx(), sun)
            drawCircle(RiseColors.Gold, 7.5.dp.toPx(), sun)
        }
    }
}

// ------------------------------------------------------------ today's prayers

/** Today's five prayers as lamps on a beam: tap to light one when prayed, hold for jamaat, late or missed. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TodayPrayersCard(s: AppSettings, book: DayBook) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val view = LocalView.current
    val clock = LocalClock.current
    val is24 = LocalIs24.current
    val cfg = s.timeConfig()
    val zone = remember(s) { ZoneId.of(cfg.city.zone) }
    val now = zonedNow(clock.value, zone)
    val date = now.toLocalDate()
    val times = remember(date, s) { TimesEngine.dayTimes(cfg, date) }
    val done = book.prayedOn(date)
    val streak = book.streak(date)
    var picker by remember { mutableStateOf<Salah?>(null) }
    // The flame goes to the prayer whose time has come and is not logged yet, else to the next one.
    val slots = Salah.entries.map { salah -> salah to times.prayers.first { it.key == salah.key } }
    val current = slots.lastOrNull { (_, slot) -> !now.isBefore(slot.time) }?.first
    val flame = if (current != null && book.mark(date, current) == PrayerMark.NONE) current
    else slots.firstOrNull { (_, slot) -> now.isBefore(slot.time) }?.first
    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(L("Today's prayers", "آج کی نمازیں"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text, modifier = Modifier.weight(1f))
            Text(
                L("$done of 5 lit", "5 میں سے $done روشن"),
                color = if (done > 0) RiseColors.Gold else RiseColors.Dim, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
            )
        }
        Hint(L("Tap a lamp when you pray · hold for jamaat, late or missed", "نماز پڑھ کر چراغ پر ٹیپ کریں · باجماعت، قضا یا چھوٹ جانے کے لیے دبا کر رکھیں"))
        Spacer(Modifier.height(8.dp))
        // The beam the lamps hang from.
        Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp).height(1.dp).background(RiseColors.Text.copy(alpha = 0.55f)))
        Row {
            slots.forEach { (salah, slot) ->
                val started = !now.isBefore(slot.time)
                val mark = book.mark(date, salah)
                PrayerLamp(
                    salah, Fmt.time(slot.time, is24), mark, started, salah == flame, Modifier.weight(1f),
                    onTap = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        Notifier.cancel(ctx, Notifier.prayerId(salah))
                        nav.celebrate(Repo.setPrayer(date, salah, if (mark == PrayerMark.NONE) PrayerMark.PRAYED else PrayerMark.NONE))
                    },
                    onHold = { picker = salah },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (done == 5 || streak > 0) {
                Icon(if (done == 5) RiseIcons.Star else RiseIcons.Flame, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                when {
                    done == 5 -> L("All five today, alhamdulillah", "آج پانچوں نمازیں، الحمدللہ")
                    streak > 0 -> L("$streak-day streak of all five prayers", "$streak دن سے پانچوں نمازیں")
                    else -> L("Every prayer you log builds your streak.", "ہر درج نماز آپ کا تسلسل بناتی ہے۔")
                },
                color = if (done == 5 || streak > 0) RiseColors.Gold else RiseColors.Dim,
                style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f),
            )
            Text(
                L("Details", "تفصیل"), color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(2.dp)).clickable { nav.goTab(Tab.PRAYERS) }.padding(6.dp),
            )
        }
    }
    picker?.let { salah ->
        PrayerMarkDialog(salah, book.mark(date, salah), onDismiss = { picker = null }) { m ->
            picker = null
            Notifier.cancel(ctx, Notifier.prayerId(salah))
            nav.celebrate(Repo.setPrayer(date, salah, m))
        }
    }
}

fun lampLook(mark: PrayerMark, started: Boolean, flame: Boolean): LampLook = when (mark) {
    PrayerMark.PRAYED -> LampLook.LIT
    PrayerMark.JAMAAT -> LampLook.JAMAAT
    PrayerMark.LATE -> LampLook.LATE
    PrayerMark.MISSED -> LampLook.MISSED
    PrayerMark.EXCUSED -> LampLook.EXCUSED
    PrayerMark.NONE -> if (flame) LampLook.NEXT else if (started) LampLook.WAITING else LampLook.LATER
}

/** One hanging lamp with the prayer's name and time under it. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PrayerLamp(salah: Salah, time: String, mark: PrayerMark, started: Boolean, flame: Boolean, modifier: Modifier, onTap: () -> Unit, onHold: () -> Unit) {
    val active = started || mark != PrayerMark.NONE
    val look = lampLook(mark, started, flame)
    val state = markLabel(mark)
    Column(
        modifier
            .clip(RoundedCornerShape(2.dp))
            .combinedClickable(enabled = active, onClick = onTap, onLongClick = onHold, role = androidx.compose.ui.semantics.Role.Checkbox)
            .semantics(mergeDescendants = true) { stateDescription = state }
            .padding(bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(width = 48.dp, height = 56.dp)) {
            val s = 1.dp.toPx()
            drawLamp(size.width / 2, 11.dp.toPx(), s, look, chainFrom = 0f)
        }
        Text(salah.label.str(), color = if (active) RiseColors.Text else RiseColors.Muted, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        Text(
            time, color = if (flame) RiseColors.Gold else RiseColors.Dim, style = MaterialTheme.typography.labelSmall,
            fontWeight = if (flame) FontWeight.Bold else FontWeight.Medium, maxLines = 1,
        )
    }
}

fun markColor(m: PrayerMark): Color = when (m) {
    PrayerMark.PRAYED -> RiseColors.Gold
    PrayerMark.JAMAAT -> RiseColors.Mint
    PrayerMark.LATE -> RiseColors.Dawn
    PrayerMark.MISSED -> RiseColors.Rose
    PrayerMark.EXCUSED -> RiseColors.Sky
    PrayerMark.NONE -> RiseColors.CardTop
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PrayerChip(salah: Salah, time: String, mark: PrayerMark, enabled: Boolean, modifier: Modifier, onTap: () -> Unit, onHold: () -> Unit) {
    PrayerLamp(salah, time, mark, enabled, false, modifier, onTap, onHold)
}

@Composable
fun PrayerMarkDialog(salah: Salah, current: PrayerMark, onDismiss: () -> Unit, onPick: (PrayerMark) -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RiseColors.Card,
        shape = RoundedCornerShape(4.dp),
        title = { Text(salah.label.str(), color = RiseColors.Text, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(PrayerMark.PRAYED, PrayerMark.JAMAAT, PrayerMark.LATE, PrayerMark.MISSED, PrayerMark.EXCUSED, PrayerMark.NONE).forEach { m ->
                    val sel = m == current
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(2.dp))
                            .background(if (sel) markColor(m).copy(alpha = 0.16f) else RiseColors.NightDeep)
                            .border(1.dp, if (sel) markColor(m) else RiseColors.Stroke, RoundedCornerShape(2.dp))
                            .clickable { onPick(m) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.foundation.Canvas(Modifier.size(width = 26.dp, height = 34.dp)) {
                            drawLamp(size.width / 2, 2.dp.toPx(), 0.72.dp.toPx(), lampLook(m, true, false))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(markLabel(m), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            markHelp(m)?.let { Text(it, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { Text(L("Close", "بند"), color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(onClick = onDismiss).padding(12.dp)) },
    )
}

@Composable
fun markLabel(m: PrayerMark): String = when (m) {
    PrayerMark.PRAYED -> L("Prayed", "پڑھ لی")
    PrayerMark.JAMAAT -> L("Prayed in jamaat", "باجماعت پڑھی")
    PrayerMark.LATE -> L("Prayed late (qaza)", "دیر سے / قضا پڑھی")
    PrayerMark.MISSED -> L("Missed", "چھوٹ گئی")
    PrayerMark.EXCUSED -> L("Excused", "عذر")
    PrayerMark.NONE -> L("Not logged", "درج نہیں")
}

@Composable
private fun markHelp(m: PrayerMark): String? = when (m) {
    PrayerMark.JAMAAT -> L("27 times the reward — Sahih al-Bukhari 645", "27 گنا ثواب — صحیح بخاری 645")
    PrayerMark.MISSED -> L("Added to your qaza list to make up", "قضا کی فہرست میں شامل ہوگی")
    PrayerMark.EXCUSED -> L("Menstruation, illness or travel — keeps your streak", "حیض، بیماری یا سفر — تسلسل قائم رہتا ہے")
    else -> null
}

// ------------------------------------------------------------------- habits

@Composable
fun HabitsCard(date: java.time.LocalDate, book: DayBook, ramadan: Boolean) {
    val view = LocalView.current
    val habits = if (ramadan) listOf(Habit.MORNING, Habit.EVENING, Habit.DUA) else Habit.entries.toList()
    val done = habits.count { book.has(date, it) }
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L("Daily good habits", "روزانہ کی اچھی عادتیں"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
                Hint(L("Small, steady deeds — the most beloved to Allah", "چھوٹے مگر مسلسل اعمال — اللہ کو سب سے محبوب"))
            }
            Text("$done/${habits.size}", color = RiseColors.Gold, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            habits.forEach { h ->
                val on = book.has(date, h)
                DeedTile(h.icon, h.label.str(), on, true, Modifier.weight(1f), RiseColors.Mint) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    Repo.setHabit(date, h, !on)
                }
            }
        }
    }
}

/** A tappable good deed: its line icon and name; when done it turns to a check in [doneColor]. */
@Composable
fun DeedTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, done: Boolean, enabled: Boolean, modifier: Modifier, doneColor: Color = RiseColors.Gold, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (done) doneColor.copy(alpha = 0.14f) else RiseColors.NightDeep)
            .border(1.dp, if (done) doneColor.copy(alpha = 0.8f) else RiseColors.Dim.copy(alpha = 0.3f), RoundedCornerShape(2.dp))
            .toggleable(value = done, enabled = enabled, role = androidx.compose.ui.semantics.Role.Checkbox) { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(if (done) RiseIcons.Check else icon, contentDescription = null, tint = if (done) doneColor else if (enabled) RiseColors.Dim else RiseColors.Muted, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            label, color = if (enabled) RiseColors.Text else RiseColors.Muted, style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

// --------------------------------------------------------------- dua of the day

/** The dua of the day in an arched niche, like a mihrab. */
@Composable
fun DuaOfDayCard(date: java.time.LocalDate, book: DayBook, counts: Map<String, Int>) {
    val nav = LocalNav.current
    val dua = Duas.ofTheDay(date)
    val recited = book.has(date, Habit.DUA)
    val arch = remember { ArchTopShape(rise = 40.dp) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(arch)
            .background(RiseColors.NightDeep)
            .border(1.dp, RiseColors.Text.copy(alpha = 0.55f), arch)
            .clickable { nav.open(Page.DUA, dua.id) }
            .padding(start = 18.dp, end = 18.dp, top = 30.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Eyebrow(L("Dua of the day", "آج کی دعا"), align = TextAlign.Center)
        Text(dua.title.str(), color = RiseColors.Text, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        ArabicText(dua.arabic, size = 24)
        Spacer(Modifier.height(4.dp))
        Text(dua.meaning.str(), color = RiseColors.Text.copy(alpha = 0.92f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis)
        dua.virtue?.let {
            Spacer(Modifier.height(8.dp))
            Fleuron(width = 90.dp)
            Spacer(Modifier.height(6.dp))
            Text(it.str(), color = RiseColors.Gold, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (recited) {
                Icon(RiseIcons.Check, contentDescription = null, tint = RiseColors.Mint, modifier = Modifier.size(18.dp))
                Text(L("Recited today", "آج پڑھ لی"), color = RiseColors.Mint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(L(" · ${counts[dua.id] ?: 0}× in total", " · کل ${counts[dua.id] ?: 0} بار"), color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                IconAction(RiseIcons.Share, L("Share", "شیئر")) { nav.open(Page.SHARE, "dua:${dua.id}") }
            } else {
                GoldButton(L("I recited it", "میں نے پڑھ لی"), { nav.celebrate(Repo.reciteDua(dua.id, date)) }, Modifier.weight(1f), icon = RiseIcons.Check)
                GhostButton(L("Open", "کھولیں"), { nav.open(Page.DUA, dua.id) })
                IconAction(RiseIcons.Share, L("Share", "شیئر")) { nav.open(Page.SHARE, "dua:${dua.id}") }
            }
        }
    }
}
/** Quranic Arabic in Amiri, always right-to-left and centred. */
@Composable
fun ArabicText(text: String, size: Int = 24, color: Color = RiseColors.Text) {
    CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
        Text(
            text, color = color, fontFamily = Amiri, fontSize = size.sp, lineHeight = (size * 1.85f).sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            style = androidx.compose.ui.text.TextStyle(lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.None)),
        )
    }
}

// ----------------------------------------------------------------------- hero

@Composable
private fun Hero(phase: Phase, s: AppSettings, log: RamadanLog) {
    val period = phase.period
    val nav = LocalNav.current
    val lang = LocalLang.current
    val is24 = LocalIs24.current
    val moon = remember(phase.today.date, s, phase.kind) { heroMoon(phase.today.date, s, phase.kind) }
    ArchHero(moonAge = moon) {
        when (phase.kind) {
            PhaseKind.BEFORE_RAMADAN -> {
                val daysLeft = period.daysUntilStart(phase.today.date)
                Eyebrow(L("Ramadan ${period.hijriYear} AH", "رمضان ${period.hijriYear} ہجری"), align = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Text(L("Ramadan begins in", "رمضان شروع ہونے میں"), color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
                if (daysLeft >= 2 || phase.target == null) {
                    FitText(L("$daysLeft days", "$daysLeft دن"), CountdownStyle, RiseColors.Text)
                } else {
                    Countdown(phase)
                }
                Text(
                    L(
                        "Expected ${Fmt.date(period.start, lang, "EEEE d MMMM yyyy")} · subject to moon sighting",
                        "متوقع ${Fmt.date(period.start, lang, "EEEE d MMMM yyyy")} · رویتِ ہلال سے مشروط",
                    ),
                    color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    L("The best preparation starts today. Set your intention and rise.", "بہترین تیاری آج سے شروع ہوتی ہے۔ نیت کریں اور اٹھ کھڑے ہوں۔"),
                    color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                )
            }
            PhaseKind.NIGHT, PhaseKind.FASTING -> {
                val day = phase.day ?: 1
                val ashra = Content.ashraTitles[period.ashraOf(day) - 1].str().substringAfter("· ").substringBefore(" (")
                Eyebrow(L("Day $day of ${period.length} · $ashra", "${period.length} میں سے $day واں روزہ · $ashra"), align = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                val fasting = phase.kind == PhaseKind.FASTING
                Text(if (fasting) L("Iftar in", "افطار میں") else L("Sehri ends in", "سحری ختم ہونے میں"), color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
                Countdown(phase)
                val targetTime = phase.target?.let { Fmt.time(it, is24) } ?: ""
                if (fasting) {
                    Spacer(Modifier.height(12.dp))
                    FastProgress(phase)
                } else {
                    Text(L("Sehri ends at $targetTime", "سحری $targetTime پر ختم"), color = RiseColors.Dim, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    Fleuron(width = 90.dp)
                    Spacer(Modifier.height(8.dp))
                    // At night phase.day is the coming fast, so this is night `day`.
                    val oddNight = day in 21..29 && day % 2 == 1
                    Text(
                        if (oddNight) {
                            L(
                                "Tonight may be Laylatul Qadr — better than a thousand months. Pray, make dua, give.",
                                "آج کی رات شبِ قدر ہو سکتی ہے — ہزار مہینوں سے بہتر۔ نماز، دعا اور صدقہ کریں۔",
                            )
                        } else {
                            L("Rise for Sehri — there is blessing in it.", "سحری کے لیے اٹھیں — اس میں برکت ہے۔")
                        },
                        color = if (oddNight) RiseColors.Gold else RiseColors.Text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                    )
                }
            }
            PhaseKind.CHAND_RAAT -> {
                Eyebrow(L("Shawwal moon", "ہلالِ شوال"), align = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(L("Chand Raat Mubarak!", "چاند رات مبارک!"), style = MaterialTheme.typography.headlineMedium, color = RiseColors.Text, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(
                    L(
                        "You completed Ramadan with ${log.fastedCount} fasts. Eid ul-Fitr is expected tomorrow, in sha Allah.",
                        "آپ نے ${log.fastedCount} روزوں کے ساتھ رمضان مکمل کیا۔ ان شاء اللہ کل عید الفطر متوقع ہے۔",
                    ),
                    color = RiseColors.Dim, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                GoldButton(L("Pay Fitrana before Eid prayer", "عید کی نماز سے پہلے فطرانہ ادا کریں"), { nav.push(Page.FITRANA) }, Modifier.fillMaxWidth())
            }
            PhaseKind.AFTER_RAMADAN -> {
                val next = RamadanCalendar.next(period, s)
                Eyebrow(L("Shawwal ${period.hijriYear}", "شوال ${period.hijriYear}"), align = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(L("Eid Mubarak!", "عید مبارک!"), style = MaterialTheme.typography.headlineMedium, color = RiseColors.Text, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(
                    L(
                        "You kept ${log.fastedCount} fasts this Ramadan. Keep the habits alive — fast six days of Shawwal.",
                        "آپ نے اس رمضان ${log.fastedCount} روزے رکھے۔ عادتیں قائم رکھیں — شوال کے چھ روزے رکھیں۔",
                    ),
                    color = RiseColors.Dim, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    L("Next Ramadan in ${next.daysUntilStart(phase.today.date)} days", "اگلا رمضان ${next.daysUntilStart(phase.today.date)} دن میں"),
                    color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun Countdown(phase: Phase) {
    val clock = LocalClock.current
    val target = phase.target ?: return
    val left = target.toEpochSecond() - clock.value
    FitText(Fmt.hms(left), CountdownStyle, RiseColors.Text)
}

@Composable
private fun FastProgress(phase: Phase) {
    val clock = LocalClock.current
    val is24 = LocalIs24.current
    val now = zonedNow(clock.value, phase.today.iftar.zone)
    val p = PhaseEngine.fastProgress(now, phase.today)
    val pct = (p * 100).toInt()
    GoldRule(p)
    RuleLabels(
        L("Sehri ${Fmt.time(phase.today.sehriEnd, is24)}", "سحری ${Fmt.time(phase.today.sehriEnd, is24)}"),
        L("$pct% done", "$pct% مکمل"),
        L("Iftar ${Fmt.time(phase.today.iftar, is24)}", "افطار ${Fmt.time(phase.today.iftar, is24)}"),
    )
    Spacer(Modifier.height(10.dp))
    val line = when {
        pct < 25 -> L("Strong start! Allah sees every hour of your patience.", "زبردست آغاز! اللہ آپ کے صبر کا ہر لمحہ دیکھ رہا ہے۔")
        pct < 50 -> L("Keep your tongue and eyes fasting too.", "زبان اور آنکھوں کا بھی روزہ رکھیں۔")
        pct < 75 -> L("More than halfway. Hold on!", "آدھے سے زیادہ سفر طے۔ ڈٹے رہیں!")
        pct < 95 -> L("Almost there — prepare your Iftar dua.", "منزل قریب ہے — افطار کی دعا تیار رکھیں۔")
        else -> L("Iftar is near. Make dua — this is a blessed time.", "افطار قریب ہے۔ دعا مانگیں — یہ قبولیت کا وقت ہے۔")
    }
    Text(line, color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
}

/** The thirty fasts as an arcade: each kept fast lights an arch; excused days stay lit in marble. */
@Composable
private fun ArcadeCard(period: RamadanPeriod, log: RamadanLog, phase: Phase) {
    val nav = LocalNav.current
    val today = if (phase.kind == PhaseKind.CHAND_RAAT) null else phase.day
    val days = (1..period.length).map { d ->
        when (log.fast(d)) {
            FastMark.FASTED -> ArchDay.LIT
            FastMark.EXCUSED -> ArchDay.EXCUSED
            FastMark.MISSED -> ArchDay.MISSED
            FastMark.NONE -> when {
                today == null -> ArchDay.OPEN
                d == today -> ArchDay.TODAY
                d < today -> ArchDay.OPEN
                else -> ArchDay.LATER
            }
        }
    }
    val lit = log.fastedCount
    val excused = days.count { it == ArchDay.EXCUSED }
    Column(Modifier.clip(RoundedCornerShape(2.dp)).clickable { nav.goTab(Tab.JOURNEY) }) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(L("Your Ramadan", "آپ کا رمضان"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text, modifier = Modifier.weight(1f))
            Text(
                when (RiseColors.theme) {
                    ThemeId.SANDSTONE -> L("$lit arches lit", "$lit محرابیں روشن")
                    ThemeId.MUSHAF -> L("$lit stars gilded", "$lit ستارے سنہرے")
                    ThemeId.KASHI -> L("$lit tiles laid", "$lit ٹائلیں جڑ گئیں")
                },
                color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(10.dp))
        Arcade(
            days,
            L("$lit of ${period.length} fasts kept, $excused excused", "${period.length} میں سے $lit روزے رکھے، $excused عذر"),
        )
        Spacer(Modifier.height(6.dp))
        Hint(
            when (RiseColors.theme) {
                ThemeId.SANDSTONE -> L("Each fast lights an arch. Excused days stay lit in marble.", "ہر روزہ ایک محراب روشن کرتا ہے۔ عذر والے دن سنگِ مرمر میں روشن رہتے ہیں۔")
                ThemeId.MUSHAF -> L("Each fast gilds a star. Excused days are filled in lapis, so the chain never breaks.", "ہر روزہ ایک ستارہ سنہرا کرتا ہے۔ عذر والے دن نیلے رنگ سے بھرے جاتے ہیں، سلسلہ نہیں ٹوٹتا۔")
                ThemeId.KASHI -> L("Each fast lays a tile. Excused days are laid in turquoise, so the wall never breaks.", "ہر روزہ ایک ٹائل جوڑتا ہے۔ عذر والے دن فیروزی ٹائل لگتی ہے، دیوار نہیں ٹوٹتی۔")
            },
        )
    }
}

// ---------------------------------------------------------------- times strip

@Composable
private fun TimesStrip(phase: Phase, s: AppSettings) {
    val is24 = LocalIs24.current
    val lang = LocalLang.current
    val nav = LocalNav.current
    // After Iftar, people want tomorrow's times.
    val date = if (phase.kind == PhaseKind.NIGHT && phase.target != null) phase.target.toLocalDate() else phase.today.date
    val t = remember(date, s) { TimesEngine.dayTimes(s.timeConfig(), date) }
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TimeBox(L("Sehri ends", "سحری کا اختتام"), Fmt.time(t.sehriEnd, is24), RiseIcons.Crescent, Modifier.weight(1f))
            TimeBox(L("Iftar", "افطار"), Fmt.time(t.iftar, is24), RiseIcons.Sunset, Modifier.weight(1f))
        }
        Text(
            L("${Fmt.date(date, lang)} · ${s.fiqh.label.en} · tap for the full timetable", "${Fmt.date(date, lang)} · ${s.fiqh.label.ur} · مکمل اوقات کے لیے دبائیں"),
            color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 6.dp).clickable { nav.push(Page.TIMETABLE) },
        )
    }
}

@Composable
private fun TimeBox(label: String, time: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    val nav = LocalNav.current
    RiseCard(modifier, onClick = { nav.push(Page.TIMETABLE) }, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, color = RiseColors.Dim, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
        Text(time, color = RiseColors.Text, style = MaterialTheme.typography.headlineSmall, fontFamily = HeadingFont, maxLines = 1)
    }
}

// --------------------------------------------------------------- moon prompts

/** In-app version of the moon-sighting questions (the notifications ask the same). */
private fun moonPrompt(phase: Phase, s: AppSettings, flags: Set<String>): (@Composable () -> Unit)? {
    val p = phase.period
    val date = phase.today.date
    val year = p.hijriYear
    val shift = s.shiftFor(year)
    if ((date == p.start.minusDays(1) || date == p.start) && "moonOk_$year" !in flags) {
        return {
            RiseCard(tone = Tone.Niche) {
                Eyebrow(L("Moon sighting", "رویتِ ہلال"))
                Text(
                    L(
                        "We expect the first fast on ${Fmt.date(p.start, LocalLang.current, "EEEE d MMM")}. If your country announced a different day, fix it here so alarms ring on the right morning.",
                        "پہلا روزہ ${Fmt.date(p.start, LocalLang.current, "EEEE d MMM")} کو متوقع ہے۔ اگر اعلان مختلف دن کا ہوا ہے تو یہاں درست کریں تاکہ الارم صحیح صبح بجے۔",
                    ),
                    color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostButton(L("A day earlier", "ایک دن پہلے"), { Repo.setMoonCorrection(year, shift = shift - 1) }, Modifier.weight(1f))
                    GhostButton(L("A day later", "ایک دن بعد"), { Repo.setMoonCorrection(year, shift = shift + 1) }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                GoldButton(L("Dates are correct", "تاریخ درست ہے"), { Repo.setFlag("moonOk_$year") }, Modifier.fillMaxWidth(), icon = RiseIcons.Check)
            }
        }
    }
    val day = p.dayOf(date)
    if (day == 29 && s.lengthFor(year) == null) {
        return {
            RiseCard(tone = Tone.Niche) {
                Eyebrow(L("Eid moon tonight?", "آج عید کا چاند؟"))
                Text(
                    L(
                        "After the moon-sighting announcement tonight, tell us whether Eid is tomorrow so no Sehri alarm rings on Eid morning.",
                        "آج رات چاند کے اعلان کے بعد بتائیں کہ کیا کل عید ہے، تاکہ عید کی صبح سحری کا الارم نہ بجے۔",
                    ),
                    color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldButton(L("Eid tomorrow", "کل عید"), { Repo.setMoonCorrection(year, length = 29) }, Modifier.weight(1f))
                    GhostButton(L("One more fast", "ایک روزہ اور"), { Repo.setMoonCorrection(year, length = 30) }, Modifier.weight(1f))
                }
            }
        }
    }
    return null
}

// ------------------------------------------------------------------- check-in

@Composable
private fun FastCheckIn(period: RamadanPeriod, day: Int, log: RamadanLog, fastingNow: Boolean) {
    val nav = LocalNav.current
    val view = LocalView.current
    val mark = log.fast(day)
    val streak = log.streak(day)
    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                if (fastingNow) L("Today's fast", "آج کا روزہ") else L("How did fast $day go?", "$day رمضان کا روزہ کیسا رہا؟"),
                style = MaterialTheme.typography.titleMedium, color = RiseColors.Text, modifier = Modifier.weight(1f),
            )
            if (fastingNow) Text(L("Log it at Iftar", "افطار پر درج کریں"), color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium)
        }
        Text(
            if (fastingNow) L("Or now, if you're unwell or travelling.", "یا ابھی، اگر طبیعت خراب ہے یا سفر میں ہیں۔")
            else L("Logging keeps your streak alive.", "اندراج سے آپ کا تسلسل قائم رہتا ہے۔"),
            color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MarkChip(L("Fasted", "رکھا"), RiseColors.Mint, mark == FastMark.FASTED, Modifier.weight(1.25f), icon = RiseIcons.Check) {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                nav.celebrate(Repo.markFast(period.hijriYear, day, if (mark == FastMark.FASTED) FastMark.NONE else FastMark.FASTED))
            }
            MarkChip(L("Excused", "عذر"), RiseColors.Sky, mark == FastMark.EXCUSED, Modifier.weight(1f)) {
                nav.celebrate(Repo.markFast(period.hijriYear, day, if (mark == FastMark.EXCUSED) FastMark.NONE else FastMark.EXCUSED))
            }
            MarkChip(L("Missed", "چھوٹ گیا"), RiseColors.Rose, mark == FastMark.MISSED, Modifier.weight(1f)) {
                nav.celebrate(Repo.markFast(period.hijriYear, day, if (mark == FastMark.MISSED) FastMark.NONE else FastMark.MISSED))
            }
        }
        if (streak > 0) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(RiseIcons.Flame, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    L("$streak-day streak · excused days never break it", "$streak دن کا تسلسل · عذر والے دن اسے نہیں توڑتے"),
                    color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun MarkChip(text: String, color: Color, selected: Boolean, modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    Row(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (selected) color else Color.Transparent)
            .border(1.dp, color.copy(alpha = if (selected) 1f else 0.7f), RoundedCornerShape(2.dp))
            .toggleable(value = selected, role = androidx.compose.ui.semantics.Role.RadioButton) { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null && selected) {
            Icon(icon, contentDescription = null, tint = RiseColors.NightDeep, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = if (selected) RiseColors.NightDeep else color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// ---------------------------------------------------------------------- spark

@Composable
private fun SparkCard(day: Int, onShare: () -> Unit) {
    val spark = Content.spark(day)
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow(L("Today's spark", "آج کا اسپارک"), Modifier.weight(1f))
            IconAction(RiseIcons.Share, L("Share", "شیئر"), onClick = onShare)
        }
        Text(spark.text.str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
        spark.ref?.let {
            Spacer(Modifier.height(6.dp))
            Text("— " + it.str(), color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun OffSeasonSpark(phase: Phase) {
    // Eid week, and Shawwal (more than ~295 days before the next Ramadan), get the "keep it going" set.
    val afterRamadan = phase.kind == PhaseKind.AFTER_RAMADAN || phase.kind == PhaseKind.CHAND_RAAT ||
        (phase.kind == PhaseKind.BEFORE_RAMADAN && phase.period.daysUntilStart(phase.today.date) > 295)
    val spark = Content.offSeasonSpark(phase.today.date.toEpochDay(), afterRamadan)
    RiseCard {
        Eyebrow(L("Spark", "اسپارک"))
        Spacer(Modifier.height(6.dp))
        Text(spark.text.str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
        spark.ref?.let { Text("— " + it.str(), color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp)) }
    }
}

// ------------------------------------------------------------ challenge/deeds

@Composable
private fun ChallengeCard(period: RamadanPeriod, day: Int, log: RamadanLog) {
    val nav = LocalNav.current
    val done = log.deed(Deed.CHALLENGE, day)
    RiseCard(tone = if (done) Tone.Lit else Tone.Panel) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(RiseIcons.Star, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Eyebrow(L("Today's mini challenge", "آج کا چھوٹا چیلنج"))
        }
        Spacer(Modifier.height(6.dp))
        Text(Content.challenge(day).str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(10.dp))
        if (done) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(RiseIcons.Check, contentDescription = null, tint = RiseColors.Mint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(L("Done! MashaAllah", "ہو گیا! ماشاءاللہ"), color = RiseColors.Mint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    L("Undo", "واپس"), color = RiseColors.Dim, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable { Repo.setDeed(period.hijriYear, day, Deed.CHALLENGE, false) }.padding(6.dp),
                )
            }
        } else {
            GoldButton(L("I did it", "میں نے کر لیا"), { nav.celebrate(Repo.setDeed(period.hijriYear, day, Deed.CHALLENGE, true)) }, Modifier.fillMaxWidth(), icon = RiseIcons.Check)
        }
    }
}

@Composable
private fun DeedsCard(period: RamadanPeriod, days: CheckDays, log: RamadanLog, s: AppSettings) {
    val nav = LocalNav.current
    val view = LocalView.current
    val deeds = listOf(Deed.QURAN, Deed.TARAWEEH, Deed.DHIKR, Deed.CHARITY)
    RiseCard {
        Text(L("Ramadan good deeds", "رمضان کے نیک اعمال"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
        Text(L("Tap what you did. Prayers are logged above.", "جو کیا اس پر ٹیپ کریں۔ نمازیں اوپر درج ہوتی ہیں۔"), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(10.dp))
        deeds.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                row.forEach { deed ->
                    val day = if (deed == Deed.TARAWEEH) days.taraweeh else days.deeds
                    val done = day != null && log.deed(deed, day)
                    DeedChip(deed, done, day != null, Modifier.weight(1f)) {
                        if (day == null) return@DeedChip
                        if (deed == Deed.DHIKR && !done) {
                            nav.push(Page.TASBEEH)
                            return@DeedChip
                        }
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        nav.celebrate(Repo.setDeed(period.hijriYear, day, deed, !done))
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Text(
            L("Dhikr opens the tasbeeh: reach ${s.goals.dhikrDaily} to tick it.", "ذکر پر تسبیح کھلے گی: ${s.goals.dhikrDaily} پورے ہونے پر نشان لگے گا۔"),
            color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun DeedChip(deed: Deed, done: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    DeedTile(deed.icon, deed.label.str(), done, enabled, modifier, RiseColors.Gold, onClick)
}

// ------------------------------------------------------------------ progress

@Composable
private fun ProgressCard(period: RamadanPeriod, days: CheckDays, log: RamadanLog, s: AppSettings) {
    val g = s.goals
    val streak = log.streak(days.fast ?: days.deeds ?: 0)
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("Ramadan goals", "رمضان کے اہداف"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text, modifier = Modifier.weight(1f))
            Icon(RiseIcons.Flame, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(L("$streak · best ${log.bestStreak()}", "$streak · بہترین ${log.bestStreak()}"), color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            GoalRing(L("Fasts", "روزے"), log.fastedCount, g.fasts, RiseColors.Gold)
            GoalRing(L("Quran juz", "پارے"), log.quranJuz, g.quranJuzTarget, RiseColors.Mint)
            GoalRing(L("Taraweeh", "تراویح"), log.deedCount(Deed.TARAWEEH), g.taraweeh, RiseColors.Sky)
            GoalRing(L("Charity", "صدقہ"), log.deedCount(Deed.CHARITY), g.charityDays, RiseColors.Dawn)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(RiseIcons.Book, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(L("Quran: ${log.quranJuz} of ${g.quranJuzTarget} juz", "قرآن: ${g.quranJuzTarget} میں سے ${log.quranJuz} پارے"), color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            RoundIconText("−", enabled = log.quranJuz > 0) { Repo.updateLog(period.hijriYear) { it.copy(quranJuz = (it.quranJuz - 1).coerceAtLeast(0)) } }
            Spacer(Modifier.width(8.dp))
            val nav = LocalNav.current
            RoundIconText("+") {
                val before = Repo.stats(period.hijriYear)
                val after = Repo.updateLog(period.hijriYear) { it.copy(quranJuz = (it.quranJuz + 1).coerceAtMost(g.quranJuzTarget.coerceAtLeast(30) * 3)) }
                val fresh = Badges.newlyEarned(before, Repo.stats(period.hijriYear))
                if (fresh.isNotEmpty() || after.quranJuz == 30) {
                    nav.celebrate(
                        Celebration(
                            "📖", Tx("Quran milestone!", "قرآن کا سنگِ میل!"),
                            if (after.quranJuz == 30) Tx("All 30 juz — a complete khatm! Your certificate is ready in Journey.", "تمام 30 پارے — مکمل ختم! آپ کی سند سفر میں تیار ہے۔")
                            else Tx("${after.quranJuz} juz read. Keep the Quran close.", "${after.quranJuz} پارے مکمل۔ قرآن سے جڑے رہیں۔"),
                            fresh, big = after.quranJuz == 30,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalRing(label: String, value: Int, goal: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Ring(if (goal > 0) value / goal.toFloat() else 0f, color, size = 64.dp, stroke = 7.dp) {
            Text("$value", color = RiseColors.Text, style = MaterialTheme.typography.titleLarge, fontFamily = HeadingFont)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        Text("/ $goal", color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun NextBadgeCard(stats: BadgeStats) {
    val nav = LocalNav.current
    val next = Badges.nextUp(stats) ?: return
    val tier = next.nextTier(stats) ?: return
    val target = next.nextTarget(stats) ?: return
    val value = next.value(stats)
    RiseCard(onClick = { nav.goTab(Tab.JOURNEY) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Medal(next.emoji, next.tier(stats)?.let { tierColor(it) }, size = 54.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(L("Next badge · ", "اگلا بیج · ") + tier.label.str(), color = tierColor(tier), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(next.title.str(), color = RiseColors.Text, style = MaterialTheme.typography.titleMedium)
                Text(next.measure.str(), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                ProgressBar(value / target.toFloat(), tierColor(tier))
            }
            Spacer(Modifier.width(10.dp))
            Text("${Fmt.num(value)}/${Fmt.num(target.toLong())}", color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

// ----------------------------------------------------------- ashra & qadr

private fun ashraOrQadr(phase: Phase): (@Composable () -> Unit)? {
    val day = phase.day ?: return null
    if (phase.kind != PhaseKind.NIGHT && phase.kind != PhaseKind.FASTING) return null
    val period = phase.period
    // At night, phase.day is the coming fast, so the night is `day`; odd nights 21..29.
    if (phase.kind == PhaseKind.NIGHT && period.isOddLastTenNight(day)) {
        return { DuaHighlight(L("Tonight may be Laylatul Qadr", "آج شبِ قدر ہو سکتی ہے"), "laylatul_qadr", Tone.Lit) }
    }
    val ashra = period.ashraOf(day)
    return { DuaHighlight(Content.ashraTitles[ashra - 1].str(), Content.ashraDuaId(ashra), Tone.Panel) }
}

@Composable
private fun DuaHighlight(title: String, duaId: String, tone: Tone) {
    val nav = LocalNav.current
    val dua = Content.dua(duaId)
    RiseCard(tone = tone, onClick = { nav.open(Page.DUA, duaId) }) {
        Eyebrow(title, Modifier.fillMaxWidth(), align = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        ArabicText(dua.arabic, size = 22)
        Spacer(Modifier.height(4.dp))
        Text(dua.meaning.str(), color = RiseColors.Text.copy(alpha = 0.92f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        dua.virtue?.let { Text(it.str(), color = RiseColors.Gold, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), maxLines = 3, overflow = TextOverflow.Ellipsis) }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(L("Open dua", "دعا کھولیں"), color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge)
            Icon(RiseIcons.Forward, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(16.dp))
        }
    }
}

// ------------------------------------------------------------------ prayers

@Composable
fun PrayerTimesCard(phase: Phase, s: AppSettings) {
    val is24 = LocalIs24.current
    val clock = LocalClock.current
    val minute = clock.value / 60
    val cfg = s.timeConfig()
    val next = remember(minute, s) { TimesEngine.nextPrayer(cfg, zonedNow(clock.value, ZoneId.of(cfg.city.zone))) }
    RiseCard {
        Text(L("Prayer times", "نماز کے اوقات"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
        Spacer(Modifier.height(6.dp))
        phase.today.prayers.forEach { slot ->
            val isNext = slot.key == next.key && slot.time.toLocalDate() == next.time.toLocalDate()
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isNext) RiseColors.Gold.copy(alpha = 0.14f) else Color.Transparent)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(slot.key.label.str(), color = if (slot.key == PrayerKey.SUNRISE) RiseColors.Dim else RiseColors.Text, modifier = Modifier.weight(1f))
                if (isNext) {
                    val mins = ChronoUnit.MINUTES.between(zonedNow(clock.value, slot.time.zone), slot.time)
                    Text(L("in ${mins / 60}h ${mins % 60}m  ", "${mins / 60} گھنٹے ${mins % 60} منٹ میں  "), color = RiseColors.Gold, style = MaterialTheme.typography.labelMedium)
                }
                Text(Fmt.time(slot.time, is24), color = if (isNext) RiseColors.Gold else RiseColors.Text, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(
            L("${cfg.method.label.en} · Asr: ${if (s.fiqh == Fiqh.HANAFI) "Hanafi" else "Standard"}", "${cfg.method.label.ur} · عصر: ${if (s.fiqh == Fiqh.HANAFI) "حنفی" else "عام"}"),
            color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp),
        )
    }
}

// --------------------------------------------------------------- preparation

private data class PrepItem(val key: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val en: String, val ur: String, val page: Page?)

private val prepItems by lazy {
    listOf(
        PrepItem("prep_goals", RiseIcons.Target, "Set your Ramadan goals", "رمضان کے اہداف طے کریں", Page.GOALS),
        PrepItem("prep_alarm", RiseIcons.Alarm, "Test your Sehri alarm", "سحری الارم ٹیسٹ کریں", Page.ALARMS),
        PrepItem("prep_widget", RiseIcons.Phone, "Add the countdown widget to your home screen", "ہوم اسکرین پر کاؤنٹ ڈاؤن ویجٹ لگائیں", null),
        PrepItem("prep_duas", RiseIcons.Hands, "Learn the Sehri, Iftar and Ashra duas", "سحری، افطار اور عشروں کی دعائیں سیکھیں", Page.DUAS),
        PrepItem("prep_zakat", RiseIcons.Coins, "Work out your Zakat", "اپنی زکوٰۃ کا حساب لگائیں", Page.ZAKAT),
    )
}

@Composable
private fun PrepCard(phase: Phase, logs: Map<Int, RamadanLog>, flags: Set<String>) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val done = prepItems.count { it.key in flags }
    // Owed fasts from the previous Ramadan, if the user tracked it here.
    val owed = logs.values.filter { it.hijriYear < phase.period.hijriYear }.maxByOrNull { it.hijriYear }?.owedFasts ?: 0
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("Get Ramadan-ready", "رمضان کی تیاری"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text, modifier = Modifier.weight(1f))
            Text("$done/${prepItems.size}", color = RiseColors.Gold, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))
        prepItems.forEach { item ->
            val isDone = item.key in flags
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(2.dp))
                    .clickable {
                        if (item.page != null) {
                            if (item.key != "prep_alarm") Repo.setFlag(item.key)
                            nav.push(item.page)
                        } else {
                            Repo.setFlag(item.key)
                            showWidgetHelp(ctx)
                        }
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconTile(if (isDone) RiseIcons.Check else item.icon, tint = if (isDone) RiseColors.Mint else RiseColors.Gold, size = 36.dp, filled = isDone)
                Spacer(Modifier.width(12.dp))
                Text(L(item.en, item.ur), color = if (isDone) RiseColors.Dim else RiseColors.Text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Icon(RiseIcons.Forward, contentDescription = null, tint = RiseColors.Muted, modifier = Modifier.size(18.dp))
            }
        }
        if (owed > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                L("You have $owed qaza fasts from last Ramadan. Make them up before this one — log them in Journey.", "پچھلے رمضان کے $owed قضا روزے باقی ہیں۔ اس رمضان سے پہلے رکھ لیں — سفر میں درج کریں۔"),
                color = RiseColors.Gold, style = MaterialTheme.typography.bodySmall,
            )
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

// -------------------------------------------------------------- after Ramadan

@Composable
private fun JourneySummaryCard(period: RamadanPeriod, log: RamadanLog, stats: BadgeStats) {
    val nav = LocalNav.current
    val badges = Badges.all.count { it.level(stats) > 0 }
    RiseCard {
        Text(L("Your Ramadan in numbers", "آپ کا رمضان، اعداد میں"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Stat("🌙", "${log.fastedCount}", L("fasts", "روزے"))
            Stat("🔥", "${log.bestStreak()}", L("best streak", "بہترین تسلسل"))
            Stat("📖", "${log.quranJuz}", L("juz", "پارے"))
            Stat("🏅", "$badges", L("badges", "بیج"))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoldButton(L("Share my story", "اسٹوری شیئر کریں"), { nav.open(Page.SHARE, "journey") }, Modifier.weight(1f))
            GhostButton(L("Certificates", "اسناد"), { nav.push(Page.CERTIFICATES) }, Modifier.weight(1f))
        }
    }
}

@Composable
fun Stat(emoji: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(glyph(emoji), contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(20.dp))
        Text(value, color = RiseColors.Text, style = MaterialTheme.typography.headlineSmall, fontFamily = HeadingFont)
        Text(label, color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium)
    }
}
