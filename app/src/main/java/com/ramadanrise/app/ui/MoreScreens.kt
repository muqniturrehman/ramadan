package com.ramadanrise.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.vector.ImageVector
import com.ramadanrise.app.data.Groups
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.BuildConfig
import com.ramadanrise.app.ads.BannerAd
import com.ramadanrise.app.core.AlarmEvent
import com.ramadanrise.app.core.AlarmPlanner
import com.ramadanrise.app.core.AlarmPrefs
import com.ramadanrise.app.core.AppClock
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.BadgeStats
import com.ramadanrise.app.core.Badges
import com.ramadanrise.app.core.Certificate
import com.ramadanrise.app.core.DayPlan
import com.ramadanrise.app.core.Duas
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.PhaseEngine
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.Tier
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.share.ShareCards
import com.ramadanrise.app.share.ShareOut
import com.ramadanrise.app.share.ShareTarget
import com.ramadanrise.app.share.Stories
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.ZoneId

// ------------------------------------------------------------------- more tab

/** Everything that isn't daily: duas, charity, settings and sharing. Plain rows, no main action. */
@Composable
fun MoreScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val phase = rememberPhase(s)
    Column(Modifier.fillMaxSize()) {
        androidx.compose.foundation.lazy.LazyColumn(
            Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = Margin, end = Margin, bottom = 32.dp),
        ) {
            item {
                Column(Modifier.statusBarsPadding().padding(top = 28.dp)) {
                    TitleOnPage(L("More", "مزید"), L("Duas, tools and settings", "دعائیں، اوزار اور سیٹنگز"))
                }
            }
            item {
                val tiles = buildList {
                    add(ToolSpec(RiseIcons.Book, L("Duas", "دعائیں"), L("${Duas.all.size} duas with sources", "${Duas.all.size} دعائیں، حوالوں کے ساتھ"), RiseColors.Tap) { nav.push(Page.DUAS) })
                    add(ToolSpec(RiseIcons.Beads, L("Tasbeeh", "تسبیح"), L("Count your dhikr", "ذکر گنیں"), RiseColors.Progress) { nav.push(Page.TASBEEH) })
                    add(ToolSpec(RiseIcons.Compass, L("Qibla", "قبلہ"), L("Find the direction", "سمت معلوم کریں"), Accent.sky) { nav.push(Page.QIBLA) })
                    add(ToolSpec(RiseIcons.Calendar, L("Timetable", "اوقات"), L("All 30 days, to share", "تمام 30 دن، شیئر کے لیے"), Accent.coral) { nav.push(Page.TIMETABLE) })
                    add(ToolSpec(RiseIcons.Scale, L("Zakat", "زکوٰۃ"), L("Work out what you owe", "اپنی زکوٰۃ کا حساب"), RiseColors.Tap) { nav.push(Page.ZAKAT) })
                    add(ToolSpec(RiseIcons.Wheat, L("Fitrana", "فطرانہ"), L("Per person, this year", "فی کس، اس سال"), RiseColors.Progress) { nav.push(Page.FITRANA) })
                    if (Groups.available) add(ToolSpec(RiseIcons.People, L("Groups", "گروپس"), L("Family boards", "گھر والوں کے بورڈ"), Accent.sky) { nav.push(Page.GROUPS) })
                    add(ToolSpec(RiseIcons.Ribbon, L("Certificates", "اسناد"), L("With your name", "آپ کے نام کے ساتھ"), Accent.coral) { nav.push(Page.CERTIFICATES) })
                }
                TileGrid(tiles.size, Modifier.padding(top = 22.dp)) { i, m -> ToolTile(tiles[i], m) }
            }
            item {
                val method = s.fiqh.label.str()
                Section(L("Settings", "سیٹنگز"), top = 26.dp) {
                    IconRow(RiseIcons.Pin, L("Location and timings", "مقام اور اوقات"), s.city().name.str() + (if (lang == Lang.UR) "، " else ", ") + method) { nav.push(Page.LOCATION) }
                    IconRow(RiseIcons.Calendar, L("Ramadan dates", "رمضان کی تاریخیں"), L("From ", "آغاز ") + Fmt.date(phase.period.start, lang, "d MMM")) { nav.push(Page.DATES) }
                    IconRow(RiseIcons.Globe, L("Language", "زبان"), if (lang == Lang.UR) "اردو" else "English") { nav.push(Page.LANGUAGE) }
                    IconRow(RiseIcons.Palette, L("Look", "انداز"), themeName(s.theme).let { (en, ur) -> L(en, ur) }, swatch = true) { nav.push(Page.LOOK) }
                    IconRow(RiseIcons.Bell, L("Notifications and alarms", "نوٹیفکیشنز اور الارم"), null) { nav.push(Page.NOTIFICATIONS) }
                    IconRow(RiseIcons.Shield, L("Privacy", "پرائیویسی"), null) { nav.push(Page.PRIVACY) }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TonalPill(L("Share the app", "ایپ شیئر کریں"), {
                        ShareCards.shareText(
                            ctx,
                            if (lang == Lang.UR) "رمضان رائز: سحری الارم، نماز اور روزے کا ٹریکر، اور فضیلت کے ساتھ دعائیں۔ میرے ساتھ شامل ہوں!"
                            else "Ramadan Rise: a Sehri alarm, a prayer and fasting tracker, and duas with their virtues. Join me!",
                        )
                    }, Modifier.weight(1f), icon = RiseIcons.Share)
                    TonalPill(L("Rate it", "ریٹ کریں"), {
                        runCatching {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, "market://details?id=${ShareCards.STORE_ID}".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }, Modifier.weight(1f), icon = RiseIcons.Star)
                }
                MutedText(
                    L("Every prayer they pray because of you is reward for you too.", "آپ کی وجہ سے پڑھی گئی ہر نماز کا اجر آپ کو بھی ملے گا۔"),
                    Modifier.fillMaxWidth().padding(top = 10.dp), align = TextAlign.Center,
                )
            }
            if (BuildConfig.DEBUG) item { TestModeEntry() }
            item {
                MutedText(
                    "Ramadan Rise ${BuildConfig.VERSION_NAME}",
                    Modifier.fillMaxWidth().padding(top = 24.dp),
                    align = TextAlign.Center,
                )
            }
        }
        BannerAd()
    }
}

