package com.ramadanrise.app.ui

import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
@OptIn(ExperimentalLayoutApi::class)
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
    // The shortcuts always point at the coming (or current) Ramadan by the real date.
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

    PageFrame(
        L("Test mode", "ٹیسٹ موڈ"),
        action = if (offset != 0L) L("Back to real time", "اصل وقت پر واپس") to { Repo.setTestOffset(0) } else null,
    ) {
        item {
            Column {
                MutedText(
                    if (offset == 0L) L("The app is using the real date and time", "ایپ اصل تاریخ اور وقت استعمال کر رہی ہے")
                    else L("The app thinks it is", "ایپ کے مطابق ابھی"),
                )
                TitleText(Fmt.date(date, lang, if (lang == Lang.UR) "EEEE d MMMM yyyy" else "EEE d MMM yyyy") + " · " + Fmt.time(now, is24))
                MutedText(Hijri.format(date, s))
                MutedText(
                    L(
                        "Your phone's clock is not changed. The app, its alarms and its notifications all follow this time, so you can test Ramadan today.",
                        "فون کی گھڑی نہیں بدلتی۔ ایپ، اس کے الارم اور نوٹیفکیشن اسی وقت کے مطابق چلتے ہیں، تاکہ آپ آج ہی رمضان آزما سکیں۔",
                    ),
                    Modifier.padding(top = 8.dp),
                )
            }
        }
        item {
            Section(L("Pretend it's Ramadan ${period.hijriYear}", "فرض کریں رمضان ${period.hijriYear} ہے"), sub = L("Jump to a day. The time of day stays.", "کسی دن پر جائیں۔ وقت وہی رہے گا۔"), top = 20.dp) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Link(L("1st fast", "پہلا روزہ"), { day(period.dateOf(1)) }, chevron = false)
                    Link(L("12th fast", "12واں روزہ"), { day(period.dateOf(12)) }, chevron = false)
                    Link(L("21st night", "21ویں شب"), { dayAt(period.dateOf(20)) { it.isha.plusMinutes(30) } }, chevron = false)
                    Link(L("27th night", "27ویں شب"), { dayAt(period.dateOf(26)) { it.isha.plusMinutes(30) } }, chevron = false)
                    Link(L("Last fast", "آخری روزہ"), { day(period.lastDay) }, chevron = false)
                    Link(L("Chand Raat", "چاند رات"), { dayAt(period.lastDay) { it.maghrib.plusMinutes(45) } }, chevron = false)
                    Link(L("Eid day", "عید کا دن"), { jump(ZonedDateTime.of(period.eid, LocalTime.of(9, 0), zone)) }, chevron = false)
                    Link(L("A day before Ramadan", "رمضان سے ایک دن پہلے"), { day(period.start.minusDays(1)) }, chevron = false)
                }
            }
        }
        item {
            Section(L("Time on this day", "اس دن کا وقت"), top = 20.dp) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Link(L("Sehri time", "سحری کا وقت"), { jump(times.sehriEnd.minusMinutes(40)) }, chevron = false)
                    Link(L("Fasting (2 pm)", "روزہ (دوپہر 2 بجے)"), { jump(ZonedDateTime.of(date, LocalTime.of(14, 0), zone)) }, chevron = false)
                    Link(L("Iftar in 2 min", "افطار میں 2 منٹ"), { jump(times.iftar.minusMinutes(2)) }, chevron = false)
                    Link(L("Taraweeh time", "تراویح کا وقت"), { jump(times.isha.plusMinutes(60)) }, chevron = false)
                    Link(L("Real time of day", "اصل وقت"), { jump(ZonedDateTime.of(date, realNow.toLocalTime(), zone)) }, chevron = false)
                }
            }
        }
        item {
            Section(
                L("Get a notification in 1 minute", "1 منٹ میں نوٹیفکیشن"),
                sub = L(
                    "Tap one: the app jumps to a minute before it. Lock the phone to test the Sehri alarm.",
                    "کسی ایک پر ٹیپ کریں: ایپ اس سے ایک منٹ پہلے پر چلی جائے گی۔ سحری الارم آزمانے کے لیے فون لاک کر دیں۔",
                ),
                top = 20.dp,
            ) {
                if (plan.isEmpty()) MutedText(L("Nothing is planned on this day.", "اس دن کچھ مقرر نہیں۔"), Modifier.padding(vertical = 12.dp))
                plan.forEach { p ->
                    val label = eventLabel(p.event, p.extra)
                    val toast = L("In about a minute: $label", "تقریباً ایک منٹ میں: $label")
                    LinkRow(label, { jump(p.at.minusMinutes(1), toast) }, value = Fmt.time(p.at, is24))
                }
            }
        }
        item {
            MutedText(
                L(
                    "Only in the test app. Anything you log while testing stays in it. To start fresh, clear the test app's storage in Android Settings › Apps.",
                    "یہ صرف ٹیسٹ ایپ میں ہے۔ ٹیسٹ کے دوران جو درج کریں وہ اسی میں رہے گا۔ نئے سرے سے شروع کرنے کے لیے اینڈرائیڈ سیٹنگز › ایپس میں ٹیسٹ ایپ کی اسٹوریج صاف کریں۔",
                ),
                Modifier.padding(top = 12.dp),
            )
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
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        MutedText(
            L("Test mode: ", "ٹیسٹ موڈ: ") + Fmt.date(now.toLocalDate(), lang, "d MMM") + " · " + Fmt.time(now, is24),
            Modifier.weight(1f), maxLines = 1,
        )
        Link(L("Change", "بدلیں"), { nav.push(Page.TEST_MODE) })
    }
}

/** The entry near the end of More. Test build only. */
@Composable
fun TestModeEntry() {
    val offset by Repo.testOffset.collectAsStateWithLifecycle()
    val s by Repo.settings.collectAsStateWithLifecycle()
    val clock = LocalClock.current
    val nav = LocalNav.current
    val now = zonedNow(clock.value, ZoneId.of(s.timeConfig().city.zone))
    Section(L("Testing", "ٹیسٹنگ")) {
        LinkRow(
            L("Test mode", "ٹیسٹ موڈ"), { nav.push(Page.TEST_MODE) },
            sub = if (offset == 0L) L("Pretend it's Ramadan and get any notification in a minute", "فرض کریں رمضان ہے اور کوئی بھی نوٹیفکیشن ایک منٹ میں پائیں")
            else L("On · ", "آن · ") + Hijri.format(now.toLocalDate(), s),
        )
    }
}
