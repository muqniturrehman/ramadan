package com.ramadanrise.app.ui

import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.core.AlarmPlanner
import com.ramadanrise.app.core.AppClock
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Hijri
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.data.Repo
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Test build only: move the app's clock to try Ramadan, the alarms and the check-ins on any day.
 * The phone's own clock is not touched.
 */
@Composable
fun TestModeScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val offset by Repo.testOffset.collectAsStateWithLifecycle()
    val clock = LocalClock.current
    val lang = LocalLang.current
    val is24 = LocalIs24.current
    val ctx = LocalContext.current
    val cfg = s.timeConfig()
    val zone = ZoneId.of(cfg.city.zone)
    val now = zonedNow(clock.value, zone)
    val date = now.toLocalDate()
    val realNow = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(zone)
    // Chips always point at the coming (or current) Ramadan by the real date.
    val period = remember(s, realNow.toLocalDate()) { RamadanCalendar.relevant(realNow.toLocalDate(), s) }
    val times = remember(s, date) { TimesEngine.dayTimes(cfg, date) }
    val plan = remember(s, date, clock.value / 60) { AlarmPlanner.dayPlan(date, s, Repo.planState).kept.sortedBy { it.at } }

    fun jump(target: ZonedDateTime, toast: String? = null) {
        Repo.setTestOffset(AppClock.offsetFor(target))
        if (toast != null) Toast.makeText(ctx, toast, Toast.LENGTH_LONG).show()
    }
    /** Another day, same time of day. */
    fun day(d: LocalDate) = jump(ZonedDateTime.of(d, now.toLocalTime(), zone))
    fun dayAt(d: LocalDate, pick: (com.ramadanrise.app.core.DayTimes) -> ZonedDateTime) = jump(pick(TimesEngine.dayTimes(cfg, d)))

    PageFrame(L("Test mode", "ٹیسٹ موڈ")) {
        item {
            RiseCard(tone = if (offset != 0L) Tone.Lit else Tone.Niche) {
                Text(
                    if (offset == 0L) L("The app is using the real date and time", "ایپ اصل تاریخ اور وقت استعمال کر رہی ہے")
                    else L("The app thinks it is", "ایپ کے مطابق ابھی"),
                    color = RiseColors.Dim,
                )
                Text(
                    Fmt.date(date, lang, if (lang == Lang.UR) "EEEE d MMMM yyyy" else "EEE d MMM yyyy") + " · " + Fmt.time(now, is24),
                    color = RiseColors.Text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                )
                Text(Hijri.format(date, s), color = RiseColors.Gold, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                if (offset != 0L) {
                    GoldButton(L("Back to real time", "اصل وقت پر واپس"), { Repo.setTestOffset(0) }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                }
                Hint(
                    L(
                        "Your phone's clock is not changed. The app, its alarms and its notifications all follow this time, so you can test Ramadan today.",
                        "فون کی گھڑی نہیں بدلتی۔ ایپ، اس کے الارم اور نوٹیفکیشن اسی وقت کے مطابق چلتے ہیں، تاکہ آپ آج ہی رمضان آزما سکیں۔",
                    ),
                )
            }
        }

        item { SectionLabel(L("Pretend it's Ramadan ${period.hijriYear}", "فرض کریں رمضان ${period.hijriYear} ہے")) }
        item {
            RiseCard {
                Text(L("Day (keeps the time of day)", "دن (وقت وہی رہے گا)"), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagChip(L("1st fast", "پہلا روزہ"), date == period.dateOf(1), { day(period.dateOf(1)) })
                    TagChip(L("12th fast", "12واں روزہ"), date == period.dateOf(12), { day(period.dateOf(12)) })
                    TagChip(L("21st night", "21ویں شب"), false, { dayAt(period.dateOf(20)) { it.isha.plusMinutes(30) } })
                    TagChip(L("27th night", "27ویں شب"), false, { dayAt(period.dateOf(26)) { it.isha.plusMinutes(30) } })
                    TagChip(L("Last fast", "آخری روزہ"), date == period.lastDay, { day(period.lastDay) })
                    TagChip(L("Chand Raat", "چاند رات"), false, { dayAt(period.lastDay) { it.maghrib.plusMinutes(45) } })
                    TagChip(L("Eid day", "عید کا دن"), date == period.eid, { jump(ZonedDateTime.of(period.eid, LocalTime.of(9, 0), zone)) })
                    TagChip(L("A day before Ramadan", "رمضان سے ایک دن پہلے"), date == period.start.minusDays(1), { day(period.start.minusDays(1)) })
                }
                Spacer(Modifier.height(14.dp))
                Text(L("Time on this day", "اس دن کا وقت"), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagChip(L("Sehri time", "سحری کا وقت"), false, { jump(times.sehriEnd.minusMinutes(40)) })
                    TagChip(L("Fasting (2 pm)", "روزہ (دوپہر 2 بجے)"), false, { jump(ZonedDateTime.of(date, LocalTime.of(14, 0), zone)) })
                    TagChip(L("Iftar in 2 min", "افطار میں 2 منٹ"), false, { jump(times.iftar.minusMinutes(2)) })
                    TagChip(L("Taraweeh time", "تراویح کا وقت"), false, { jump(times.isha.plusMinutes(60)) })
                    TagChip(L("Real time of day", "اصل وقت"), false, { jump(ZonedDateTime.of(date, realNow.toLocalTime(), zone)) })
                }
            }
        }

        item { SectionLabel(L("Get a notification in 1 minute", "1 منٹ میں نوٹیفکیشن")) }
        item {
            RiseCard {
                Hint(
                    L(
                        "Tap one: the app jumps to a minute before it, so it arrives in about a minute. Lock the phone to test the Sehri alarm.",
                        "کسی ایک پر ٹیپ کریں: ایپ اس سے ایک منٹ پہلے پر چلی جائے گی، تو یہ تقریباً ایک منٹ میں آئے گی۔ سحری الارم آزمانے کے لیے فون لاک کر دیں۔",
                    ),
                )
                Spacer(Modifier.height(6.dp))
                if (plan.isEmpty()) Hint(L("Nothing is planned on this day.", "اس دن کچھ مقرر نہیں۔"))
                plan.forEach { p ->
                    val label = eventLabel(p.event, p.extra)
                    val toast = L("In about a minute: $label", "تقریباً ایک منٹ میں: $label")
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { jump(p.at.minusMinutes(1), toast) }
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(Fmt.time(p.at, is24), color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(84.dp))
                        Text(label, color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text("›", color = RiseColors.Muted)
                    }
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = 4.dp)) {
                Hint(
                    L(
                        "Only in the test app. Anything you log while testing stays in it; to start fresh, clear the test app's storage in Android Settings › Apps.",
                        "یہ صرف ٹیسٹ ایپ میں ہے۔ ٹیسٹ کے دوران جو درج کریں وہ اسی میں رہے گا؛ نئے سرے سے شروع کرنے کے لیے اینڈرائیڈ سیٹنگز › ایپس میں ٹیسٹ ایپ کی اسٹوریج صاف کریں۔",
                    ),
                    color = RiseColors.Muted,
                )
            }
        }
    }
}

/** Shown on Today while the test clock is moved, so it is never forgotten. Test build only. */
@Composable
fun TestModeBanner() {
    val offset by Repo.testOffset.collectAsStateWithLifecycle()
    if (offset == 0L) return
    val s by Repo.settings.collectAsStateWithLifecycle()
    val clock = LocalClock.current
    val lang = LocalLang.current
    val is24 = LocalIs24.current
    val nav = LocalNav.current
    val now = zonedNow(clock.value, ZoneId.of(s.timeConfig().city.zone))
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(RiseColors.Dawn.copy(alpha = 0.18f))
            .border(1.dp, RiseColors.Dawn.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
            .clickable { nav.push(Page.TEST_MODE) }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(RiseIcons.Flask, contentDescription = null, tint = RiseColors.Dawn, modifier = Modifier.padding(end = 10.dp).size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(L("Test mode is on", "ٹیسٹ موڈ آن ہے"), color = RiseColors.Text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            Text(
                Fmt.date(now.toLocalDate(), lang, if (lang == Lang.UR) "d MMMM yyyy" else "d MMM yyyy") + " · " + Fmt.time(now, is24) + " · " + Hijri.format(now.toLocalDate(), s),
                color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium, maxLines = 1,
            )
        }
        Text(L("Change", "بدلیں"), color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Icon(RiseIcons.Forward, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(16.dp))
    }
}

/** The entry at the top of More. Test build only. */
@Composable
fun TestModeEntry() {
    val offset by Repo.testOffset.collectAsStateWithLifecycle()
    val s by Repo.settings.collectAsStateWithLifecycle()
    val clock = LocalClock.current
    val lang = LocalLang.current
    val nav = LocalNav.current
    val now = zonedNow(clock.value, ZoneId.of(s.timeConfig().city.zone))
    RiseCard(tone = Tone.Niche, border = RiseColors.Dawn.copy(alpha = 0.7f), onClick = { nav.push(Page.TEST_MODE) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(RiseIcons.Flask, tint = RiseColors.Dawn, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(L("Test mode", "ٹیسٹ موڈ"), color = RiseColors.Text, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (offset == 0L) L("Pretend it's Ramadan and get any notification in a minute", "فرض کریں رمضان ہے اور کوئی بھی نوٹیفکیشن ایک منٹ میں پائیں")
                    else L("On · ", "آن · ") + Hijri.format(now.toLocalDate(), s),
                    color = if (offset == 0L) RiseColors.Dim else RiseColors.Gold, style = MaterialTheme.typography.bodySmall,
                )
            }
            Text("›", color = RiseColors.Muted, style = MaterialTheme.typography.titleLarge)
        }
    }
}
