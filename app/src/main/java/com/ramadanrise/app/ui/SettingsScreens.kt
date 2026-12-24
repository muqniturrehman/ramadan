package com.ramadanrise.app.ui

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.BuildConfig
import com.ramadanrise.app.ads.Ads
import com.ramadanrise.app.alarm.Notifier
import com.ramadanrise.app.alarm.Reliability
import com.ramadanrise.app.alarm.Scheduler
import com.ramadanrise.app.core.AlarmEvent
import com.ramadanrise.app.core.AppClock
import com.ramadanrise.app.core.Badges
import com.ramadanrise.app.core.CalcMethod
import com.ramadanrise.app.core.Deed
import com.ramadanrise.app.core.Fiqh
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.data.Celebration
import com.ramadanrise.app.data.Groups
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.widget.RiseWidget
import java.time.Instant
import java.time.ZoneId

// The old Settings page, split into four short pages opened from More.

/** City, fiqh, calculation method and small adjustments to match the local mosque. */
@Composable
fun LocationScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    PageFrame(L("Location and timings", "مقام اور اوقات")) {
        item {
            Column {
                Hairline()
                LinkRow(L("City", "شہر"), { nav.push(Page.CITY) }, value = s.city().name.str())
            }
        }
        item {
            Section(L("Fiqh", "فقہ"), sub = L("Sets the time of Asr.", "اس سے عصر کا وقت طے ہوتا ہے۔"), top = 20.dp) {
                Choices(Fiqh.entries.toList(), s.fiqh, { it.label.str() }, { f -> Repo.updateSettings { it.copy(fiqh = f) } })
            }
        }
        item {
            val auto = s.city().method.label
            Section(L("Calculation method", "حساب کا طریقہ"), top = 20.dp) {
                Choices(
                    listOf<CalcMethod?>(null) + CalcMethod.entries, s.methodOverride,
                    { m -> m?.label?.str() ?: L("Automatic: ${auto.en}", "خودکار: ${auto.ur}") },
                    { m -> Repo.updateSettings { it.copy(methodOverride = m) } },
                )
            }
        }
        item {
            Section(L("Match your mosque", "اپنی مسجد سے ملائیں"), sub = L("Move Sehri or Iftar by a few minutes.", "سحری یا افطار کو چند منٹ آگے پیچھے کریں۔"), top = 20.dp) {
                Stepper(L("Sehri", "سحری"), s.sehriAdjust, { v -> Repo.updateSettings { it.copy(sehriAdjust = v) } }, -15..15, display = { signedMin(it) })
                Stepper(L("Iftar", "افطار"), s.iftarAdjust, { v -> Repo.updateSettings { it.copy(iftarAdjust = v) } }, -15..15, display = { signedMin(it) })
            }
        }
        item {
            MutedText(
                L(
                    "Times are worked out on your phone with the open-source Adhan library (MIT). When they differ, follow your local mosque or official announcements.",
                    "اوقات آپ کے فون پر اوپن سورس Adhan لائبریری (MIT) سے نکالے جاتے ہیں۔ فرق ہونے پر اپنی مسجد یا سرکاری اعلان پر عمل کریں۔",
                ),
                Modifier.padding(top = 12.dp),
            )
        }
    }
}