/** A settings row: an icon, the name, its current value, and a chevron, since it opens a page. */
@Composable
private fun IconRow(icon: ImageVector, title: String, value: String?, swatch: Boolean = false, onClick: () -> Unit) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = RiseColors.Dim, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(14.dp))
            Text(title, color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 2)
            if (swatch) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(end = 8.dp)) {
                    listOf(RiseColors.CardHigh, RiseColors.Tap, RiseColors.Progress).forEach { c ->
                        Box(Modifier.size(12.dp).clip(CircleShape).background(c).border(1.dp, RiseColors.Hairline2, CircleShape))
                    }
                }
            }
            if (value != null) {
                Text(value, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, maxLines = 1, modifier = Modifier.widthIn(max = 150.dp))
                Spacer(Modifier.width(6.dp))
            }
            Chevron(color = RiseColors.Muted, size = 18.dp)
        }
        Hairline()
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
    val nav = LocalNav.current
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

    PageFrame(L("Notifications and alarms", "نوٹیفکیشنز اور الارم")) {
        item {
            RowCard {
                LinkRow(L("Alarm check", "الارم چیک"), { nav.push(Page.ALARMS) }, sub = L("Make sure the Sehri alarm rings on this phone", "یقینی بنائیں کہ اس فون پر سحری کا الارم بجے"))
            }
        }
        item {
            Section(
                L("Most reminders in a day", "دن میں زیادہ سے زیادہ یاد دہانیاں"),
                sub = L(
                    "Sehri, Iftar and moon questions always come. Anything you've already done is skipped.",
                    "سحری، افطار اور چاند کے سوال ہمیشہ آئیں گے۔ جو کام ہو چکا اس کی یاد دہانی نہیں آئے گی۔",
                ),
                top = 20.dp,
            ) {
                Choices(AlarmPlanner.DAILY_LIMITS, a.dailyLimit, { if (it == 0) L("No limit", "کوئی حد نہیں") else "$it" }, { v -> set { it.copy(dailyLimit = v) } })
                MutedText(
                    L(
                        "Today: up to ${plan.count}. A Ramadan day: up to ${ramadanDay.count}. Held back by the limit today: ${plan.dropped.size}.",
                        "آج: زیادہ سے زیادہ ${plan.count}۔ رمضان کا ایک دن: زیادہ سے زیادہ ${ramadanDay.count}۔ آج حد کی وجہ سے روکی گئیں: ${plan.dropped.size}۔",
                    ),
                    Modifier.padding(top = 8.dp),
                )
                Link(if (showDay) L("Hide today's schedule", "آج کا شیڈول چھپائیں") else L("See today's schedule", "آج کا شیڈول دیکھیں"), { showDay = !showDay }, chevron = false)
                if (showDay) DaySchedule(plan)
            }
        }
        item {
            Section(L("In the app", "ایپ کے اندر"), top = 20.dp) {
                ToggleRow(
                    L("Sound and vibration for big moments", "بڑے لمحات پر آواز اور وائبریشن"),
                    L("A soft chime when a fast, a full day of prayers or a badge is done. Silent when your phone is on silent.", "روزہ، پانچوں نمازیں یا بیج مکمل ہونے پر ہلکی سی گھنٹی۔ فون خاموش ہو تو آواز نہیں آتی۔"),
                    s.moments, { v -> Repo.updateSettings { it.copy(moments = v) } },
                )
            }
        }
        item {
            Section(L("Ramadan essentials", "رمضان کی بنیادی یاد دہانیاں"), top = 20.dp) {
                ToggleRow(L("Sehri wake-up alarm", "سحری کا الارم"), L("Rings like an alarm clock", "الارم کلاک کی طرح بجے گا"), a.sehriWake, { v -> set { it.copy(sehriWake = v) } })
                if (a.sehriWake) {
                    MutedText(L("Wake me this long before Sehri ends:", "سحری ختم ہونے سے اتنا پہلے جگائیں:"), Modifier.padding(top = 8.dp))
                    Choices(listOf(30, 45, 60, 90), a.sehriWakeMinutes, { L("$it minutes", "$it منٹ") }, { v -> set { it.copy(sehriWakeMinutes = v) } })
                }
                ToggleRow(L("Last call, 10 minutes left", "آخری کال، 10 منٹ باقی"), null, a.sehriLastCall, { v -> set { it.copy(sehriLastCall = v) } })
                ToggleRow(L("Iftar time", "افطار کا وقت"), L("With a one-tap “I fasted” button", "ایک ٹیپ ”روزہ رکھا“ بٹن کے ساتھ"), a.iftarAlert, { v -> set { it.copy(iftarAlert = v) } })
                ToggleRow(L("Moon-sighting questions", "چاند کے بارے میں سوال"), L("Fix the start or Eid date in one tap", "آغاز یا عید کی تاریخ ایک ٹیپ میں درست"), a.moonPrompts, { v -> set { it.copy(moonPrompts = v) } })
                ToggleRow(L("Sehri and Iftar outside Ramadan", "رمضان کے علاوہ بھی سحری و افطار"), L("For Shawwal, Monday and Thursday fasts", "شوال، پیر اور جمعرات کے روزوں کے لیے"), a.everyDay, { v -> set { it.copy(everyDay = v) } })
            }
        }
        item {
            Section(L("Prayers", "نماز"), top = 20.dp) {
                ToggleRow(
                    L("“Did you pray?” check-ins", "”کیا نماز پڑھی؟“ یاد دہانی"),
                    L("Answer Yes or Not yet from the notification. Not yet reminds you again before the time ends.", "نوٹیفکیشن سے ہی ”جی“ یا ”ابھی نہیں“ کہیں۔ ”ابھی نہیں“ پر وقت ختم ہونے سے پہلے دوبارہ یاد دلائے گی۔"),
                    a.prayerCheckIns, { v -> set { it.copy(prayerCheckIns = v) } },
                )
                if (a.prayerCheckIns) {
                    MutedText(L("Check in after:", "ان کے بعد پوچھیں:"), Modifier.padding(top = 8.dp))
                    Salah.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            pair.forEach { p -> CheckRow(p.label.str(), a.checkIn(p), { on -> set { it.withCheckIn(p, on) } }, Modifier.weight(1f)) }
                            if (pair.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                        }
                    }
                }
                ToggleRow(L("Prayer time alerts", "نماز کے وقت کا الرٹ"), L("A short alert as each prayer begins", "ہر نماز کا وقت شروع ہونے پر مختصر الرٹ"), a.prayerReminders, { v -> set { it.copy(prayerReminders = v) } })
            }
        }
        item {
            Section(L("Ramadan", "رمضان"), top = 20.dp) {
                ToggleRow(L("Live Iftar countdown", "افطار کا لائیو کاؤنٹ ڈاؤن"), L("The last 20 minutes, in your notifications", "آخری 20 منٹ، نوٹیفکیشن میں"), a.iftarCountdown, { v -> set { it.copy(iftarCountdown = v) } })
                ToggleRow(L("Today's reminder and fast check-in", "آج کی یاد دہانی اور روزے کا اندراج"), null, a.motivation, { v -> set { it.copy(motivation = v) } })
                ToggleRow(L("Taraweeh check-in", "تراویح کی یاد دہانی"), null, a.taraweehCheck, { v -> set { it.copy(taraweehCheck = v) } })
                ToggleRow(L("Last ten nights", "آخری عشرہ"), L("Odd nights 21 to 29, for Laylatul Qadr", "شبِ قدر کے لیے طاق راتیں 21 تا 29"), a.lastTenNights, { v -> set { it.copy(lastTenNights = v) } })
            }
        }
        item {
            Section(L("Daily habits", "روزانہ کی عادتیں"), top = 20.dp) {
                ToggleRow(L("Dua of the day", "آج کی دعا"), L("With its virtue and source, at 10 am", "فضیلت اور حوالے کے ساتھ، صبح 10 بجے"), a.duaOfDay, { v -> set { it.copy(duaOfDay = v) } })
                ToggleRow(L("Quran reminder", "تلاوت کی یاد دہانی"), L("Before Asr, skipped once you've read", "عصر سے پہلے، پڑھنے کے بعد نہیں آئے گی"), a.quranReminder, { v -> set { it.copy(quranReminder = v) } })
                ToggleRow(L("Jumu'ah reminder", "جمعہ کی یاد دہانی"), L("Surah al-Kahf and durood on Fridays", "جمعہ کو سورۃ الکہف اور درود"), a.friday, { v -> set { it.copy(friday = v) } })
                ToggleRow(L("Morning and evening adhkar", "صبح و شام کے اذکار"), L("Two a day. Turn on if you want them.", "دن میں دو۔ چاہیں تو آن کریں۔"), a.adhkar, { v -> set { it.copy(adhkar = v) } })
                ToggleRow(L("Before sleep", "سونے سے پہلے"), L("Ayat al-Kursi and Surah al-Mulk", "آیت الکرسی اور سورۃ الملک"), a.bedtime, { v -> set { it.copy(bedtime = v) } })
            }
        }
        item { PermissionsPanel() }
    }
}

