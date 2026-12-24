package com.ramadanrise.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.alarm.Notifier
import com.ramadanrise.app.core.DayBook
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.PrayerKey
import com.ramadanrise.app.core.PrayerMark
import com.ramadanrise.app.core.Qaza
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.data.Repo
import java.time.LocalDate
import java.time.ZoneId

/** Reminders of why prayer matters, one a day. All from Sahih al-Bukhari or Sahih Muslim. */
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
    val cfg = s.timeConfig()
    val zone = remember(s) { ZoneId.of(cfg.city.zone) }
    val today by remember(zone) { derivedStateOf { zonedNow(clock.value, zone).toLocalDate() } }
    var picked by rememberSaveable { mutableLongStateOf(Long.MIN_VALUE) }
    val date = if (picked == Long.MIN_VALUE || picked > today.toEpochDay()) today else LocalDate.ofEpochDay(picked)
    val totals = remember(book) { book.totals() }

    Column(Modifier.fillMaxSize()) {
        TabHeader(L("Prayers", "نماز"), subtitle = "${cfg.city.name.str()} · ${cfg.method.label.str()}") {
            IconAction(RiseIcons.Calendar, L("Timetable", "نظام الاوقات")) { nav.push(Page.TIMETABLE) }
            IconAction(RiseIcons.Bell, L("Prayer reminders", "نماز کی یاد دہانی")) { nav.push(Page.NOTIFICATIONS) }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { NextPrayerHero(s, null, null) }
            item {
                DayLog(date, today, book) { d -> picked = d.toEpochDay() }
            }
            item { WeekCard(today, book) { d -> picked = d.toEpochDay() } }
            item { SalahStats(today, book) }
            item { QazaSummary(qaza, totals) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolTile("🧭", L("Qibla", "قبلہ"), Modifier.weight(1f)) { nav.push(Page.QIBLA) }
                    ToolTile("📿", L("Tasbeeh", "تسبیح"), Modifier.weight(1f)) { nav.push(Page.TASBEEH) }
                    ToolTile("📅", L("Timetable", "اوقات"), Modifier.weight(1f)) { nav.push(Page.TIMETABLE) }
                }
            }
            item {
                val (text, ref) = salahVirtues[(today.toEpochDay() % salahVirtues.size).toInt()]
                RiseCard(tone = Tone.Niche) {
                    Eyebrow(L("Why it matters", "نماز کی اہمیت"))
                    Spacer(Modifier.height(6.dp))
                    Text(text.str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
                    Text("— " + ref.str(), color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
fun ToolTile(emoji: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(3.dp))
            .background(RiseColors.Card)
            .inlay(RiseColors.Text.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(glyph(emoji), contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = RiseColors.Text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DayLog(date: LocalDate, today: LocalDate, book: DayBook, onDate: (LocalDate) -> Unit) {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val view = LocalView.current
    val clock = LocalClock.current
    val is24 = LocalIs24.current
    val lang = LocalLang.current
    val cfg = s.timeConfig()
    val times = remember(date, s) { TimesEngine.dayTimes(cfg, date) }
    val now = zonedNow(clock.value, ZoneId.of(cfg.city.zone))
    var picker by remember { mutableStateOf<Salah?>(null) }
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundIconText("‹") { onDate(date.minusDays(1)) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    when (date) {
                        today -> L("Today", "آج")
                        today.minusDays(1) -> L("Yesterday", "کل")
                        else -> Fmt.date(date, lang, "EEEE")
                    },
                    color = RiseColors.Text, style = MaterialTheme.typography.titleMedium,
                )
                Text(Fmt.date(date, lang, "d MMMM yyyy"), color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium)
            }
            RoundIconText("›", enabled = date.isBefore(today)) { onDate(date.plusDays(1)) }
        }
        Spacer(Modifier.height(8.dp))
        times.prayers.forEach { slot ->
            val salah = Salah.of(slot.key)
            if (salah == null) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(RiseIcons.Sun, contentDescription = null, tint = RiseColors.Muted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(slot.key.label.str() + L(" · Fajr ends", " · فجر کا وقت ختم"), color = RiseColors.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    Text(Fmt.time(slot.time, is24), color = RiseColors.Muted, style = MaterialTheme.typography.labelMedium)
                }
                return@forEach
            }
            val mark = book.mark(date, salah)
            val started = date.isBefore(today) || !now.isBefore(slot.time)
            val c = markColor(mark)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (mark != PrayerMark.NONE) c.copy(alpha = 0.12f) else RiseColors.NightDeep)
                    .combinedClickable(
                        enabled = started || mark != PrayerMark.NONE,
                        onClick = {
                            if (mark == PrayerMark.NONE) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                Notifier.cancel(ctx, Notifier.prayerId(salah))
                                nav.celebrate(Repo.setPrayer(date, salah, PrayerMark.PRAYED))
                            } else {
                                picker = salah
                            }
                        },
                        onLongClick = { picker = salah },
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.foundation.Canvas(Modifier.size(width = 30.dp, height = 40.dp)) {
                    drawLamp(size.width / 2, 2.dp.toPx(), 0.86.dp.toPx(), lampLook(mark, started, false))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(salah.label.str(), color = if (started) RiseColors.Text else RiseColors.Muted, style = MaterialTheme.typography.titleMedium)
                    Text(Fmt.time(slot.time, is24), color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium)
                }
                if (mark != PrayerMark.NONE) {
                    Pill(markLabel(mark), color = c)
                } else if (started) {
                    Text(
                        L("Mark prayed", "پڑھ لی"), color = RiseColors.NightDeep, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clip(RoundedCornerShape(2.dp)).background(RiseColors.Gold).padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                } else {
                    Text(L("Upcoming", "باقی"), color = RiseColors.Muted, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Hint(L("Hold a prayer to log jamaat, late, missed or excused.", "باجماعت، قضا، چھوٹ جانے یا عذر کے لیے نماز کو دبا کر رکھیں۔"), color = RiseColors.Muted)
    }
    picker?.let { salah ->
        PrayerMarkDialog(salah, book.mark(date, salah), onDismiss = { picker = null }) { m ->
            picker = null
            Notifier.cancel(ctx, Notifier.prayerId(salah))
            nav.celebrate(Repo.setPrayer(date, salah, m))
        }
    }
}

@Composable
private fun WeekCard(today: LocalDate, book: DayBook, onPick: (LocalDate) -> Unit) {
    val lang = LocalLang.current
    val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val perfect = days.count { book.complete(it) && book.prayedOn(it) > 0 }
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("This week", "یہ ہفتہ"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text, modifier = Modifier.weight(1f))
            Pill(L("$perfect/7 complete days", "$perfect/7 مکمل دن"), color = RiseColors.Mint)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEach { d ->
                Column(
                    Modifier.clip(RoundedCornerShape(3.dp)).clickable { onPick(d) }.padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(Fmt.date(d, lang, "EEE"), color = if (d == today) RiseColors.Gold else RiseColors.Dim, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    Spacer(Modifier.height(6.dp))
                    Salah.entries.forEach { s ->
                        val m = book.mark(d, s)
                        val col = if (m == PrayerMark.NONE) RiseColors.Text.copy(alpha = 0.12f) else markColor(m)
                        androidx.compose.foundation.Canvas(Modifier.padding(vertical = 2.dp).size(14.dp)) {
                            drawPath(diamondPath(center, size.minDimension / 2), col)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    if (book.complete(d) && book.prayedOn(d) > 0) {
                        Icon(RiseIcons.Star, contentDescription = L("All five", "پانچوں"), tint = RiseColors.Gold, modifier = Modifier.size(14.dp))
                    } else {
                        Text("${book.prayedOn(d)}", color = RiseColors.Text, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LegendDot(RiseColors.Gold, L("Prayed", "پڑھی"))
            LegendDot(RiseColors.Mint, L("Jamaat", "باجماعت"))
            LegendDot(RiseColors.Dawn, L("Late", "قضا"))
            LegendDot(RiseColors.Rose, L("Missed", "چھوٹی"))
        }
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.Canvas(Modifier.size(10.dp)) { drawPath(diamondPath(center, size.minDimension / 2), color) }
        Spacer(Modifier.width(4.dp))
        Text(label, color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SalahStats(today: LocalDate, book: DayBook) {
    val totals = remember(book) { book.totals() }
    val streak = book.streak(today)
    val best = remember(book) { book.bestStreak() }
    val jamaatPct = if (totals.prayed > 0) totals.jamaat * 100 / totals.prayed else 0
    RiseCard {
        Text(L("Your salah", "آپ کی نماز"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("🔥", "$streak", L("day streak", "دن کا تسلسل"), Modifier.weight(1f), RiseColors.Gold)
            StatTile("🏆", "$best", L("best streak", "بہترین"), Modifier.weight(1f))
            StatTile("💯", "${totals.perfectDays}", L("perfect days", "مکمل دن"), Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("🕌", Fmt.num(totals.prayed.toLong()), L("prayers", "نمازیں"), Modifier.weight(1f))
            StatTile("🌄", "${totals.fajr}", L("Fajr", "فجر"), Modifier.weight(1f))
            StatTile("🤝", "$jamaatPct%", L("in jamaat", "باجماعت"), Modifier.weight(1f))
        }
    }
}

@Composable
private fun QazaSummary(qaza: Qaza, totals: com.ramadanrise.app.core.PrayerTotals) {
    val nav = LocalNav.current
    val owed = qaza.owedTotal(totals)
    RiseCard(onClick = { nav.push(Page.QAZA) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L("Qaza prayers", "قضا نمازیں"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
                Hint(
                    if (owed == 0) L("Nothing to make up — or add old ones you owe.", "کچھ باقی نہیں — یا پرانی قضا نمازیں شامل کریں۔")
                    else L("$owed to make up. One with each prayer clears them steadily.", "$owed باقی۔ ہر نماز کے ساتھ ایک قضا پڑھیں، آہستہ آہستہ مکمل ہو جائیں گی۔"),
                )
            }
            Text(L("Manage ›", "ترتیب ›"), color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge)
        }
        if (owed > 0) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Salah.entries.forEach { s ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(3.dp)).background(RiseColors.CardHigh).padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("${qaza.owed(s, totals)}", color = RiseColors.Text, fontWeight = FontWeight.Bold)
                        Text(s.label.str(), color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Set an estimate of old missed prayers, and count the ones made up. */
@Composable
fun QazaScreen() {
    val qaza by Repo.qaza.collectAsStateWithLifecycle()
    val book by Repo.book.collectAsStateWithLifecycle()
    val totals = remember(book) { book.totals() }
    val view = LocalView.current
    PageFrame(L("Qaza prayers", "قضا نمازیں")) {
        item {
            RiseCard(tone = Tone.Niche) {
                Text(L("Owed in total", "کل باقی"), color = RiseColors.Dim)
                Text("${qaza.owedTotal(totals)}", color = RiseColors.Text, style = CountdownStyle)
                Hint(
                    L(
                        "Missed prayers you log are added automatically. Add older ones as an estimate, then tap “Made up” each time you pray one.",
                        "درج کی گئی چھوٹی نمازیں خود شامل ہوتی ہیں۔ پرانی قضا کا اندازہ شامل کریں، پھر ہر قضا پڑھنے پر ”ادا کی“ دبائیں۔",
                    ),
                    color = RiseColors.Text,
                )
            }
        }
        items(Salah.entries.size) { i ->
            val s = Salah.entries[i]
            RiseCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.label.str(), color = RiseColors.Text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(L("${qaza.owed(s, totals)} owed", "${qaza.owed(s, totals)} باقی"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                }
                Stepper(L("Older ones (estimate)", "پرانی (اندازہ)"), qaza.estimate[i], { v -> Repo.setQaza(qaza.withEstimate(s, v)) }, 0..99_999, step = 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        L("Logged missed: ${totals.missed[i]} · made up: ${qaza.madeUp[i]}", "درج شدہ چھوٹی: ${totals.missed[i]} · ادا: ${qaza.madeUp[i]}"),
                        color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f),
                    )
                    GoldButton(L("Made up +1", "ادا کی +1"), {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        Repo.setQaza(qaza.withMadeUp(s, qaza.madeUp[i] + 1))
                    }, enabled = qaza.owed(s, totals) > 0)
                }
            }
        }
        item {
            Hint(
                L(
                    "Not sure how many you owe? Scholars advise a careful estimate that leaves no doubt. Ask your local scholar about your situation.",
                    "معلوم نہیں کتنی باقی ہیں؟ علماء ایسا محتاط اندازہ لگانے کا مشورہ دیتے ہیں جس میں شک نہ رہے۔ اپنی صورتحال کے لیے مقامی عالم سے پوچھیں۔",
                ),
                color = RiseColors.Muted,
            )
        }
    }
}
