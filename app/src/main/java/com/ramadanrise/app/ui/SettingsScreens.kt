package com.ramadanrise.app.ui

import com.ramadanrise.app.widget.RiseWidget
import com.ramadanrise.app.core.AppClock
import android.app.Activity
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.BuildConfig
import com.ramadanrise.app.ads.Ads
import com.ramadanrise.app.alarm.Notifier
import com.ramadanrise.app.alarm.Reliability
import com.ramadanrise.app.alarm.Scheduler
import com.ramadanrise.app.core.AlarmEvent
import com.ramadanrise.app.core.CalcMethod
import com.ramadanrise.app.core.Fiqh
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.data.Groups
import com.ramadanrise.app.data.Repo
import java.time.Instant
import java.time.ZoneId
import androidx.core.net.toUri
import com.ramadanrise.app.share.ShareCards

@Composable
fun SettingsScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val phase = rememberPhase(s)
    val period = phase.period
    val year = period.hijriYear
    var methodDialog by remember { mutableStateOf(false) }

    PageFrame(L("Settings", "سیٹنگز")) {
        item {
            RiseCard {
                Text(L("Language", "زبان"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Choices(listOf(Lang.EN, Lang.UR), s.lang, { if (it == Lang.EN) "English" else "اردو" }, { l -> Repo.updateSettings { it.copy(lang = l) } })
            }
        }
        item {
            RiseCard {
                Text(L("Look", "انداز"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                Text(
                    L("Three styles from Pakistan's Islamic art. Everything else stays the same.", "پاکستان کے اسلامی فن کے تین انداز۔ باقی سب ویسا ہی رہتا ہے۔"),
                    color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
                )
                ThemePicker(s.theme) { th ->
                    Repo.updateSettings { it.copy(theme = th) }
                    RiseWidget.updateAll(ctx)
                }
            }
        }
        item {
            RiseCard {
                Text(L("Location & timings", "مقام اور اوقات"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                SettingRow(L("City", "شہر"), s.city().name.str()) { nav.push(Page.CITY) }
                HorizontalDivider(color = RiseColors.Stroke)
                Text(L("Fiqh", "فقہ"), color = RiseColors.Text, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                Choices(Fiqh.entries.toList(), s.fiqh, { it.label.str() }, { f -> Repo.updateSettings { it.copy(fiqh = f) } })
                Spacer(Modifier.height(6.dp))
                SettingRow(
                    L("Calculation method", "حساب کا طریقہ"),
                    (s.methodOverride?.label ?: s.city().method.label).str() + if (s.methodOverride == null) L(" (auto)", " (خودکار)") else "",
                ) { methodDialog = true }
                HorizontalDivider(color = RiseColors.Stroke)
                Stepper(L("Sehri adjustment", "سحری میں تبدیلی"), s.sehriAdjust, { v -> Repo.updateSettings { it.copy(sehriAdjust = v) } }, -15..15, display = { signedMin(it) })
                Stepper(L("Iftar adjustment", "افطار میں تبدیلی"), s.iftarAdjust, { v -> Repo.updateSettings { it.copy(iftarAdjust = v) } }, -15..15, display = { signedMin(it) })
                Text(
                    L("Use these to match your local mosque's timetable.", "انہیں اپنی مقامی مسجد کے نظام الاوقات سے ملانے کے لیے استعمال کریں۔"),
                    color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        item {
            RiseCard {
                Text(L("Ramadan $year dates", "رمضان $year کی تاریخیں"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                Text(
                    L(
                        "First fast: ${Fmt.date(period.start, lang, "EEE d MMM yyyy")} · ${period.length} days · Eid ${Fmt.date(period.eid, lang, "EEE d MMM")}",
                        "پہلا روزہ: ${Fmt.date(period.start, lang, "EEE d MMM yyyy")} · ${period.length} دن · عید ${Fmt.date(period.eid, lang, "EEE d MMM")}",
                    ),
                    color = RiseColors.Text,
                )
                Text(L("Moon sighting changed the dates? Correct them here:", "رویتِ ہلال سے تاریخ بدلی؟ یہاں درست کریں:"), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
                Choices(
                    listOf(-1, 0, 1), s.shiftFor(year),
                    { when (it) { -1 -> L("Day earlier", "ایک دن پہلے"); 0 -> L("Expected", "متوقع"); else -> L("Day later", "ایک دن بعد") } },
                    { v -> Repo.setMoonCorrection(year, shift = v) },
                )
                Text(L("Length of the month:", "مہینے کے دن:"), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                Choices(
                    listOf(0, 29, 30), s.lengthFor(year) ?: 0,
                    { if (it == 0) L("Auto", "خودکار") else L("$it days", "$it دن") },
                    { v -> if (v == 0) Repo.setMoonCorrection(year, clearLength = true) else Repo.setMoonCorrection(year, length = v) },
                )
            }
        }
        item {
            RiseCard {
                Text(L("Reminders", "یاد دہانیاں"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                SettingRow(
                    L("🔔 Notifications & reminders", "🔔 نوٹیفکیشنز اور یاد دہانیاں"),
                    if (s.alarms.dailyLimit > 0) L("max ${s.alarms.dailyLimit}/day", "روزانہ ${s.alarms.dailyLimit}") else L("no limit", "کوئی حد نہیں"),
                ) { nav.push(Page.NOTIFICATIONS) }
                HorizontalDivider(color = RiseColors.Stroke)
                SettingRow(L("⏰ Alarm check", "⏰ الارم چیک"), "") { nav.push(Page.ALARMS) }
            }
        }
        item {
            RiseCard {
                SettingRow(L("🎯 My goals", "🎯 میرے اہداف"), "") { nav.push(Page.GOALS) }
                HorizontalDivider(color = RiseColors.Stroke)
                SettingRow(L("🔒 Privacy policy", "🔒 پرائیویسی پالیسی"), "") { nav.push(Page.PRIVACY) }
                if (Ads.privacyOptionsRequired(ctx)) {
                    HorizontalDivider(color = RiseColors.Stroke)
                    SettingRow(L("Ad privacy choices", "اشتہارات کی پرائیویسی"), "") { (ctx as? Activity)?.let { Ads.showPrivacyOptions(it) } }
                }
                HorizontalDivider(color = RiseColors.Stroke)
                SettingRow(L("⭐ Rate Ramadan Rise", "⭐ رمضان رائز کو ریٹ کریں"), "") {
                    runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, "market://details?id=${ShareCards.STORE_ID}".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
        }
        item {
            Text(
                L(
                    "Ramadan Rise ${BuildConfig.VERSION_NAME} · Times calculated on your phone with the open-source Adhan library (MIT). Always follow your local mosque or official announcements when they differ.",
                    "رمضان رائز ${BuildConfig.VERSION_NAME} · اوقات آپ کے فون پر اوپن سورس Adhan لائبریری (MIT) سے نکالے جاتے ہیں۔ فرق ہونے پر اپنی مسجد یا سرکاری اعلان پر عمل کریں۔",
                ),
                color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
            )
        }
    }

    if (methodDialog) {
        AlertDialog(
            onDismissRequest = { methodDialog = false },
            containerColor = RiseColors.CardHigh,
            title = { Text(L("Calculation method", "حساب کا طریقہ"), color = RiseColors.Text) },
            text = {
                LazyColumn {
                    item {
                        MethodRow(L("Auto: ${s.city().method.label.en}", "خودکار: ${s.city().method.label.ur}"), s.methodOverride == null) {
                            Repo.updateSettings { it.copy(methodOverride = null) }; methodDialog = false
                        }
                    }
                    items(CalcMethod.entries) { m ->
                        MethodRow(m.label.str(), s.methodOverride == m) {
                            Repo.updateSettings { it.copy(methodOverride = m) }; methodDialog = false
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { methodDialog = false }) { Text(L("Close", "بند کریں"), color = RiseColors.Gold) } },
        )
    }
}

private fun signedMin(v: Int): String = when {
    v > 0 -> "+$v m"
    v < 0 -> "$v m"
    else -> "0"
}

@Composable
private fun MethodRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(2.dp)).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (selected) RiseColors.Gold else RiseColors.Text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        if (selected) Icon(RiseIcons.Check, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun SettingRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val (icon, label) = splitEmoji(title)
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
        }
        // Title above, value below (Android settings style), so long values never squeeze the title.
        Column(Modifier.weight(1f)) {
            Text(label, color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
            if (value.isNotEmpty()) Text(value, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
        }
        Icon(RiseIcons.Forward, contentDescription = null, tint = RiseColors.Muted, modifier = Modifier.size(18.dp))
    }
}

// ------------------------------------------------------------------ pickers

@Composable
fun CityPickerScreen(onDone: () -> Unit) {
    val nav = LocalNav.current
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        TopBar(L("Choose city", "شہر منتخب کریں"), onBack = { nav.pop() })
        CityList(Modifier.weight(1f), onPicked = onDone)
    }
}

@Composable
fun GoalsScreen() {
    PageFrame(L("My goals", "میرے اہداف")) {
        item {
            Text(
                L("Ambitious but realistic goals keep you going all month. You can change them anytime.", "بلند مگر قابلِ عمل اہداف پورا مہینہ حوصلہ دیتے ہیں۔ انہیں کبھی بھی بدل سکتے ہیں۔"),
                color = RiseColors.Dim,
            )
        }
        item { GoalsEditor() }
    }
}

// --------------------------------------------------------------- alarm check

@Composable
fun AlarmCheckScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val is24 = LocalIs24.current
    val tick = rememberResumeTick()
    val next = remember(tick, s) { Scheduler.nextSehriAlarm() }
    val channelOk = remember(tick) { Reliability.alarmChannelOn(ctx) }
    val zone = ZoneId.of(s.timeConfig().city.zone)

    PageFrame(L("Alarm check", "الارم چیک")) {
        item {
            RiseCard(tone = Tone.Niche) {
                Text(L("Next Sehri alarm", "اگلا سحری الارم"), color = RiseColors.Dim)
                Text(
                    when {
                        !s.alarms.sehriWake -> L("Sehri alarm is off", "سحری الارم بند ہے")
                        next > 0 -> {
                            val t = Instant.ofEpochMilli(next).atZone(zone)
                            "${Fmt.date(t.toLocalDate(), lang)} · ${Fmt.time(t, is24)}"
                        }
                        else -> L("Set automatically 2 days before Ramadan", "رمضان سے 2 دن پہلے خودبخود لگ جائے گا")
                    },
                    color = RiseColors.Text, style = MaterialTheme.typography.headlineSmall,
                )
                if (!s.alarms.sehriWake) {
                    Spacer(Modifier.height(8.dp))
                    GoldButton(L("Turn on Sehri alarm", "سحری الارم آن کریں"), { Repo.updateSettings { it.copy(alarms = it.alarms.copy(sehriWake = true)) } })
                }
            }
        }
        item { PermissionsPanel() }
        if (!channelOk) {
            item {
                RiseCard {
                    PermissionRow(L("Alarm sound", "الارم کی آواز"), L("The Sehri alarm channel is muted", "سحری الارم کا چینل خاموش ہے"), false) {
                        runCatching {
                            ctx.startActivity(
                                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                                    .putExtra(Settings.EXTRA_CHANNEL_ID, Notifier.CH_ALARM),
                            )
                        }
                    }
                }
            }
        }
        item {
            RiseCard {
                Text(L("Test it tonight, not on day 1", "پہلے روزے سے پہلے آج ہی ٹیسٹ کریں"), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                Text(
                    L("Tap below, lock your phone and wait one minute. If it rings, you're ready.", "نیچے دبائیں، فون لاک کریں اور ایک منٹ انتظار کریں۔ اگر الارم بجا تو آپ تیار ہیں۔"),
                    color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(10.dp))
                GoldButton(
                    L("Ring a test alarm in 1 minute", "1 منٹ میں ٹیسٹ الارم"),
                    {
                        Scheduler.scheduleOneOff(ctx, AlarmEvent.TEST, System.currentTimeMillis() + 60_000L)
                        Repo.setFlag("prep_alarm")
                        Toast.makeText(ctx, if (lang == Lang.UR) "فون لاک کریں — ایک منٹ میں الارم بجے گا" else "Lock your phone — the alarm rings in 1 minute", Toast.LENGTH_LONG).show()
                    },
                    Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            RiseCard {
                Text(L("Extra safety: backup alarm", "اضافی حفاظت: بیک اپ الارم"), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                Text(
                    L(
                        "Adds a daily alarm to your phone's Clock app at the earliest wake-up time of the month, so it is never late. Delete it after Ramadan.",
                        "آپ کے فون کی کلاک ایپ میں مہینے کے سب سے پہلے وقت پر روزانہ الارم لگاتا ہے تاکہ کبھی دیر نہ ہو۔ رمضان کے بعد حذف کر دیں۔",
                    ),
                    color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(10.dp))
                GhostButton(
                    L("Add backup alarm to Clock", "کلاک میں بیک اپ الارم لگائیں"),
                    {
                        val cfg = s.timeConfig()
                        val today = AppClock.today(zone)
                        val period = RamadanCalendar.relevant(today, s)
                        val from = maxOf(today, period.start)
                        val days = (0 until period.length).map { period.start.plusDays(it.toLong()) }.filter { !it.isBefore(from) }
                            .ifEmpty { listOf(today.plusDays(1)) }
                        val earliest = days
                            .map { TimesEngine.dayTimes(cfg, it).sehriEnd.minusMinutes(s.alarms.sehriWakeMinutes.toLong()).toLocalTime() }
                            .min()
                        val ok = Reliability.addClockBackup(ctx, earliest.hour, earliest.minute, if (lang == Lang.UR) "سحری — رمضان رائز" else "Sehri — Ramadan Rise")
                        if (!ok) Toast.makeText(ctx, if (lang == Lang.UR) "کلاک ایپ نہیں ملی" else "No clock app found", Toast.LENGTH_SHORT).show()
                    },
                    Modifier.fillMaxWidth(), RiseColors.Gold,
                )
            }
        }
    }
}

// -------------------------------------------------------------------- privacy

@Composable
fun PrivacyScreen() {
    PageFrame(L("Privacy policy", "پرائیویسی پالیسی")) {
        item {
            RiseCard {
                Text(
                    L(
                        """Ramadan Rise keeps your data on your phone, unless you choose to join a group.

• Your city, settings, goals and your prayer and fasting log are stored only on this device (and in your own Google backup if you have it on). There is no sign-up and no account.
• Location: if you tap "Use my location", your approximate location is used on the phone to pick the nearest city. It is never sent to us.
• Ads: the app shows ads from Google AdMob. AdMob may collect device identifiers (advertising ID), approximate location from your IP address and usage data to show and measure ads. In the UK/EEA you are asked for consent and can change it in Settings › Ad privacy choices. See Google's policy: policies.google.com/technologies/ads
• Notifications and alarms are created on the phone; nothing is sent anywhere.
• The app is not directed at children under 13.

Contact: see the developer email on the Google Play listing.""",
                        """رمضان رائز آپ کا ڈیٹا آپ کے فون پر ہی رکھتی ہے، سوائے اس کے کہ آپ خود کسی گروپ میں شامل ہوں۔

• آپ کا شہر، سیٹنگز، اہداف اور نماز و روزوں کا ریکارڈ صرف اسی فون پر (اور اگر آن ہو تو آپ کے اپنے گوگل بیک اپ میں) محفوظ ہوتا ہے۔ نہ سائن اپ ہے نہ اکاؤنٹ۔
• لوکیشن: "میری لوکیشن استعمال کریں" دبانے پر آپ کی اندازاً لوکیشن فون پر ہی قریب ترین شہر چننے کے لیے استعمال ہوتی ہے۔ یہ کبھی ہمیں نہیں بھیجی جاتی۔
• اشتہارات: ایپ میں گوگل ایڈموب کے اشتہار ہیں۔ ایڈموب اشتہار دکھانے اور ناپنے کے لیے ڈیوائس شناخت (ایڈورٹائزنگ آئی ڈی)، آئی پی سے اندازاً لوکیشن اور استعمال کا ڈیٹا جمع کر سکتا ہے۔ برطانیہ/یورپ میں آپ سے اجازت لی جاتی ہے۔
• نوٹیفکیشن اور الارم فون پر ہی بنتے ہیں؛ کچھ کہیں نہیں بھیجا جاتا۔
• یہ ایپ 13 سال سے کم عمر بچوں کے لیے نہیں ہے۔

رابطہ: گوگل پلے صفحے پر دی گئی ڈویلپر ای میل۔""",
                    ),
                    color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (Groups.available) item {
            RiseCard {
                Eyebrow(L("Groups (optional)", "گروپس (اختیاری)"))
                Spacer(Modifier.height(6.dp))
                Text(
                    L(
                        """Only if you start or join a group, the app signs in anonymously with Google Firebase (no email, phone number or password) and stores, in each group you're in: the name you chose, your points, your prayer streak, the number of fasts kept and a random user ID. Only members of that group can see it.

It never includes which days you missed or were excused, your prayer times, your city or your location.

If you report a member, their name, the reason you picked and your random user ID are kept so the report can be reviewed. Firebase may also see your IP address when the app connects, which Google uses for security. Group data is kept until you leave, the group is deleted, or you delete your group data. Firebase is run by Google: firebase.google.com/support/privacy

Deleting your group data: open Groups › Delete my group data. This removes you from every group, deletes the groups you started, and deletes your anonymous ID (if Firebase refuses, the app signs out of it, and nothing about you stays linked to it). You can also ask by email (the developer email on the Google Play listing) with your group code and the name you used; we delete it within 30 days.""",
                        """صرف اگر آپ کوئی گروپ بنائیں یا اس میں شامل ہوں، تو ایپ گوگل فائربیس کے ذریعے گمنام سائن ان کرتی ہے (نہ ای میل، نہ فون نمبر، نہ پاس ورڈ) اور آپ کے ہر گروپ میں یہ محفوظ کرتی ہے: آپ کا چنا ہوا نام، پوائنٹس، نماز کا تسلسل، رکھے گئے روزوں کی تعداد اور ایک بے ترتیب یوزر آئی ڈی۔ اسے صرف اسی گروپ کے ممبران دیکھ سکتے ہیں۔

اس میں کبھی یہ شامل نہیں ہوتا کہ کون سے دن چھوٹے یا عذر کے تھے، نہ نماز کے اوقات، نہ آپ کا شہر یا لوکیشن۔

اگر آپ کسی ممبر کو رپورٹ کریں تو ان کا نام، آپ کی چنی ہوئی وجہ اور آپ کی بے ترتیب یوزر آئی ڈی جائزے کے لیے رکھی جاتی ہے۔ کنیکٹ ہوتے وقت فائربیس آپ کا آئی پی ایڈریس بھی دیکھ سکتا ہے، جسے گوگل حفاظت کے لیے استعمال کرتا ہے۔ گروپ کا ڈیٹا تب تک رہتا ہے جب تک آپ گروپ نہ چھوڑیں، گروپ حذف نہ ہو، یا آپ اپنا گروپ ڈیٹا حذف نہ کریں۔ فائربیس گوگل چلاتا ہے: firebase.google.com/support/privacy

گروپ ڈیٹا حذف کرنا: گروپس › میرا گروپ ڈیٹا حذف کریں کھولیں۔ اس سے آپ ہر گروپ سے نکل جائیں گے، آپ کے بنائے گروپ حذف ہو جائیں گے، اور آپ کی گمنام آئی ڈی حذف ہو جائے گی (اگر فائربیس اجازت نہ دے تو ایپ اس سے سائن آؤٹ ہو جاتی ہے، اور آپ کی کوئی معلومات اس سے منسلک نہیں رہتی)۔ آپ گوگل پلے صفحے پر دی گئی ڈویلپر ای میل پر اپنے گروپ کوڈ اور نام کے ساتھ بھی کہہ سکتے ہیں؛ ہم 30 دن میں حذف کر دیتے ہیں۔""",
                    ),
                    color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        item {
            RiseCard {
                Eyebrow(L("Fonts", "فونٹس"))
                Spacer(Modifier.height(6.dp))
                Text(
                    L(
                        "Marcellus (Astigmatic), Alegreya Sans, Amiri and Gulzar (by their project authors) are used unmodified under the SIL Open Font License 1.1. Markazi Text, Reem Kufi and Readex Pro (by their project authors) are used under the same licence in modified form: cut down to the letters and weights the app needs. The licence texts are included in the app.",
                        "Marcellus، Alegreya Sans، Amiri اور Gulzar فونٹس بغیر تبدیلی کے SIL Open Font License 1.1 کے تحت استعمال کیے گئے ہیں۔ Markazi Text، Reem Kufi اور Readex Pro اسی لائسنس کے تحت ترمیم شدہ صورت میں ہیں: صرف وہ حروف اور وزن رکھے گئے جو ایپ کو چاہییں۔ لائسنس کی عبارت ایپ میں شامل ہے۔",
                    ),
                    color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