/** This year's Ramadan dates, and corrections after the moon is sighted. */
@Composable
fun DatesScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val lang = LocalLang.current
    val phase = rememberPhase(s)
    val period = phase.period
    val year = period.hijriYear
    PageFrame(L("Ramadan dates", "رمضان کی تاریخیں")) {
        item {
            Column {
                Hairline()
                InfoRow(L("First fast", "پہلا روزہ"), Fmt.date(period.start, lang, "EEE d MMM yyyy"))
                InfoRow(L("Days", "دن"), "${period.length}")
                InfoRow(L("Eid", "عید"), Fmt.date(period.eid, lang, "EEE d MMM"))
            }
        }
        item {
            Section(L("Did the moon change the start?", "کیا چاند سے آغاز بدلا؟"), top = 20.dp) {
                Choices(
                    listOf(-1, 0, 1), s.shiftFor(year),
                    { when (it) { -1 -> L("A day earlier", "ایک دن پہلے"); 0 -> L("As expected", "جیسا متوقع تھا"); else -> L("A day later", "ایک دن بعد") } },
                    { v -> Repo.setMoonCorrection(year, shift = v) },
                )
            }
        }
        item {
            Section(L("Length of the month", "مہینے کے دن"), top = 20.dp) {
                Choices(
                    listOf(0, 29, 30), s.lengthFor(year) ?: 0,
                    { if (it == 0) L("Automatic", "خودکار") else L("$it days", "$it دن") },
                    { v -> if (v == 0) Repo.setMoonCorrection(year, clearLength = true) else Repo.setMoonCorrection(year, length = v) },
                )
            }
        }
        item {
            MutedText(
                L("Always follow your local moon-sighting announcement.", "ہمیشہ اپنے مقامی رویتِ ہلال کے اعلان پر عمل کریں۔"),
                Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
fun LanguageScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    PageFrame(L("Language", "زبان")) {
        item {
            Column {
                Hairline()
                Choices(listOf(Lang.EN, Lang.UR), s.lang, { if (it == Lang.EN) "English" else "اردو" }, { l -> Repo.updateSettings { it.copy(lang = l) } })
            }
        }
        item {
            MutedText(L("Urdu is written in Nastaliq and reads right to left.", "اردو نستعلیق میں لکھی جاتی ہے اور دائیں سے بائیں پڑھی جاتی ہے۔"), Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
fun LookScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    PageFrame(L("Look", "انداز")) {
        item {
            MutedText(L("Three styles from Pakistan's Islamic art. Everything else stays the same.", "پاکستان کے اسلامی فن کے تین انداز۔ باقی سب ویسا ہی رہتا ہے۔"))
        }
        item {
            ThemePicker(s.theme, Modifier.padding(top = 8.dp)) { th ->
                Repo.updateSettings { it.copy(theme = th) }
                RiseWidget.updateAll(ctx)
            }
        }
    }
}

private fun signedMin(v: Int): String = when {
    v > 0 -> "+$v m"
    v < 0 -> "$v m"
    else -> "0"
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

// --------------------------------------------------------------------- goals

/** This Ramadan's numbers next to the goals, the Quran juz counter, and the goals themselves. */
@Composable
fun GoalsScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    val phase = rememberPhase(s)
    val period = phase.period
    val log = logs[period.hijriYear] ?: RamadanLog(period.hijriYear)
    val g = s.goals
    PageFrame(L("Ramadan goals", "رمضان کے اہداف")) {
        item {
            Column {
                Hairline()
                Stepper(L("Quran juz read", "پڑھے گئے پارے"), log.quranJuz, { v ->
                    val before = Repo.stats(period.hijriYear)
                    val after = Repo.updateLog(period.hijriYear) { it.copy(quranJuz = v) }
                    val fresh = Badges.newlyEarned(before, Repo.stats(period.hijriYear))
                    if (v > log.quranJuz && (fresh.isNotEmpty() || after.quranJuz == 30)) {
                        nav.celebrate(
                            Celebration(
                                "📖", Tx("Quran milestone", "قرآن کا سنگِ میل"),
                                if (after.quranJuz == 30) Tx("All 30 juz, a complete khatm. Your certificate is ready in Journey.", "تمام 30 پارے، مکمل ختم۔ آپ کی سند سفر میں تیار ہے۔")
                                else Tx("${after.quranJuz} juz read. Keep the Quran close.", "${after.quranJuz} پارے مکمل۔ قرآن سے جڑے رہیں۔"),
                                fresh, big = after.quranJuz == 30,
                            ),
                        )
                    }
                }, 0..(g.quranJuzTarget.coerceAtLeast(30) * 3))
                InfoRow(L("Fasts", "روزے"), L("${log.fastedCount} of ${g.fasts}", "${g.fasts} میں سے ${log.fastedCount}"))
                InfoRow(L("Taraweeh", "تراویح"), L("${log.deedCount(Deed.TARAWEEH)} of ${g.taraweeh}", "${g.taraweeh} میں سے ${log.deedCount(Deed.TARAWEEH)}"))
                InfoRow(L("Charity days", "صدقے کے دن"), L("${log.deedCount(Deed.CHARITY)} of ${g.charityDays}", "${g.charityDays} میں سے ${log.deedCount(Deed.CHARITY)}"))
            }
        }
        item {
            Section(
                L("Your goals", "آپ کے اہداف"),
                sub = L("Ambitious but realistic. Change them any time.", "بلند مگر قابلِ عمل۔ کبھی بھی بدل سکتے ہیں۔"),
                top = 20.dp,
            ) {
                GoalsEditor()
            }
        }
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

    PageFrame(
        L("Alarm check", "الارم چیک"),
        action = L("Ring a test alarm in 1 minute", "1 منٹ میں ٹیسٹ الارم") to {
            Scheduler.scheduleOneOff(ctx, AlarmEvent.TEST, System.currentTimeMillis() + 60_000L)
            Repo.setFlag("prep_alarm")
            Toast.makeText(ctx, if (lang == Lang.UR) "فون لاک کریں — ایک منٹ میں الارم بجے گا" else "Lock your phone. The alarm rings in 1 minute.", Toast.LENGTH_LONG).show()
        },
    ) {
        item {
            Column {
                MutedText(L("Next Sehri alarm", "اگلا سحری الارم"))
                TitleText(
                    when {
                        !s.alarms.sehriWake -> L("The Sehri alarm is off", "سحری الارم بند ہے")
                        next > 0 -> {
                            val t = Instant.ofEpochMilli(next).atZone(zone)
                            "${Fmt.date(t.toLocalDate(), lang)} · ${Fmt.time(t, is24)}"
                        }
                        else -> L("Set by itself 2 days before Ramadan", "رمضان سے 2 دن پہلے خود لگ جائے گا")
                    },
                )
                if (!s.alarms.sehriWake) {
                    Link(L("Turn on the Sehri alarm", "سحری الارم آن کریں"), { Repo.updateSettings { it.copy(alarms = it.alarms.copy(sehriWake = true)) } })
                }
                MutedText(
                    L("Test it tonight, not on the first day. Tap the button below, lock your phone and wait a minute. If it rings, you're ready.", "پہلے روزے سے پہلے آج ہی ٹیسٹ کریں۔ نیچے کا بٹن دبائیں، فون لاک کریں اور ایک منٹ انتظار کریں۔ الارم بجا تو آپ تیار ہیں۔"),
                    Modifier.padding(top = 12.dp),
                )
            }
        }
        item { PermissionsPanel() }
        if (!channelOk) {
            item {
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
        item {
            Block(L("Extra safety: a backup alarm", "اضافی حفاظت: بیک اپ الارم"), top = 12.dp) {
                MutedText(
                    L(
                        "Adds a daily alarm to your phone's Clock app at the earliest wake-up time of the month, so it is never late. Delete it after Ramadan.",
                        "آپ کے فون کی کلاک ایپ میں مہینے کے سب سے پہلے وقت پر روزانہ الارم لگاتا ہے تاکہ کبھی دیر نہ ہو۔ رمضان کے بعد حذف کر دیں۔",
                    ),
                )
                Link(L("Add a backup alarm to Clock", "کلاک میں بیک اپ الارم لگائیں"), {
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
                })
            }
        }
    }
}

// -------------------------------------------------------------------- privacy

@Composable
fun PrivacyScreen() {
    val ctx = LocalContext.current
    PageFrame(L("Privacy", "پرائیویسی")) {
        if (Ads.privacyOptionsRequired(ctx)) {
            item {
                Column {
                    Hairline()
                    LinkRow(L("Ad privacy choices", "اشتہارات کی پرائیویسی"), { (ctx as? Activity)?.let { Ads.showPrivacyOptions(it) } })
                }
            }
        }
        item {
            Column {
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
                    color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        if (Groups.available) item {
            Block(L("Groups (optional)", "گروپس (اختیاری)"), top = 12.dp) {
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
                    color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        item {
            Block(L("Fonts", "فونٹس"), top = 12.dp) {
                Text(
                    L(
                        "Marcellus (Astigmatic), Alegreya Sans, Amiri and Gulzar (by their project authors) are used unmodified under the SIL Open Font License 1.1. Markazi Text, Reem Kufi and Readex Pro (by their project authors) are used under the same licence in modified form: cut down to the letters and weights the app needs. The licence texts are included in the app.",
                        "Marcellus، Alegreya Sans، Amiri اور Gulzar فونٹس بغیر تبدیلی کے SIL Open Font License 1.1 کے تحت استعمال کیے گئے ہیں۔ Markazi Text، Reem Kufi اور Readex Pro اسی لائسنس کے تحت ترمیم شدہ صورت میں ہیں: صرف وہ حروف اور وزن رکھے گئے جو ایپ کو چاہییں۔ لائسنس کی عبارت ایپ میں شامل ہے۔",
                    ),
                    color = RiseColors.Muted, style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}
