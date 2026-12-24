package com.ramadanrise.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
    val nav = LocalNav.current
    val clock = LocalClock.current
    val lang = LocalLang.current
    val cfg = s.timeConfig()
    val zone = remember(s) { ZoneId.of(cfg.city.zone) }
    val now = zonedNow(clock.value, zone)
    val today = now.toLocalDate()
    val times = remember(today, s) { TimesEngine.dayTimes(cfg, today) }
    val due = rememberDuePrayer(s, book)
    val totals = remember(book) { book.totals() }
    val owed = qaza.owedTotal(totals)
    var sheet by remember { mutableStateOf<Salah?>(null) }

    TabPage(
        header = {
            TabHeader(
                L("Prayers", "نماز"),
                subtitle = Fmt.date(today, lang, if (lang == Lang.UR) "EEEE، d MMMM" else "EEEE, d MMMM") + " · " + cfg.city.name.str(),
            )
        },
        action = due?.let { d -> L("Mark ${d.label.en}", "${d.label.ur} درج کریں") to { sheet = d } },
    ) {
        item { PrayerList(today, today, now, times, book, Modifier.padding(top = 20.dp)) { sheet = it } }
        item { WeekBlock(today, book) }
        item {
            Section(L("More about prayers", "نماز کے بارے میں مزید")) {
                LinkRow(
                    L("Qaza prayers", "قضا نمازیں"), { nav.push(Page.QAZA) },
                    value = if (owed == 0) null else L("$owed to make up", "$owed باقی"),
                )
                LinkRow(L("Earlier days", "پچھلے دن"), { nav.push(Page.EARLIER) })
                LinkRow(L("30-day timetable", "30 دن کے اوقات"), { nav.push(Page.TIMETABLE) })
                LinkRow(L("Qibla direction", "قبلہ کی سمت"), { nav.push(Page.QIBLA) })
            }
        }
    }
    sheet?.let { salah -> PrayerSheet(today, salah, s, book) { sheet = null } }
}

/**
 * The day's five prayers and sunrise, one row each. A prayer whose time has come is a tappable row
 * (it says "Mark", or how it was marked); sunrise and prayers still to come are plain text.
 */
@Composable
private fun PrayerList(
    date: LocalDate,
    today: LocalDate,
    now: ZonedDateTime,
    times: DayTimes,
    book: DayBook,
    modifier: Modifier = Modifier,
    onPick: (Salah) -> Unit,
) {
    val is24 = LocalIs24.current
    val next = times.prayers.firstOrNull { it.key != PrayerKey.SUNRISE && it.time.isAfter(now) }?.key
    Column(modifier.fillMaxWidth()) {
        Hairline()
        times.prayers.forEach { slot ->
            val salah = Salah.of(slot.key)
            val time = Fmt.time(slot.time, is24)
            if (salah == null) {
                PrayerRowFrame(slot.key.label.str(), time, dim = true) {
                    Text(L("Fajr ends", "فجر کا وقت ختم"), color = RiseColors.Muted, style = MaterialTheme.typography.bodyLarge)
                }
                return@forEach
            }
            val mark = book.mark(date, salah)
            val started = date.isBefore(today) || !now.isBefore(slot.time)
            when {
                mark != PrayerMark.NONE -> PrayerRowFrame(salah.label.str(), time, onClick = { onPick(salah) }) {
                    if (mark.prayed || mark == PrayerMark.EXCUSED) Tick()
                    Text(markLabel(mark), color = RiseColors.Muted, style = MaterialTheme.typography.bodyLarge)
                    Chevron(size = 18.dp)
                }
                started -> PrayerRowFrame(salah.label.str(), time, onClick = { onPick(salah) }) {
                    Text(L("Mark", "درج کریں"), color = RiseColors.Tap, style = MaterialTheme.typography.labelLarge)
                    Chevron(size = 18.dp)
                }
                else -> PrayerRowFrame(salah.label.str(), time) {
                    if (slot.key == next && date == today) {
                        val mins = ChronoUnit.MINUTES.between(now, slot.time) + 1
                        Text(inShort(mins), color = RiseColors.Muted, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerRowFrame(
    name: String,
    time: String,
    dim: Boolean = false,
    onClick: (() -> Unit)? = null,
    end: @Composable () -> Unit,
) {
    val color = if (dim) RiseColors.Muted else RiseColors.Text
    val click = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().then(click).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, color = color, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(104.dp), maxLines = 1)
            Text(time, color = color, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { end() }
        }
        Hairline()
    }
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

/** The last seven days as dots: filled when all five prayers were kept that day. Not tappable. */
@Composable
private fun WeekBlock(today: LocalDate, book: DayBook) {
    val lang = LocalLang.current
    val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val full = days.count { book.complete(it) && book.prayedOn(it) > 0 }
    val fill = RiseColors.Progress
    val ink = RiseColors.Text
    val line = RiseColors.Hairline2
    Column(Modifier.padding(top = 32.dp)) {
        TitleText(L("This week", "یہ ہفتہ"))
        MutedText(
            when (full) {
                0 -> L("A full day means all five prayers. Your first one is waiting.", "مکمل دن یعنی پانچوں نمازیں۔ پہلا دن آپ کا منتظر ہے۔")
                1 -> L("1 full day so far, all five prayers", "اب تک 1 مکمل دن، پانچوں نمازیں")
                else -> L("$full full days so far, all five prayers each day", "اب تک $full مکمل دن، ہر دن پانچوں نمازیں")
            },
            Modifier.padding(top = 2.dp),
        )
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            days.forEach { d ->
                val done = book.complete(d) && book.prayedOn(d) > 0
                Column(Modifier.width(36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(26.dp)) {
                        val r = size.minDimension / 2
                        when {
                            done -> drawCircle(fill, r)
                            d == today -> drawCircle(ink, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                            else -> drawCircle(line, r - 0.5f.dp.toPx(), style = Stroke(1.dp.toPx()))
                        }
                    }
                    Text(
                        Fmt.date(d, lang, "EEEEE"), color = RiseColors.Muted, style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 6.dp), maxLines = 1, textAlign = TextAlign.Center,
                    )
                }
            }
        }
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
        item { PrayerList(date, today, now, times, book) { sheet = it } }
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
