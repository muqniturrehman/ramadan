package com.ramadanrise.app.ui

import com.ramadanrise.app.BuildConfig
import android.content.Context
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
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
            IconAction(Icons.Filled.LocationOn, s.city().name.str(), RiseColors.Gold) { nav.push(Page.CITY) }
            IconAction(Icons.Filled.Notifications, L("Notifications", "نوٹیفکیشنز")) { nav.push(Page.NOTIFICATIONS) }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (BuildConfig.DEBUG) item { TestModeBanner() }
            item { if (phase.kind == PhaseKind.BEFORE_RAMADAN) NextPrayerHero(s, period, phase) else Hero(phase, s, log) }
            if (ramadanNow || phase.kind == PhaseKind.CHAND_RAAT || s.alarms.everyDay ||
                (phase.kind == PhaseKind.BEFORE_RAMADAN && period.daysUntilStart(today) <= 3)
            ) {
                item { TimesStrip(phase, s) }
            }
            moonPrompt(phase, s, flags)?.let { prompt -> item { prompt() } }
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
                Text(
                    L("Share today's progress as a story ›", "آج کی پیش رفت اسٹوری میں شیئر کریں ›"),
                    color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { nav.open(Page.SHARE, "today") }.padding(12.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// ------------------------------------------------------------ next prayer hero

/** The sky for the part of the day a prayer falls in. */
fun skyFor(key: PrayerKey): androidx.compose.ui.graphics.Brush = when (key) {
    PrayerKey.FAJR -> RiseColors.fajrSky
    PrayerKey.SUNRISE, PrayerKey.DHUHR -> RiseColors.morningSky
    PrayerKey.ASR -> RiseColors.asrSky
    PrayerKey.MAGHRIB -> RiseColors.sunsetSky
    PrayerKey.ISHA -> RiseColors.nightSky
}

/** Outside Ramadan the hero counts down to the next prayer, with the sun's path through the day. */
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
    RiseCard(brush = skyFor(next.key), padding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L("Next prayer", "اگلی نماز"), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                Text(next.key.label.str(), color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(Fmt.time(next.time, is24), color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.titleMedium)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(L("in", "باقی"), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                Text(Fmt.hms(next.time.toEpochSecond() - clock.value), style = CountdownStyle.copy(fontSize = 34.sp), color = Color.White)
            }
        }
        Spacer(Modifier.height(12.dp))
        SunPath(times, now)
        if (period != null && phase != null) {
            Spacer(Modifier.height(12.dp))
            val daysLeft = period.daysUntilStart(phase.today.date)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    L("🌙 Ramadan ${period.hijriYear} in $daysLeft days", "🌙 رمضان ${period.hijriYear} میں $daysLeft دن"),
                    color = Color.White, bg = Color.Black.copy(alpha = 0.22f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    Fmt.date(period.start, LocalLang.current, "d MMM yyyy") + L(" · expected", " · متوقع"),
                    color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

/** A dashed arc from Fajr to Isha with a dot for each prayer and the sun (or moon) where we are now. */
@Composable
fun SunPath(t: DayTimes, now: java.time.ZonedDateTime) {
    val start = t.fajr.toEpochSecond()
    val end = t.isha.toEpochSecond()
    val f = ((now.toEpochSecond() - start).toFloat() / (end - start)).coerceIn(0f, 1f)
    val night = now.isBefore(t.fajr) || now.isAfter(t.isha)
    val marks = listOf(t.fajr, t.sunrise, t.dhuhr, t.asr, t.maghrib, t.isha).map { ((it.toEpochSecond() - start).toFloat() / (end - start)).coerceIn(0f, 1f) }
    val rtl = LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(56.dp)) {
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
            path, Color.White.copy(alpha = 0.45f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 2.dp.toPx(),
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
            ),
        )
        marks.forEach { drawCircle(Color.White.copy(alpha = 0.8f), 3.5.dp.toPx(), pt(it)) }
        val sun = pt(f)
        if (night) {
            drawCircle(Color(0xFFF5E6B8), 9.dp.toPx(), sun)
        } else {
            drawCircle(Color(0x55FFD36B), 16.dp.toPx(), sun)
            drawCircle(Color(0xFFFFD36B), 9.dp.toPx(), sun)
        }
    }
}

// ------------------------------------------------------------ today's prayers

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
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L("Today's prayers", "آج کی نمازیں"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
                Hint(L("Tap when prayed · hold for jamaat, late or missed", "پڑھنے پر ٹیپ کریں · باجماعت، قضا یا چھوٹ جانے کے لیے دبا کر رکھیں"))
            }
            Ring(done / 5f, RiseColors.Gold, size = 48.dp, stroke = 5.dp) {
                Text("$done/5", color = RiseColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Salah.entries.forEach { salah ->
                val slot = times.prayers.first { it.key == salah.key }
                val started = !now.isBefore(slot.time)
                val mark = book.mark(date, salah)
                PrayerChip(
                    salah, Fmt.time(slot.time, is24), mark, started, Modifier.weight(1f),
                    onTap = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        Notifier.cancel(ctx, Notifier.prayerId(salah))
                        nav.celebrate(Repo.setPrayer(date, salah, if (mark == PrayerMark.NONE) PrayerMark.PRAYED else PrayerMark.NONE))
                    },
                    onHold = { picker = salah },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    done == 5 -> L("💯 All five today — alhamdulillah!", "💯 آج پانچوں نمازیں — الحمدللہ!")
                    streak > 0 -> L("🔥 $streak-day streak of all five prayers", "🔥 $streak دن سے پانچوں نمازیں")
                    else -> L("Every prayer you log builds your streak.", "ہر درج نماز آپ کا تسلسل بناتی ہے۔")
                },
                color = if (done == 5 || streak > 0) RiseColors.Gold else RiseColors.Dim,
                style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f),
            )
            Text(
                L("Details ›", "تفصیل ›"), color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { nav.goTab(Tab.PRAYERS) }.padding(6.dp),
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

fun markColor(m: PrayerMark): Color = when (m) {
    PrayerMark.PRAYED -> RiseColors.Gold
    PrayerMark.JAMAAT -> RiseColors.Mint
    PrayerMark.LATE -> RiseColors.Dawn
    PrayerMark.MISSED -> RiseColors.Rose
    PrayerMark.EXCUSED -> RiseColors.Sky
    PrayerMark.NONE -> RiseColors.CardTop
}

fun markSymbol(m: PrayerMark): String = when (m) {
    PrayerMark.PRAYED -> "✓"
    PrayerMark.JAMAAT -> "✓✓"
    PrayerMark.LATE -> "↻"
    PrayerMark.MISSED -> "✕"
    PrayerMark.EXCUSED -> "–"
    PrayerMark.NONE -> ""
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PrayerChip(salah: Salah, time: String, mark: PrayerMark, enabled: Boolean, modifier: Modifier, onTap: () -> Unit, onHold: () -> Unit) {
    val c = markColor(mark)
    val active = enabled || mark != PrayerMark.NONE
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (mark != PrayerMark.NONE) c.copy(alpha = 0.16f) else RiseColors.CardHigh)
            .border(1.dp, if (mark != PrayerMark.NONE) c.copy(alpha = 0.8f) else RiseColors.Stroke, RoundedCornerShape(16.dp))
            .combinedClickable(enabled = active, onClick = onTap, onLongClick = onHold)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(30.dp).clip(androidx.compose.foundation.shape.CircleShape)
                .background(if (mark != PrayerMark.NONE) c else Color.Transparent)
                .border(1.5.dp, if (mark != PrayerMark.NONE) c else if (enabled) RiseColors.Dim else RiseColors.Muted.copy(alpha = 0.5f), androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(markSymbol(mark), color = RiseColors.Night, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
        }
        Spacer(Modifier.height(6.dp))
        Text(salah.label.str(), color = if (active) RiseColors.Text else RiseColors.Muted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(time, color = RiseColors.Dim, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
fun PrayerMarkDialog(salah: Salah, current: PrayerMark, onDismiss: () -> Unit, onPick: (PrayerMark) -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RiseColors.Card,
        title = { Text(salah.label.str(), color = RiseColors.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(PrayerMark.PRAYED, PrayerMark.JAMAAT, PrayerMark.LATE, PrayerMark.MISSED, PrayerMark.EXCUSED, PrayerMark.NONE).forEach { m ->
                    val sel = m == current
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (sel) markColor(m).copy(alpha = 0.22f) else RiseColors.CardHigh)
                            .border(1.dp, if (sel) markColor(m) else RiseColors.Stroke, RoundedCornerShape(14.dp))
                            .clickable { onPick(m) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(22.dp).clip(androidx.compose.foundation.shape.CircleShape).background(markColor(m)), contentAlignment = Alignment.Center) {
                            Text(markSymbol(m), color = RiseColors.Night, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(markLabel(m), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                            markHelp(m)?.let { Text(it, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { Text(L("Close", "بند"), color = RiseColors.Gold, modifier = Modifier.clickable(onClick = onDismiss).padding(12.dp)) },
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
            Text("$done/${habits.size}", color = RiseColors.Gold, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            habits.forEach { h ->
                val on = book.has(date, h)
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (on) RiseColors.Mint.copy(alpha = 0.18f) else RiseColors.CardHigh)
                        .border(1.dp, if (on) RiseColors.Mint else RiseColors.Stroke, RoundedCornerShape(16.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            Repo.setHabit(date, h, !on)
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(if (on) "✅" else h.emoji, fontSize = 22.sp)
                    Text(h.label.str(), color = RiseColors.Text, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

// --------------------------------------------------------------- dua of the day

@Composable
fun DuaOfDayCard(date: java.time.LocalDate, book: DayBook, counts: Map<String, Int>) {
    val nav = LocalNav.current
    val dua = Duas.ofTheDay(date)
    val recited = book.has(date, Habit.DUA)
    RiseCard(brush = RiseColors.prepHero, onClick = { nav.open(Page.DUA, dua.id) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L("🤲 Dua of the day", "🤲 آج کی دعا"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                Text(dua.title.str(), color = RiseColors.Text, style = MaterialTheme.typography.titleMedium)
            }
            IconButton(onClick = { nav.open(Page.SHARE, "dua:${dua.id}") }) {
                Icon(Icons.Filled.Share, contentDescription = L("Share", "شیئر"), tint = RiseColors.Dim)
            }
        }
        Spacer(Modifier.height(8.dp))
        ArabicText(dua.arabic, size = 22)
        Spacer(Modifier.height(8.dp))
        Text(dua.meaning.str(), color = RiseColors.Text.copy(alpha = 0.92f), style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
        dua.virtue?.let {
            Spacer(Modifier.height(8.dp))
            Text("✨ " + it.str(), color = RiseColors.Gold, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (recited) {
                Pill(L("✓ Recited today", "✓ آج پڑھ لی"), color = RiseColors.Mint)
                Spacer(Modifier.weight(1f))
                Text(L("${counts[dua.id] ?: 0}× in total", "کل ${counts[dua.id] ?: 0} بار"), color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium)
            } else {
                GoldButton(L("I recited it ✓", "میں نے پڑھ لی ✓"), { nav.celebrate(Repo.reciteDua(dua.id, date)) }, Modifier.weight(1f))
                GhostButton(L("Open", "کھولیں"), { nav.open(Page.DUA, dua.id) })
            }
        }
    }
}

/** Arabic text, always right-to-left and centred, in a larger size. */
@Composable
fun ArabicText(text: String, size: Int = 24, color: Color = RiseColors.Text) {
    CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
        Text(text, color = color, fontSize = size.sp, lineHeight = (size * 1.75f).sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

// ----------------------------------------------------------------------- hero

@Composable
private fun Hero(phase: Phase, s: AppSettings, log: RamadanLog) {
    val period = phase.period
    val nav = LocalNav.current
    val lang = LocalLang.current
    val is24 = LocalIs24.current
    val brush = when (phase.kind) {
        PhaseKind.NIGHT -> RiseColors.nightHero
        PhaseKind.FASTING -> RiseColors.dayHero
        PhaseKind.BEFORE_RAMADAN -> RiseColors.prepHero
        PhaseKind.CHAND_RAAT, PhaseKind.AFTER_RAMADAN -> RiseColors.eidHero
    }
    val starry = phase.kind == PhaseKind.NIGHT || phase.kind == PhaseKind.BEFORE_RAMADAN
    RiseCard(brush = brush, padding = 20.dp) {
        Box(Modifier.fillMaxWidth()) {
            // Stars sit behind the text and keep to the right-hand side, away from the numbers.
            if (starry) Stars(Modifier.matchParentSize())
            Column {
                when (phase.kind) {
                    PhaseKind.BEFORE_RAMADAN -> {
                        val daysLeft = period.daysUntilStart(phase.today.date)
                        Pill(L("Ramadan ${period.hijriYear} AH", "رمضان ${period.hijriYear} ہجری"))
                        Spacer(Modifier.height(10.dp))
                        Text(L("Ramadan begins in", "رمضان شروع ہونے میں"), color = RiseColors.Dim)
                        if (daysLeft >= 2 || phase.target == null) {
                            Text(L("$daysLeft days", "$daysLeft دن"), style = CountdownStyle, color = Color.White)
                        } else {
                            Countdown(phase)
                        }
                        Text(
                            L(
                                "Expected ${Fmt.date(period.start, lang, "EEEE d MMMM yyyy")} · subject to moon sighting",
                                "متوقع ${Fmt.date(period.start, lang, "EEEE d MMMM yyyy")} · رویتِ ہلال سے مشروط",
                            ),
                            color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            L("The best preparation starts today. Set your intention and rise.", "بہترین تیاری آج سے شروع ہوتی ہے۔ نیت کریں اور اٹھ کھڑے ہوں۔"),
                            color = Color.White, style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    PhaseKind.NIGHT, PhaseKind.FASTING -> {
                        val day = phase.day ?: 1
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Pill(L("Day $day of ${period.length}", "${period.length} میں سے $day واں روزہ"), color = Color.White, bg = Color.Black.copy(alpha = 0.22f))
                            Spacer(Modifier.width(8.dp))
                            Pill(Content.ashraTitles[period.ashraOf(day) - 1].str().substringAfter("· "), color = RiseColors.Gold, bg = Color.Black.copy(alpha = 0.22f))
                        }
                        Spacer(Modifier.height(12.dp))
                        val fasting = phase.kind == PhaseKind.FASTING
                        Text(if (fasting) L("Iftar in", "افطار میں") else L("Sehri ends in", "سحری ختم ہونے میں"), color = Color.White.copy(alpha = 0.85f))
                        Countdown(phase)
                        val targetTime = phase.target?.let { Fmt.time(it, is24) } ?: ""
                        Text(
                            if (fasting) L("Iftar at $targetTime", "افطار $targetTime پر") else L("Sehri ends at $targetTime", "سحری $targetTime پر ختم"),
                            color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium,
                        )
                        if (fasting) {
                            Spacer(Modifier.height(12.dp))
                            FastProgress(phase)
                        } else {
                            Spacer(Modifier.height(10.dp))
                            // At night phase.day is the coming fast, so this is night `day`.
                            val oddNight = day in 21..29 && day % 2 == 1
                            Text(
                                if (oddNight) {
                                    L(
                                        "✨ Tonight may be Laylatul Qadr — better than a thousand months. Pray, make dua, give.",
                                        "✨ آج کی رات شبِ قدر ہو سکتی ہے — ہزار مہینوں سے بہتر۔ نماز، دعا اور صدقہ کریں۔",
                                    )
                                } else {
                                    L("Rise for Sehri — there is blessing in it. 🌙", "سحری کے لیے اٹھیں — اس میں برکت ہے۔ 🌙")
                                },
                                color = if (oddNight) RiseColors.Gold else Color.White, style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    PhaseKind.CHAND_RAAT -> {
                        Text("🌙", fontSize = 40.sp)
                        Text(L("Chand Raat Mubarak!", "چاند رات مبارک!"), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(
                            L(
                                "You completed Ramadan with ${log.fastedCount} fasts. Eid ul-Fitr is expected tomorrow, in sha Allah.",
                                "آپ نے ${log.fastedCount} روزوں کے ساتھ رمضان مکمل کیا۔ ان شاء اللہ کل عید الفطر متوقع ہے۔",
                            ),
                            color = Color.White,
                        )
                        Spacer(Modifier.height(12.dp))
                        GoldButton(L("Pay Fitrana before Eid prayer", "عید کی نماز سے پہلے فطرانہ ادا کریں"), { nav.push(Page.FITRANA) }, Modifier.fillMaxWidth())
                    }
                    PhaseKind.AFTER_RAMADAN -> {
                        val next = RamadanCalendar.next(period, s)
                        Text("🎉", fontSize = 40.sp)
                        Text(L("Eid Mubarak!", "عید مبارک!"), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(
                            L(
                                "You kept ${log.fastedCount} fasts this Ramadan. Keep the habits alive — fast six days of Shawwal.",
                                "آپ نے اس رمضان ${log.fastedCount} روزے رکھے۔ عادتیں قائم رکھیں — شوال کے چھ روزے رکھیں۔",
                            ),
                            color = Color.White,
                        )
                        Spacer(Modifier.height(8.dp))
                        Pill(
                            L("Next Ramadan in ${next.daysUntilStart(phase.today.date)} days", "اگلا رمضان ${next.daysUntilStart(phase.today.date)} دن میں"),
                            color = Color.White, bg = Color.Black.copy(alpha = 0.22f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Countdown(phase: Phase) {
    val clock = LocalClock.current
    val target = phase.target ?: return
    val left = target.toEpochSecond() - clock.value
    Text(Fmt.hms(left), style = CountdownStyle, color = Color.White)
}

@Composable
private fun FastProgress(phase: Phase) {
    val clock = LocalClock.current
    val now = zonedNow(clock.value, phase.today.iftar.zone)
    val p = PhaseEngine.fastProgress(now, phase.today)
    val pct = (p * 100).toInt()
    ProgressBar(p, RiseColors.Gold, height = 10.dp)
    Spacer(Modifier.height(8.dp))
    val line = when {
        pct < 25 -> L("Strong start! Allah sees every hour of your patience.", "زبردست آغاز! اللہ آپ کے صبر کا ہر لمحہ دیکھ رہا ہے۔")
        pct < 50 -> L("$pct% done. Keep your tongue and eyes fasting too.", "$pct% مکمل۔ زبان اور آنکھوں کا بھی روزہ رکھیں۔")
        pct < 75 -> L("$pct% done — more than halfway. Hold on!", "$pct% مکمل — آدھے سے زیادہ سفر طے۔ ڈٹے رہیں!")
        pct < 95 -> L("$pct% done. Almost there — prepare your Iftar dua.", "$pct% مکمل۔ منزل قریب ہے — افطار کی دعا تیار رکھیں۔")
        else -> L("Iftar is near. Make dua — this is a blessed time.", "افطار قریب ہے۔ دعا مانگیں — یہ قبولیت کا وقت ہے۔")
    }
    Text(line, color = Color.White, style = MaterialTheme.typography.bodyMedium)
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
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TimeBox(L("Sehri ends", "سحری کا اختتام"), Fmt.time(t.sehriEnd, is24), "🌙", Modifier.weight(1f))
        TimeBox(L("Iftar", "افطار"), Fmt.time(t.iftar, is24), "🌅", Modifier.weight(1f))
    }
    Text(
        L("${Fmt.date(date, lang)} · ${s.fiqh.label.en} · tap for full timetable", "${Fmt.date(date, lang)} · ${s.fiqh.label.ur} · مکمل اوقات کے لیے دبائیں"),
        color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
        modifier = Modifier.padding(top = 6.dp).clickable { nav.push(Page.TIMETABLE) },
    )
}

@Composable
private fun TimeBox(label: String, time: String, emoji: String, modifier: Modifier) {
    val nav = LocalNav.current
    RiseCard(modifier, onClick = { nav.push(Page.TIMETABLE) }, padding = 14.dp) {
        Text("$emoji  $label", color = RiseColors.Dim, style = MaterialTheme.typography.labelLarge)
        Text(time, color = RiseColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineSmall)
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
            RiseCard {
                Text(L("🌙 Moon sighting", "🌙 رویتِ ہلال"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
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
                GoldButton(L("Dates are correct ✓", "تاریخ درست ہے ✓"), { Repo.setFlag("moonOk_$year") }, Modifier.fillMaxWidth())
            }
        }
    }
    val day = p.dayOf(date)
    if (day == 29 && s.lengthFor(year) == null) {
        return {
            RiseCard(brush = RiseColors.prepHero) {
                Text(L("🌙 Eid moon tonight?", "🌙 آج عید کا چاند؟"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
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
    RiseCard {
        Text(
            if (fastingNow) L("Today's fast · Day $day", "آج کا روزہ · $day رمضان") else L("How did fast $day go?", "$day رمضان کا روزہ کیسا رہا؟"),
            style = MaterialTheme.typography.titleMedium, color = RiseColors.Text,
        )
        Text(
            if (fastingNow) L("Log it at Iftar — or now if you're unwell or travelling.", "افطار پر درج کریں — یا ابھی، اگر طبیعت خراب ہے یا سفر میں ہیں۔")
            else L("Logging keeps your streak alive.", "اندراج سے آپ کا تسلسل قائم رہتا ہے۔"),
            color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MarkChip(L("✓ Fasted", "✓ رکھا"), RiseColors.Mint, mark == FastMark.FASTED, Modifier.weight(1.3f)) {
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
            Text(
                L("🔥 $streak-day streak · excused days never break it", "🔥 $streak دن کا تسلسل · عذر والے دن اسے نہیں توڑتے"),
                color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun MarkChip(text: String, color: Color, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) color else color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) RiseColors.Night else color, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// ---------------------------------------------------------------------- spark

@Composable
private fun SparkCard(day: Int, onShare: () -> Unit) {
    val spark = Content.spark(day)
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("✨ Today's Spark", "✨ آج کا اسپارک"), color = RiseColors.Gold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = L("Share", "شیئر"), tint = RiseColors.Dim) }
        }
        Text(spark.text.str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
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
        Text(L("✨ Spark", "✨ اسپارک"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(spark.text.str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
        spark.ref?.let { Text("— " + it.str(), color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium) }
    }
}

// ------------------------------------------------------------ challenge/deeds

@Composable
private fun ChallengeCard(period: RamadanPeriod, day: Int, log: RamadanLog) {
    val nav = LocalNav.current
    val done = log.deed(Deed.CHALLENGE, day)
    RiseCard(brush = if (done) RiseColors.prepHero else null) {
        Text(L("⭐ Today's mini challenge", "⭐ آج کا چھوٹا چیلنج"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(Content.challenge(day).str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(10.dp))
        if (done) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(L("Done! MashaAllah 🌟", "ہو گیا! ماشاءاللہ 🌟"), color = RiseColors.Mint, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    L("Undo", "واپس"), color = RiseColors.Dim,
                    modifier = Modifier.clickable { Repo.setDeed(period.hijriYear, day, Deed.CHALLENGE, false) }.padding(6.dp),
                )
            }
        } else {
            GoldButton(L("I did it ✓", "میں نے کر لیا ✓"), { nav.celebrate(Repo.setDeed(period.hijriYear, day, Deed.CHALLENGE, true)) }, Modifier.fillMaxWidth())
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
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (done) RiseColors.Gold.copy(alpha = 0.22f) else RiseColors.CardHigh)
            .border(1.dp, if (done) RiseColors.Gold else RiseColors.Stroke, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(if (done) "✅" else deed.emoji, fontSize = 22.sp)
        Text(
            deed.label.str(), color = if (enabled) RiseColors.Text else RiseColors.Muted,
            style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

// ------------------------------------------------------------------ progress

@Composable
private fun ProgressCard(period: RamadanPeriod, days: CheckDays, log: RamadanLog, s: AppSettings) {
    val g = s.goals
    val streak = log.streak(days.fast ?: days.deeds ?: 0)
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("Your Ramadan so far", "آپ کا رمضان اب تک"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text, modifier = Modifier.weight(1f))
            Pill(L("🔥 $streak · best ${log.bestStreak()}", "🔥 $streak · بہترین ${log.bestStreak()}"))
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
            Text(L("📖 Quran: ${log.quranJuz} of ${g.quranJuzTarget} juz", "📖 قرآن: ${g.quranJuzTarget} میں سے ${log.quranJuz} پارے"), color = RiseColors.Text, modifier = Modifier.weight(1f))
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
        Ring(if (goal > 0) value / goal.toFloat() else 0f, color, size = 66.dp, stroke = 7.dp) {
            Text("$value", color = RiseColors.Text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall, maxLines = 1)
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
            Medal(next.emoji, next.tier(stats)?.let { Color(it.argb) }, size = 54.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(L("Next badge · ", "اگلا بیج · ") + tier.label.str(), color = Color(tier.argb), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(next.title.str(), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                Text(next.measure.str(), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                ProgressBar(value / target.toFloat(), Color(tier.argb))
            }
            Spacer(Modifier.width(10.dp))
            Text("${Fmt.num(value)}/${Fmt.num(target.toLong())}", color = RiseColors.Gold, fontWeight = FontWeight.Bold)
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
        return { DuaHighlight(L("✨ Tonight may be Laylatul Qadr", "✨ آج شبِ قدر ہو سکتی ہے"), "laylatul_qadr", RiseColors.eidHero) }
    }
    val ashra = period.ashraOf(day)
    return { DuaHighlight(Content.ashraTitles[ashra - 1].str(), Content.ashraDuaId(ashra), null) }
}

@Composable
private fun DuaHighlight(title: String, duaId: String, brush: androidx.compose.ui.graphics.Brush?) {
    val nav = LocalNav.current
    val dua = Content.dua(duaId)
    RiseCard(brush = brush, onClick = { nav.open(Page.DUA, duaId) }) {
        Text(title, color = if (brush != null) Color.White else RiseColors.Gold, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        ArabicText(dua.arabic, size = 22, color = Color.White)
        Spacer(Modifier.height(6.dp))
        Text(dua.meaning.str(), color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        dua.virtue?.let { Text("✨ " + it.str(), color = if (brush != null) Color.White else RiseColors.Gold, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp), maxLines = 3, overflow = TextOverflow.Ellipsis) }
        Text(L("Open dua ›", "دعا کھولیں ›"), color = if (brush != null) Color.White else RiseColors.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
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
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isNext) RiseColors.Gold.copy(alpha = 0.16f) else Color.Transparent)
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

private data class PrepItem(val key: String, val emoji: String, val en: String, val ur: String, val page: Page?)

private val prepItems = listOf(
    PrepItem("prep_goals", "🎯", "Set your Ramadan goals", "رمضان کے اہداف طے کریں", Page.GOALS),
    PrepItem("prep_alarm", "⏰", "Test your Sehri alarm", "سحری الارم ٹیسٹ کریں", Page.ALARMS),
    PrepItem("prep_widget", "📱", "Add the countdown widget to your home screen", "ہوم اسکرین پر کاؤنٹ ڈاؤن ویجٹ لگائیں", null),
    PrepItem("prep_duas", "🤲", "Learn the Sehri, Iftar and Ashra duas", "سحری، افطار اور عشروں کی دعائیں سیکھیں", Page.DUAS),
    PrepItem("prep_zakat", "💰", "Work out your Zakat", "اپنی زکوٰۃ کا حساب لگائیں", Page.ZAKAT),
)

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
            Ring(done / prepItems.size.toFloat(), RiseColors.Mint, size = 44.dp, stroke = 5.dp) {
                Text("$done/${prepItems.size}", color = RiseColors.Text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        prepItems.forEach { item ->
            val isDone = item.key in flags
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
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
                Text(if (isDone) "✅" else item.emoji, fontSize = 20.sp)
                Spacer(Modifier.width(10.dp))
                Text(L(item.en, item.ur), color = if (isDone) RiseColors.Dim else RiseColors.Text, modifier = Modifier.weight(1f))
                Text("›", color = RiseColors.Muted, fontSize = 20.sp)
            }
        }
        if (owed > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                L("🌱 You have $owed qaza fasts from last Ramadan. Make them up before this one — log them in Journey.", "🌱 پچھلے رمضان کے $owed قضا روزے باقی ہیں۔ اس رمضان سے پہلے رکھ لیں — سفر میں درج کریں۔"),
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
        Text(emoji, fontSize = 22.sp)
        Text(value, color = RiseColors.Text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(label, color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall)
    }
}