@Composable
private fun DaySchedule(plan: DayPlan) {
    val is24 = LocalIs24.current
    Column(Modifier.padding(top = 4.dp, bottom = 8.dp)) {
        if (plan.kept.isEmpty() && plan.dropped.isEmpty()) {
            MutedText(L("Nothing planned today.", "آج کچھ نہیں۔"))
        }
        (plan.kept.map { it to true } + plan.dropped.map { it to false }).sortedBy { it.first.at }.forEach { (p, kept) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(Fmt.time(p.at, is24), color = if (kept) RiseColors.Text else RiseColors.Muted, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(96.dp))
                Text(
                    eventLabel(p.event, p.extra) + if (!kept) L(" · held back", " · روکی گئی") else if (p.event.essential) L(" · always", " · ہمیشہ") else "",
                    color = if (kept) RiseColors.Text else RiseColors.Muted, style = MaterialTheme.typography.bodyLarge,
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
            Column {
                TitleText(L("Name on your certificates", "اسناد پر آپ کا نام"))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    singleLine = true,
                    placeholder = { Text(L("For example, Ayesha Khan", "مثلاً عائشہ خان"), color = RiseColors.Muted) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RiseColors.Tap, unfocusedBorderColor = RiseColors.Hairline2,
                        focusedTextColor = RiseColors.Text, unfocusedTextColor = RiseColors.Text, cursorColor = RiseColors.Tap,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                MutedText(L("Stays on this phone.", "صرف اسی فون پر رہتا ہے۔"), Modifier.padding(top = 6.dp))
                Link(L("Save the name", "نام محفوظ کریں"), { Repo.updateSettings { it.copy(displayName = name.trim()) } }, enabled = name.trim() != s.displayName)
            }
        }
        item {
            Section(L("Your certificates", "آپ کی اسناد"), top = 12.dp) {
                Certificate.entries.forEach { c ->
                    val (done, need) = c.progress(stats, period.length)
                    if (done >= need) {
                        LinkRow(c.title.str(), { nav.open(Page.SHARE, "cert:${c.name}") }, sub = c.requirement.str(), value = L("Earned", "حاصل"))
                    } else {
                        InfoRow(c.title.str(), "$done / $need", sub = c.requirement.str())
                    }
                }
            }
        }
        item {
            MutedText(
                L(
                    "Certificates celebrate your effort. Only Allah knows what is accepted. May He accept it from you.",
                    "اسناد آپ کی کوشش کا جشن ہیں۔ قبولیت کا علم صرف اللہ کو ہے۔ اللہ آپ سے قبول فرمائے۔",
                ),
                Modifier.padding(top = 12.dp),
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
        "spark" -> {
            val phase = PhaseEngine.phase(AppClock.now(zone), s)
            val day = phase.period.dayOf(today)
            // "spark" is the day's own; "spark:r:12" a Ramadan day's, "spark:o:<epoch day>:<1 after Ramadan>" a season one.
            val spark = when (parts.getOrNull(1)) {
                "r" -> com.ramadanrise.app.core.Content.spark(parts.getOrNull(2)?.toIntOrNull() ?: 1)
                "o" -> com.ramadanrise.app.core.Content.offSeasonSpark(parts.getOrNull(2)?.toLongOrNull() ?: today.toEpochDay(), parts.getOrNull(3) == "1")
                else -> sparkFor(phase)
            }
            ShareImage(
                ShareCards.today(ctx, s, phase.period, day, phase.today, spark, android.text.format.DateFormat.is24HourFormat(ctx)),
                "ramadan-rise-reminder",
                Tx("Today's reminder, from Ramadan Rise", "آج کی یاد دہانی، رمضان رائز سے"),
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


@OptIn(ExperimentalLayoutApi::class)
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
    fun send(t: ShareTarget) {
        val img = image ?: return
        val ok = ShareOut.send(ctx, t, img.bitmap, img.name, img.message.get(s.lang))
        if (t == ShareTarget.SAVE) Toast.makeText(ctx, if (ok) saved else failed, Toast.LENGTH_SHORT).show()
        else if (!ok) Toast.makeText(ctx, failed, Toast.LENGTH_SHORT).show()
    }
    @Composable
    fun label(t: ShareTarget): String = when (t) {
        ShareTarget.INSTAGRAM -> L("Instagram story", "انسٹاگرام اسٹوری")
        ShareTarget.WHATSAPP -> "WhatsApp"
        ShareTarget.SAVE -> L("Save to phone", "فون میں محفوظ کریں")
        ShareTarget.MORE -> L("Other apps", "دیگر ایپس")
    }
    val main = targets.firstOrNull()

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        TopBar(L("Share", "شیئر"), onBack = { nav.pop() })
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Margin, vertical = 8.dp), contentAlignment = Alignment.Center) {
            val img = image
            if (img == null) {
                CircularProgressIndicator(color = RiseColors.Progress)
            } else {
                Image(
                    img.bitmap.asImageBitmap(),
                    contentDescription = L("Preview of the image to share", "شیئر کی جانے والی تصویر"),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, RiseColors.Hairline, RoundedCornerShape(10.dp)),
                )
            }
        }
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = Margin),
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        ) {
            targets.drop(1).forEach { t -> Link(label(t), { send(t) }, chevron = false, enabled = image != null) }
        }
        if (main == ShareTarget.INSTAGRAM && BuildConfig.FACEBOOK_APP_ID.isEmpty()) {
            MutedText(
                L("Instagram opens with your image. Choose Story.", "انسٹاگرام آپ کی تصویر کے ساتھ کھلے گا۔ اسٹوری منتخب کریں۔"),
                Modifier.fillMaxWidth().padding(horizontal = Margin),
                align = TextAlign.Center,
            )
        }
        if (main != null) {
            Box(Modifier.fillMaxWidth().padding(start = Margin, end = Margin, top = 12.dp, bottom = 14.dp)) {
                RiseButton(
                    if (main == ShareTarget.INSTAGRAM) L("Share to Instagram story", "انسٹاگرام اسٹوری پر شیئر کریں") else label(main),
                    { send(main) }, enabled = image != null,
                )
            }
        }
    }
}
