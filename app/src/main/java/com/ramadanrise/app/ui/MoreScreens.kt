package com.ramadanrise.app.ui

import com.ramadanrise.app.core.AppClock
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.BuildConfig
import com.ramadanrise.app.ads.BannerAd
import com.ramadanrise.app.core.AlarmEvent
import com.ramadanrise.app.core.AlarmPlanner
import com.ramadanrise.app.core.AlarmPrefs
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.BadgeStats
import com.ramadanrise.app.core.Badges
import com.ramadanrise.app.core.Certificate
import com.ramadanrise.app.core.DayPlan
import com.ramadanrise.app.core.Duas
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.Tier
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.data.Groups
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.share.ShareCards
import com.ramadanrise.app.share.ShareOut
import com.ramadanrise.app.share.ShareTarget
import com.ramadanrise.app.share.Stories
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

// ------------------------------------------------------------------- more tab

@Composable
fun MoreScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val lang = LocalLang.current
    Column(Modifier.fillMaxSize()) {
        TabHeader(L("More", "مزید"))
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (BuildConfig.DEBUG) item { TestModeEntry() }
            item { SectionLabel(L("Tools", "ٹولز")) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolTile("📿", L("Tasbeeh", "تسبیح"), Modifier.weight(1f)) { nav.push(Page.TASBEEH) }
                    ToolTile("🧭", L("Qibla", "قبلہ"), Modifier.weight(1f)) { nav.push(Page.QIBLA) }
                    ToolTile("📅", L("Timetable", "اوقات"), Modifier.weight(1f)) { nav.push(Page.TIMETABLE) }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolTile("💰", L("Zakat", "زکوٰۃ"), Modifier.weight(1f)) { nav.push(Page.ZAKAT) }
                    ToolTile("🌾", L("Fitrana", "فطرانہ"), Modifier.weight(1f)) { nav.push(Page.FITRANA) }
                    ToolTile("📜", L("Certificates", "اسناد"), Modifier.weight(1f)) { nav.push(Page.CERTIFICATES) }
                }
            }
            item { SectionLabel(L("Your app", "آپ کی ایپ")) }
            item {
                RiseCard(padding = 6.dp) {
                    val limit = s.alarms.dailyLimit
                    if (Groups.available) MenuRow("🤝", L("Groups", "گروپس"), L("Private boards with family and friends", "گھر والوں اور دوستوں کے ساتھ نجی بورڈ")) { nav.push(Page.GROUPS) }
                    MenuRow("🔔", L("Notifications & reminders", "نوٹیفکیشنز اور یاد دہانیاں"), if (limit > 0) L("At most $limit a day", "روزانہ زیادہ سے زیادہ $limit") else L("No daily limit", "کوئی حد نہیں")) { nav.push(Page.NOTIFICATIONS) }
                    MenuRow("⏰", L("Alarm check", "الارم چیک"), L("Make sure Sehri rings on this phone", "یقینی بنائیں کہ سحری کا الارم بجے")) { nav.push(Page.ALARMS) }
                    MenuRow("🎯", L("My goals", "میرے اہداف"), L("Fasts, Quran, Taraweeh, dhikr, charity", "روزے، قرآن، تراویح، ذکر، صدقہ")) { nav.push(Page.GOALS) }
                    MenuRow("🕌", L("Qaza prayers", "قضا نمازیں"), L("Track prayers to make up", "قضا نمازوں کا حساب")) { nav.push(Page.QAZA) }
                    MenuRow("⚙️", L("Settings", "سیٹنگز"), L("City, fiqh, language, timings", "شہر، فقہ، زبان، اوقات")) { nav.push(Page.SETTINGS) }
                    MenuRow(
                        "🔒", L("Privacy", "پرائیویسی"),
                        if (Groups.available) L("What stays on your phone, and what groups share", "کیا فون پر رہتا ہے، اور گروپس کیا شیئر کرتے ہیں")
                        else L("Your data stays on your phone", "آپ کا ڈیٹا آپ کے فون پر رہتا ہے"),
                    ) { nav.push(Page.PRIVACY) }
                }
            }
            item {
                RiseCard(tone = Tone.Lit, onClick = {
                    ShareCards.shareText(
                        ctx,
                        if (lang == Lang.UR) "رمضان رائز: نماز کی یاد دہانی جس کا جواب نوٹیفکیشن سے دیں، سحری الارم، روزہ و نماز ٹریکر، فضیلت کے ساتھ دعائیں اور بیجز۔ میرے ساتھ شامل ہوں! 🌙"
                        else "Ramadan Rise: prayer reminders you answer right from the notification, a Sehri alarm, a prayer & fasting tracker, duas with their virtues, and badges. Join me! 🌙",
                    )
                }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(RiseIcons.Mail, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(L("Invite family & friends", "گھر والوں اور دوستوں کو دعوت دیں"), color = RiseColors.Text, style = MaterialTheme.typography.titleMedium)
                            Text(L("Every prayer they pray because of you is reward for you too.", "آپ کی وجہ سے پڑھی گئی ہر نماز کا اجر آپ کو بھی ملے گا۔"), color = RiseColors.Text.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                Text(
                    "Ramadan Rise ${BuildConfig.VERSION_NAME}",
                    color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        }
        BannerAd()
    }
}

@Composable
fun MenuRow(emoji: String, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EmojiBadge(emoji, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (subtitle != null) Text(subtitle, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
        }
        Icon(RiseIcons.Forward, contentDescription = null, tint = RiseColors.Muted, modifier = Modifier.size(18.dp))
    }
}

// ---------------------------------------------------------- notification settings

@Composable
fun eventLabel(e: AlarmEvent, extra: String): String {
    val prayer = Salah.named(extra)?.label?.str() ?: com.ramadanrise.app.core.PrayerKey.entries.firstOrNull { it.name == extra }?.label?.str() ?: ""
    return when (e) {
        AlarmEvent.SEHRI_WAKE -> L("Sehri wake-up alarm", "سحری کا الارم")
        AlarmEvent.SEHRI_LAST_CALL -> L("Sehri last call", "سحری کی آخری کال")
        AlarmEvent.IFTAR_COUNTDOWN -> L("Live Iftar countdown", "افطار کا کاؤنٹ ڈاؤن")
        AlarmEvent.IFTAR -> L("Iftar time", "افطار کا وقت")
        AlarmEvent.PRAYER -> L("$prayer time", "$prayer کا وقت")
        AlarmEvent.PRAYER_CHECK -> L("Did you pray $prayer?", "کیا $prayer پڑھی؟")
        AlarmEvent.SPARK -> L("Daily Spark", "روزانہ اسپارک")
        AlarmEvent.CHECK_IN -> L("Log today's fast", "آج کا روزہ درج کریں")
        AlarmEvent.DUA_DAY -> L("Dua of the day", "آج کی دعا")
        AlarmEvent.QURAN_DAY -> L("Quran reminder", "تلاوت کی یاد دہانی")
        AlarmEvent.TARAWEEH_CHECK -> L("Did you pray Taraweeh?", "کیا تراویح پڑھی؟")
        AlarmEvent.LAST_TEN -> L("Laylatul Qadr night", "شبِ قدر کی رات")
        AlarmEvent.FRIDAY -> L("Jumu'ah: al-Kahf & durood", "جمعہ: الکہف اور درود")
        AlarmEvent.ADHKAR_AM -> L("Morning adhkar", "صبح کے اذکار")
        AlarmEvent.ADHKAR_PM -> L("Evening adhkar", "شام کے اذکار")
        AlarmEvent.BEDTIME -> L("Before sleep", "سونے سے پہلے")
        AlarmEvent.MOON_START -> L("Ramadan moon question", "رمضان کے چاند کا سوال")
        AlarmEvent.MOON_EID -> L("Eid moon question", "عید کے چاند کا سوال")
        AlarmEvent.COUNTDOWN -> L("Ramadan countdown", "رمضان کاؤنٹ ڈاؤن")
        else -> e.name
    }
}

@Composable
fun NotificationSettingsScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val a = s.alarms
    fun set(f: (AlarmPrefs) -> AlarmPrefs) = Repo.updateSettings { it.copy(alarms = f(it.alarms)) }
    val clock = LocalClock.current
    val zone = remember(s) { ZoneId.of(s.timeConfig().city.zone) }
    val today = zonedNow(clock.value, zone).toLocalDate()
    // The most a day can bring: nothing marked done yet.
    val plan = remember(s, today) { AlarmPlanner.dayPlan(today, s) }
    val ramadanDay = remember(s, today) {
        val p = RamadanCalendar.relevant(today, s)
        val d = if (p.dayOf(today) != null) today else p.start.plusDays(20)
        AlarmPlanner.dayPlan(d, s)
    }
    var showDay by rememberSaveable { mutableStateOf(false) }

    PageFrame(L("Notifications", "نوٹیفکیشنز")) {
        item {
            RiseCard(tone = Tone.Niche) {
                Text(L("Helpful, never overwhelming", "مفید، مگر بوجھ نہیں"), color = RiseColors.Text, style = MaterialTheme.typography.titleMedium)
                Hint(
                    L(
                        "Pick the most reminders you want in a day. Sehri, Iftar and moon questions always come. Anything you've already done is skipped.",
                        "منتخب کریں کہ دن میں زیادہ سے زیادہ کتنی یاد دہانیاں آئیں۔ سحری، افطار اور چاند کے سوال ہمیشہ آئیں گے۔ جو کام ہو چکا اس کی یاد دہانی نہیں آئے گی۔",
                    ),
                )
                Spacer(Modifier.height(12.dp))
                Choices(AlarmPlanner.DAILY_LIMITS, a.dailyLimit, { if (it == 0) L("No limit", "کوئی حد نہیں") else "$it" }, { v -> set { it.copy(dailyLimit = v) } })
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("📅", "${plan.count}", L("today, at most", "آج، زیادہ سے زیادہ"), Modifier.weight(1f), RiseColors.Gold)
                    StatTile("🌙", "${ramadanDay.count}", L("a Ramadan day", "رمضان کا ایک دن"), Modifier.weight(1f))
                    StatTile("✋", "${plan.dropped.size}", L("held back by the limit today", "آج حد کی وجہ سے روکی گئیں"), Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (showDay) L("Hide today's schedule ▲", "آج کا شیڈول چھپائیں ▲") else L("See today's schedule ▼", "آج کا شیڈول دیکھیں ▼"),
                    color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clip(RoundedCornerShape(3.dp)).clickable { showDay = !showDay }.padding(6.dp),
                )
                if (showDay) DaySchedule(plan)
            }
        }
        item { SectionLabel(L("Always on · Ramadan essentials", "ہمیشہ · رمضان کی بنیادی یاد دہانیاں")) }
        item {
            RiseCard {
                ToggleRow(L("⏰ Sehri wake-up alarm", "⏰ سحری کا الارم"), L("Rings like an alarm clock", "الارم کلاک کی طرح بجے گا"), a.sehriWake, { v -> set { it.copy(sehriWake = v) } })
                if (a.sehriWake) {
                    Hint(L("Wake me before Sehri ends:", "سحری ختم ہونے سے پہلے جگائیں:"))
                    Spacer(Modifier.height(6.dp))
                    Choices(listOf(30, 45, 60, 90), a.sehriWakeMinutes, { L("$it min", "$it منٹ") }, { v -> set { it.copy(sehriWakeMinutes = v) } })
                    Spacer(Modifier.height(6.dp))
                }
                ToggleRow(L("⏳ Last call (10 min left)", "⏳ آخری کال (10 منٹ باقی)"), null, a.sehriLastCall, { v -> set { it.copy(sehriLastCall = v) } })
                ToggleRow(L("🌅 Iftar time", "🌅 افطار کا وقت"), L("With a one-tap “I fasted” button", "ایک ٹیپ ”روزہ رکھا“ بٹن کے ساتھ"), a.iftarAlert, { v -> set { it.copy(iftarAlert = v) } })
                ToggleRow(L("🌙 Moon-sighting questions", "🌙 چاند کے بارے میں سوال"), L("Fix the start or Eid date in one tap", "آغاز یا عید کی تاریخ ایک ٹیپ میں درست"), a.moonPrompts, { v -> set { it.copy(moonPrompts = v) } })
                ToggleRow(L("📅 Sehri & Iftar outside Ramadan", "📅 رمضان کے علاوہ بھی سحری و افطار"), L("For Shawwal, Monday & Thursday fasts", "شوال، پیر اور جمعرات کے روزوں کے لیے"), a.everyDay, { v -> set { it.copy(everyDay = v) } })
            }
        }
        item { SectionLabel(L("Prayer check-ins", "نماز کی یاد دہانی")) }
        item {
            RiseCard {
                ToggleRow(
                    L("🕌 “Did you pray?” check-ins", "🕌 ”کیا نماز پڑھی؟“ یاد دہانی"),
                    L("Answer Yes or Not yet from the notification. Not yet reminds you again before the time ends.", "نوٹیفکیشن سے ہی ”جی“ یا ”ابھی نہیں“ کہیں۔ ”ابھی نہیں“ پر وقت ختم ہونے سے پہلے دوبارہ یاد دلائے گی۔"),
                    a.prayerCheckIns, { v -> set { it.copy(prayerCheckIns = v) } },
                )
                if (a.prayerCheckIns) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Salah.entries.forEach { p ->
                            val on = a.checkIn(p)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (on) RiseColors.Gold else RiseColors.CardHigh)
                                    .border(1.dp, if (on) RiseColors.Gold else RiseColors.Stroke, RoundedCornerShape(2.dp))
                                    .clickable { set { it.withCheckIn(p, !it.checkIn(p)) } }
                                    .semantics { stateDescription = if (on) "on" else "off" }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    p.label.str(),
                                    color = if (on) RiseColors.Night else RiseColors.Dim,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                ToggleRow(L("🔔 Prayer time (adhan) alerts", "🔔 نماز کے وقت کا الرٹ"), L("A short alert as each prayer begins", "ہر نماز کا وقت شروع ہونے پر مختصر الرٹ"), a.prayerReminders, { v -> set { it.copy(prayerReminders = v) } })
            }
        }
        item { SectionLabel(L("Ramadan", "رمضان")) }
        item {
            RiseCard {
                ToggleRow(L("⏱️ Live Iftar countdown", "⏱️ افطار کا لائیو کاؤنٹ ڈاؤن"), L("Last 20 minutes in your notifications", "آخری 20 منٹ نوٹیفکیشن میں"), a.iftarCountdown, { v -> set { it.copy(iftarCountdown = v) } })
                ToggleRow(L("✨ Daily Spark & fast check-in", "✨ روزانہ اسپارک اور روزے کا اندراج"), null, a.motivation, { v -> set { it.copy(motivation = v) } })
                ToggleRow(L("🌃 Taraweeh check-in", "🌃 تراویح کی یاد دہانی"), null, a.taraweehCheck, { v -> set { it.copy(taraweehCheck = v) } })
                ToggleRow(L("✨ Last ten nights (Laylatul Qadr)", "✨ آخری عشرہ (شبِ قدر)"), L("Odd nights 21–29", "طاق راتیں 21 تا 29"), a.lastTenNights, { v -> set { it.copy(lastTenNights = v) } })
            }
        }
        item { SectionLabel(L("Daily good habits", "روزانہ کی اچھی عادتیں")) }
        item {
            RiseCard {
                ToggleRow(L("🤲 Dua of the day", "🤲 آج کی دعا"), L("With its virtue and source, at 10 am", "فضیلت اور حوالے کے ساتھ، صبح 10 بجے"), a.duaOfDay, { v -> set { it.copy(duaOfDay = v) } })
                ToggleRow(L("📖 Quran reminder", "📖 تلاوت کی یاد دہانی"), L("Before Asr, skipped once you've read", "عصر سے پہلے، پڑھنے کے بعد نہیں آئے گی"), a.quranReminder, { v -> set { it.copy(quranReminder = v) } })
                ToggleRow(L("🕌 Jumu'ah reminder", "🕌 جمعہ کی یاد دہانی"), L("Surah al-Kahf and durood on Fridays", "جمعہ کو سورۃ الکہف اور درود"), a.friday, { v -> set { it.copy(friday = v) } })
                ToggleRow(L("🌅 Morning & evening adhkar", "🌅 صبح و شام کے اذکار"), L("Two a day — turn on if you want them", "دن میں دو — چاہیں تو آن کریں"), a.adhkar, { v -> set { it.copy(adhkar = v) } })
                ToggleRow(L("🌜 Before-sleep reminder", "🌜 سونے سے پہلے کی یاد دہانی"), L("Ayat al-Kursi and Surah al-Mulk", "آیت الکرسی اور سورۃ الملک"), a.bedtime, { v -> set { it.copy(bedtime = v) } })
            }
        }
        item { PermissionsPanel() }
    }
}

@Composable
private fun DaySchedule(plan: DayPlan) {
    val is24 = LocalIs24.current
    Column(Modifier.padding(top = 4.dp)) {
        if (plan.kept.isEmpty() && plan.dropped.isEmpty()) {
            Hint(L("Nothing planned today.", "آج کچھ نہیں۔"))
        }
        (plan.kept.map { it to true } + plan.dropped.map { it to false }).sortedBy { it.first.at }.forEach { (p, kept) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(Fmt.time(p.at, is24), color = if (kept) RiseColors.Gold else RiseColors.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(78.dp))
                Text(
                    eventLabel(p.event, p.extra) + if (!kept) L(" · held back", " · روکی گئی") else if (p.event.essential) L(" · always", " · ہمیشہ") else "",
                    color = if (kept) RiseColors.Text else RiseColors.Muted, style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

// ------------------------------------------------------------- certificates

@Composable
fun CertificatesScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val book by Repo.book.collectAsStateWithLifecycle()
    val duaCounts by Repo.duaCounts.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    val phase = rememberPhase(s)
    val period = phase.period
    val log = logs[period.hijriYear] ?: RamadanLog(period.hijriYear)
    val stats = remember(log, book, duaCounts) { BadgeStats.of(log, book, duaCounts) }
    var name by rememberSaveable { mutableStateOf(s.displayName) }

    PageFrame(L("Certificates", "اسناد")) {
        item {
            RiseCard {
                Text(L("Name on your certificates", "اسناد پر آپ کا نام"), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    singleLine = true,
                    placeholder = { Text(L("e.g. Ayesha Khan", "مثلاً عائشہ خان"), color = RiseColors.Muted) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RiseColors.Gold, unfocusedBorderColor = RiseColors.Stroke,
                        focusedTextColor = RiseColors.Text, unfocusedTextColor = RiseColors.Text, cursorColor = RiseColors.Gold,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Hint(L("Stays on this phone. Also used in your greeting.", "صرف اسی فون پر رہتا ہے۔ سلام میں بھی استعمال ہوگا۔"), Modifier.weight(1f))
                    GoldButton(L("Save", "محفوظ کریں"), { Repo.updateSettings { it.copy(displayName = name.trim()) } }, enabled = name.trim() != s.displayName)
                }
            }
        }
        items(Certificate.entries) { c ->
            val (done, need) = c.progress(stats, period.length)
            val unlocked = done >= need
            RiseCard(tone = if (unlocked) Tone.Lit else Tone.Panel, border = if (unlocked) RiseColors.Gold.copy(alpha = 0.7f) else RiseColors.Stroke) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Medal(if (unlocked) c.emoji else "🔒", if (unlocked) tierColor(Tier.GOLD) else null, size = 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.title.str(), color = if (unlocked) RiseColors.Gold else RiseColors.Text, fontWeight = FontWeight.Bold)
                        Text(c.requirement.str(), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(12.dp))
                ProgressBar(done / need.toFloat(), if (unlocked) RiseColors.Mint else RiseColors.Gold)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (unlocked) {
                        Icon(RiseIcons.Check, contentDescription = null, tint = RiseColors.Mint, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        if (unlocked) L("Earned · $done / $need", "حاصل · $done / $need") else "$done / $need",
                        color = if (unlocked) RiseColors.Mint else RiseColors.Dim,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f),
                    )
                    if (unlocked) {
                        GoldButton(L("View & share", "دیکھیں اور شیئر کریں"), { nav.open(Page.SHARE, "cert:${c.name}") })
                    }
                }
            }
        }
        item {
            Hint(
                L(
                    "Certificates celebrate your effort. Only Allah knows what is accepted — may He accept it from you.",
                    "اسناد آپ کی کوشش کا جشن ہیں۔ قبولیت کا علم صرف اللہ کو ہے — اللہ آپ سے قبول فرمائے۔",
                ),
                color = RiseColors.Muted,
            )
        }
    }
}

// ------------------------------------------------------------ share preview

private class ShareImage(val bitmap: Bitmap, val name: String, val message: Tx)

private fun buildShare(ctx: Context, arg: String, s: AppSettings): ShareImage? {
    val lang = s.lang
    val zone = ZoneId.of(s.timeConfig().city.zone)
    val today = AppClock.today(zone)
    val period = RamadanCalendar.relevant(today, s)
    val log = Repo.log(period.hijriYear)
    val book = Repo.book.value
    val stats = Repo.stats(period.hijriYear)
    val parts = arg.split(':')
    return when (parts[0]) {
        "today" -> {
            val r = Repo.ramadanDayOf(today)
            ShareImage(
                Stories.prayerDay(ctx, lang, today, book, book.streak(today), r?.second, r?.let { log.streak(it.second) } ?: 0, period.hijriYear),
                "ramadan-rise-today",
                Tx("My prayers today 🕌 Join me on Ramadan Rise", "آج کی میری نمازیں 🕌 رمضان رائز پر میرے ساتھ شامل ہوں"),
            )
        }
        "streak" -> ShareImage(
            Stories.streak(ctx, lang, book.streak(today), Tx("days of all five prayers", "دن سے پانچوں نمازیں"), book.bestStreak()),
            "ramadan-rise-streak",
            Tx("My prayer streak 🔥", "میری نمازوں کا تسلسل 🔥"),
        )
        "journey" -> ShareImage(
            Stories.journey(ctx, lang, period.hijriYear, stats, s.goals.fasts, s.goals.quranJuzTarget, Badges.all.count { it.level(stats) > 0 }),
            "ramadan-rise-journey",
            Tx("My Ramadan journey 🌙 Join me!", "میرا رمضان کا سفر 🌙 آپ بھی شامل ہوں!"),
        )
        "badge" -> {
            val b = Badges.byId(parts.getOrNull(1) ?: "") ?: return null
            val tier = Tier.entries.getOrNull(parts.getOrNull(2)?.toIntOrNull() ?: 0) ?: Tier.BRONZE
            ShareImage(
                Stories.badge(ctx, lang, b, tier, stats),
                "ramadan-rise-badge-${b.id}",
                Tx("I earned the ${b.title.en} badge (${tier.label.en}) 🏅", "مجھے ${b.title.ur} بیج (${tier.label.ur}) ملا 🏅"),
            )
        }
        "dua" -> {
            val d = Duas.byId(parts.getOrNull(1) ?: "") ?: return null
            ShareImage(Stories.dua(ctx, lang, d), "ramadan-rise-dua-${d.id}", Tx("A beautiful dua 🤲 ${d.title.en}", "ایک خوبصورت دعا 🤲 ${d.title.ur}"))
        }
        "cert" -> {
            val c = Certificate.entries.firstOrNull { it.name == parts.getOrNull(1) } ?: return null
            ShareImage(
                Stories.certificate(ctx, lang, c, period.hijriYear, s.displayName, today),
                "ramadan-rise-certificate-${c.name.lowercase()}",
                Tx("Alhamdulillah! ${c.title.en} 🎉", "الحمدللہ! ${c.title.ur} 🎉"),
            )
        }
        else -> null
    }
}

@Composable
fun SharePreviewScreen(arg: String) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val s by Repo.settings.collectAsStateWithLifecycle()
    val image by produceState<ShareImage?>(null, arg, s.lang) {
        value = withContext(Dispatchers.Default) { buildShare(ctx.applicationContext, arg, s) }
    }
    val targets = remember { ShareOut.targets(ctx) }
    val saved = L("Saved to Pictures › Ramadan Rise", "تصاویر › Ramadan Rise میں محفوظ")
    val failed = L("Couldn't open that app", "وہ ایپ نہیں کھل سکی")

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        TopBar(L("Share", "شیئر"), onBack = { nav.pop() })
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            val img = image
            if (img == null) {
                CircularProgressIndicator(color = RiseColors.Gold)
            } else {
                Image(
                    img.bitmap.asImageBitmap(),
                    contentDescription = L("Preview of the image to share", "شیئر کی جانے والی تصویر"),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.clip(RoundedCornerShape(3.dp)).border(1.dp, RiseColors.Stroke, RoundedCornerShape(3.dp)),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            targets.forEach { t ->
                val (icon, label) = when (t) {
                    ShareTarget.INSTAGRAM -> RiseIcons.Camera to L("Story", "اسٹوری")
                    ShareTarget.WHATSAPP -> RiseIcons.Chat to "WhatsApp"
                    ShareTarget.SAVE -> RiseIcons.Download to L("Save", "محفوظ")
                    ShareTarget.MORE -> RiseIcons.Share to L("More", "مزید")
                }
                val lead = t == ShareTarget.INSTAGRAM
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (lead) RiseColors.Gold else RiseColors.Card)
                        .border(1.dp, if (lead) RiseColors.Gold else RiseColors.Text.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
                        .clickable(enabled = image != null) {
                            val img = image ?: return@clickable
                            val ok = ShareOut.send(ctx, t, img.bitmap, img.name, img.message.get(s.lang))
                            if (t == ShareTarget.SAVE) Toast.makeText(ctx, if (ok) saved else failed, Toast.LENGTH_SHORT).show()
                            else if (!ok) Toast.makeText(ctx, failed, Toast.LENGTH_SHORT).show()
                        }
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(icon, contentDescription = null, tint = if (lead) RiseColors.NightDeep else RiseColors.Gold, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(label, color = if (lead) RiseColors.NightDeep else RiseColors.Text, style = MaterialTheme.typography.labelLarge, fontWeight = if (lead) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                }
            }
        }
        if (ShareTarget.INSTAGRAM in targets && BuildConfig.FACEBOOK_APP_ID.isEmpty()) {
            Hint(
                L("Instagram opens with your image — choose Story.", "انسٹاگرام آپ کی تصویر کے ساتھ کھلے گا — اسٹوری منتخب کریں۔"),
                Modifier.fillMaxWidth().padding(bottom = 12.dp).padding(horizontal = 16.dp),
                color = RiseColors.Muted,
            )
        }
    }
}
