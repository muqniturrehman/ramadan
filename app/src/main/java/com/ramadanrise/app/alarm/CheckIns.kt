package com.ramadanrise.app.alarm

import com.ramadanrise.app.core.AppClock
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import com.ramadanrise.app.MainActivity
import com.ramadanrise.app.core.AlarmEvent
import com.ramadanrise.app.core.AlarmPlanner
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.Deed
import com.ramadanrise.app.core.Duas
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Habit
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.PrayerMark
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.data.Celebration
import com.ramadanrise.app.data.Repo
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

/**
 * Reminders you can answer without opening the app: "Did you pray Dhuhr?" (Yes / Not yet),
 * the dua of the day, Quran, Taraweeh, the last ten nights, Friday and adhkar.
 * Answers go to [ActionReceiver], which logs them and replaces the reminder with a quiet thank-you.
 */
object CheckIns {
    const val EXTRA_SALAH = "salah"
    const val EXTRA_DATE = "date"
    const val EXTRA_ATTEMPT = "attempt"
    const val EXTRA_MARK = "pmark"
    const val EXTRA_DEED = "deed"
    const val EXTRA_HABIT = "habit"
    const val EXTRA_DUA = "dua"
    const val EXTRA_OPEN = "open"

    private fun tx(lang: Lang, en: String, ur: String) = if (lang == Lang.UR) ur else en

    /** A short virtue for each prayer's check-in. */
    fun virtue(s: Salah): Tx = when (s) {
        Salah.FAJR -> Tx(
            "“Whoever prays Fajr in congregation, it is as if he prayed the whole night.” — Sahih Muslim 656",
            "”جس نے فجر باجماعت پڑھی گویا اس نے پوری رات قیام کیا۔“ — صحیح مسلم 656",
        )
        Salah.DHUHR, Salah.MAGHRIB -> Tx(
            "“The most beloved deed to Allah is prayer at its proper time.” — Sahih al-Bukhari 527",
            "”اللہ کو سب سے محبوب عمل وقت پر نماز پڑھنا ہے۔“ — صحیح بخاری 527",
        )
        Salah.ASR -> Tx(
            "“Whoever prays the two cool prayers (Fajr and Asr) will enter Paradise.” — Sahih al-Bukhari 574",
            "”جو دو ٹھنڈی نمازیں (فجر اور عصر) پڑھے وہ جنت میں داخل ہوگا۔“ — صحیح بخاری 574",
        )
        Salah.ISHA -> Tx(
            "“Whoever prays Isha in congregation, it is as if he prayed half the night.” — Sahih Muslim 656",
            "”جس نے عشاء باجماعت پڑھی گویا اس نے آدھی رات قیام کیا۔“ — صحیح مسلم 656",
        )
    }

    /** Opens the app on a screen: "PRAYERS", "TASBEEH", "DUA:<id>"... */
    fun openIntent(ctx: Context, code: Int, target: String): PendingIntent = PendingIntent.getActivity(
        ctx, 3000 + code,
        Intent(ctx, MainActivity::class.java)
            .putExtra(EXTRA_OPEN, target)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun webIntent(ctx: Context, code: Int, url: String): PendingIntent = PendingIntent.getActivity(
        ctx, 3500 + code,
        Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun prayerAction(ctx: Context, act: String, salah: Salah, date: LocalDate, attempt: Int, mark: PrayerMark? = null) =
        Notifier.action(ctx, 2000 + salah.ordinal * 10 + (if (act == ActionReceiver.PRAYED) 1 else 2) + (mark?.ordinal ?: 0) * 100, act) {
            it.putExtra(EXTRA_SALAH, salah.name)
                .putExtra(EXTRA_DATE, date.toEpochDay())
                .putExtra(EXTRA_ATTEMPT, attempt)
                .putExtra(EXTRA_MARK, (mark ?: PrayerMark.PRAYED).name)
        }

    private fun deedAction(ctx: Context, code: Int, year: Int, day: Int, deed: Deed, notif: Int) =
        Notifier.action(ctx, 2400 + code, ActionReceiver.DEED) {
            it.putExtra(Scheduler.EXTRA_YEAR, year)
                .putExtra(Scheduler.EXTRA_DAY, day)
                .putExtra(EXTRA_DEED, deed.name)
                .putExtra(ActionReceiver.EXTRA_NOTIF, notif)
        }

    private fun habitAction(ctx: Context, habit: Habit, date: LocalDate, notif: Int) =
        Notifier.action(ctx, 2500 + habit.ordinal, ActionReceiver.HABIT) {
            it.putExtra(EXTRA_HABIT, habit.name)
                .putExtra(EXTRA_DATE, date.toEpochDay())
                .putExtra(ActionReceiver.EXTRA_NOTIF, notif)
        }

    private fun dismissAction(ctx: Context, code: Int, notif: Int) =
        Notifier.action(ctx, 2600 + code, ActionReceiver.DISMISS) { it.putExtra(ActionReceiver.EXTRA_NOTIF, notif) }

    fun post(ctx: Context, event: AlarmEvent, year: Int, day: Int, extra: String, s: AppSettings, now: ZonedDateTime, is24: Boolean) {
        val lang = s.lang
        fun t(en: String, ur: String) = tx(lang, en, ur)
        val today = now.toLocalDate()
        val cfg = s.timeConfig()
        val times = TimesEngine.dayTimes(cfg, today)

        when (event) {
            AlarmEvent.PRAYER_CHECK, AlarmEvent.PRAYER_NUDGE -> {
                val parts = extra.split('|')
                val salah = Salah.named(parts.getOrNull(0)) ?: return
                val attempt = if (event == AlarmEvent.PRAYER_NUDGE) parts.getOrNull(1)?.toIntOrNull() ?: 1 else 0
                val date = parts.getOrNull(2)?.toLongOrNull()?.let { LocalDate.ofEpochDay(it) } ?: today
                if (Repo.book.value.mark(date, salah) != PrayerMark.NONE) return
                val t0 = TimesEngine.dayTimes(cfg, date)
                val ends = AlarmPlanner.prayerEnds(salah, t0)
                if (!now.isBefore(ends)) return
                val name = salah.label.get(lang)
                val left = ChronoUnit.MINUTES.between(now, ends)
                val leftText = if (left >= 60) t("${left / 60}h ${left % 60}m", "${left / 60} گھنٹے ${left % 60} منٹ") else t("$left min", "$left منٹ")
                val endTime = Fmt.time(ends, is24)
                val title = if (attempt == 0) t("Did you pray $name? 🕌", "کیا آپ نے $name پڑھ لی؟ 🕌")
                else t("$name is still waiting 🤲", "$name ابھی باقی ہے 🤲")
                val body = if (attempt == 0) {
                    t("$name time ends at $endTime.", "$name کا وقت $endTime پر ختم ہوگا۔") + "\n" + virtue(salah).get(lang)
                } else {
                    t(
                        "Time ends at $endTime ($leftText left). A few minutes now, peace for the rest of the day.",
                        "وقت $endTime پر ختم ہوگا ($leftText باقی)۔ ابھی چند منٹ، اور باقی دن سکون۔",
                    )
                }
                val b = Notifier.base(ctx, Notifier.CH_PRAYER, title, body)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setContentIntent(openIntent(ctx, 10 + salah.ordinal, "PRAYERS"))
                    .setTimeoutAfter(ChronoUnit.MILLIS.between(now, ends).coerceAtLeast(60_000L))
                    .addAction(0, t("✓ Yes, prayed", "✓ جی، پڑھ لی"), prayerAction(ctx, ActionReceiver.PRAYED, salah, date, attempt))
                if (salah != Salah.FAJR || attempt == 0) {
                    b.addAction(0, t("🕌 In jamaat", "🕌 باجماعت"), prayerAction(ctx, ActionReceiver.PRAYED, salah, date, attempt, PrayerMark.JAMAAT))
                }
                b.addAction(
                    0,
                    if (attempt < AlarmPlanner.MAX_NUDGES) t("⏰ Not yet", "⏰ ابھی نہیں") else t("Not today", "آج نہیں"),
                    prayerAction(ctx, ActionReceiver.NOT_YET, salah, date, attempt),
                )
                Notifier.show(ctx, Notifier.prayerId(salah), b.build())
            }

            AlarmEvent.DUA_DAY -> {
                val dua = Duas.byId(extra) ?: Duas.ofTheDay(today)
                val body = buildString {
                    append(dua.arabic).append("\n\n").append(dua.meaning.get(lang))
                    dua.virtue?.let { append("\n\n✨ ").append(it.get(lang)) }
                    append("\n— ").append(dua.source.get(lang))
                }
                val notif = Notifier.id(event)
                val recite = Notifier.action(ctx, 2300, ActionReceiver.DUA_RECITED) {
                    it.putExtra(EXTRA_DUA, dua.id).putExtra(EXTRA_DATE, today.toEpochDay()).putExtra(ActionReceiver.EXTRA_NOTIF, notif)
                }
                Notifier.show(
                    ctx, notif,
                    Notifier.base(ctx, Notifier.CH_DUA, t("Dua of the day 🤲 · ", "آج کی دعا 🤲 · ") + dua.title.get(lang), body)
                        .setContentIntent(openIntent(ctx, 30, "DUA:${dua.id}"))
                        .addAction(0, t("✓ I recited it", "✓ میں نے پڑھ لی"), recite)
                        .addAction(0, t("Open", "کھولیں"), openIntent(ctx, 31, "DUA:${dua.id}"))
                        .build(),
                )
            }

            AlarmEvent.QURAN_DAY, AlarmEvent.LATER -> {
                val r = Repo.ramadanDayOf(today)
                val notif = Notifier.id(AlarmEvent.QURAN_DAY)
                if (r != null && Repo.log(r.first).deed(Deed.QURAN, r.second)) return
                if (r == null && Repo.book.value.has(today, Habit.QURAN)) return
                val body = if (r != null) {
                    val (y, d) = r
                    val log = Repo.log(y)
                    val period = RamadanCalendar.relevant(today, s)
                    val left = (s.goals.quranJuzTarget - log.quranJuz).coerceAtLeast(0)
                    val daysLeft = (period.length - d + 1).coerceAtLeast(1)
                    val perDay = ceil(left / daysLeft.toDouble()).toInt()
                    val goal = when {
                        left == 0 -> t("You've reached your Quran goal — every extra page is a gift.", "آپ قرآن کا ہدف پورا کر چکے — ہر اضافی صفحہ تحفہ ہے۔")
                        perDay <= 1 -> t("Today's goal: 1 juz (about 20 pages).", "آج کا ہدف: 1 پارہ (تقریباً 20 صفحات)۔")
                        else -> t("Today's goal: $perDay juz to stay on track.", "آج کا ہدف: $perDay پارے، تاکہ ہدف پورا ہو۔")
                    }
                    goal + "\n" + t(
                        "“Recite the Quran, for it will come on the Day of Resurrection as an intercessor for its companions.” — Sahih Muslim 804",
                        "”قرآن پڑھا کرو، کیونکہ یہ قیامت کے دن اپنے پڑھنے والوں کی سفارش کرے گا۔“ — صحیح مسلم 804",
                    )
                } else {
                    t(
                        "Even a page a day keeps your heart close to the Quran. Each letter brings ten rewards. — Jami at-Tirmidhi 2910",
                        "روزانہ ایک صفحہ بھی دل کو قرآن سے جوڑے رکھتا ہے۔ ہر حرف پر دس نیکیاں۔ — جامع ترمذی 2910",
                    )
                }
                val done = if (r != null) deedAction(ctx, 1, r.first, r.second, Deed.QURAN, notif) else habitAction(ctx, Habit.QURAN, today, notif)
                val b = Notifier.base(ctx, Notifier.CH_DUA, t("Quran time 📖", "تلاوت کا وقت 📖"), body)
                    .addAction(0, t("✓ Read today", "✓ آج پڑھ لیا"), done)
                if (event == AlarmEvent.QURAN_DAY) {
                    b.addAction(0, t("In an hour", "ایک گھنٹے بعد"), Notifier.action(ctx, 2700, ActionReceiver.LATER) { it.putExtra(ActionReceiver.EXTRA_NOTIF, notif) })
                }
                Notifier.show(ctx, notif, b.build())
            }

            AlarmEvent.TARAWEEH_CHECK -> {
                if (year <= 0 || day <= 0 || Repo.log(year).deed(Deed.TARAWEEH, day)) return
                val notif = Notifier.id(event)
                Notifier.show(
                    ctx, notif,
                    Notifier.base(
                        ctx, Notifier.CH_DUA,
                        t("Did you pray Taraweeh tonight? 🌃", "کیا آج تراویح پڑھی؟ 🌃"),
                        t(
                            "“Whoever stands in prayer in Ramadan with faith, hoping for reward, his past sins are forgiven.” — Sahih al-Bukhari 37",
                            "”جو رمضان میں ایمان اور ثواب کی امید سے قیام کرے، اس کے پچھلے گناہ معاف کر دیے جاتے ہیں۔“ — صحیح بخاری 37",
                        ),
                    )
                        .addAction(0, t("✓ Yes", "✓ جی ہاں"), deedAction(ctx, 2, year, day, Deed.TARAWEEH, notif))
                        .addAction(0, t("Not tonight", "آج نہیں"), dismissAction(ctx, 1, notif))
                        .build(),
                )
            }

            AlarmEvent.LAST_TEN -> {
                Notifier.show(
                    ctx, Notifier.id(event),
                    Notifier.base(
                        ctx, Notifier.CH_DUA,
                        t("Night $day ✨ — it may be Laylatul Qadr", "$day ویں رات ✨ — شاید شبِ قدر ہو"),
                        t(
                            "Worship tonight is better than a thousand months (Quran 97:3). Say often: Allahumma innaka 'afuwwun tuhibbul-'afwa fa'fu 'anni (Jami at-Tirmidhi 3513).",
                            "آج رات کی عبادت ہزار مہینوں سے بہتر ہے (القرآن 97:3)۔ کثرت سے پڑھیں: اللّٰہُمَّ اِنَّکَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّی (جامع ترمذی 3513)۔",
                        ),
                    )
                        .setContentIntent(openIntent(ctx, 40, "DUA:laylatul_qadr"))
                        .addAction(0, t("Open the dua", "دعا کھولیں"), openIntent(ctx, 41, "DUA:laylatul_qadr"))
                        .build(),
                )
            }

            AlarmEvent.FRIDAY -> {
                Notifier.show(
                    ctx, Notifier.id(event),
                    Notifier.base(
                        ctx, Notifier.CH_DUA,
                        t("Jumu'ah Mubarak 🕌", "جمعہ مبارک 🕌"),
                        t(
                            "Read Surah al-Kahf: a light for you between the two Fridays (al-Hakim; Sahih at-Targhib 736). And send abundant durood today (Sunan Abi Dawud 1047).",
                            "سورۃ الکہف پڑھیں: دو جمعوں کے درمیان آپ کے لیے نور (مستدرک حاکم؛ صحیح الترغیب 736)۔ اور آج کثرت سے درود بھیجیں (سنن ابی داؤد 1047)۔",
                        ),
                    )
                        .setContentIntent(openIntent(ctx, 50, "DUA:kahf_friday"))
                        .addAction(0, t("Read al-Kahf", "الکہف پڑھیں"), webIntent(ctx, 1, "https://quran.com/18"))
                        .addAction(0, t("Durood", "درود"), openIntent(ctx, 51, "DUA:durood"))
                        .build(),
                )
            }

            AlarmEvent.ADHKAR_AM, AlarmEvent.ADHKAR_PM -> {
                val morning = event == AlarmEvent.ADHKAR_AM
                val habit = if (morning) Habit.MORNING else Habit.EVENING
                if (Repo.book.value.has(today, habit)) return
                val notif = Notifier.id(event)
                Notifier.show(
                    ctx, notif,
                    Notifier.base(
                        ctx, Notifier.CH_DUA,
                        if (morning) t("Morning adhkar 🌅", "صبح کے اذکار 🌅") else t("Evening adhkar 🌆", "شام کے اذکار 🌆"),
                        t(
                            "Sayyid al-Istighfar once, and “Bismillahil-ladhi la yadurru…” three times — nothing will harm you (Jami at-Tirmidhi 3388).",
                            "سید الاستغفار ایک بار، اور ”بسم اللہ الذی لا یضر…“ تین بار — کوئی چیز نقصان نہیں پہنچائے گی (جامع ترمذی 3388)۔",
                        ),
                    )
                        .setContentIntent(openIntent(ctx, 60, "DUA:sayyidul_istighfar"))
                        .addAction(0, t("✓ Done", "✓ ہو گئے"), habitAction(ctx, habit, today, notif))
                        .addAction(0, t("Open", "کھولیں"), openIntent(ctx, 61, "DUA:sayyidul_istighfar"))
                        .build(),
                )
            }

            AlarmEvent.BEDTIME -> {
                Notifier.show(
                    ctx, Notifier.id(event),
                    Notifier.base(
                        ctx, Notifier.CH_DUA,
                        t("Before you sleep 🌜", "سونے سے پہلے 🌜"),
                        t(
                            "Ayat al-Kursi keeps a guard with you until morning (Sahih al-Bukhari 2311). Surah al-Mulk intercedes for its reader (Jami at-Tirmidhi 2891).",
                            "آیت الکرسی صبح تک حفاظت کرتی ہے (صحیح بخاری 2311)۔ سورۃ الملک اپنے پڑھنے والے کی سفارش کرتی ہے (جامع ترمذی 2891)۔",
                        ),
                    )
                        .setContentIntent(openIntent(ctx, 70, "DUA:ayat_kursi"))
                        .addAction(0, t("Ayat al-Kursi", "آیت الکرسی"), openIntent(ctx, 71, "DUA:ayat_kursi"))
                        .addAction(0, t("Surah al-Mulk", "سورۃ الملک"), openIntent(ctx, 72, "DUA:mulk"))
                        .build(),
                )
            }

            else -> Unit
        }
    }

    // ---------------------------------------------------------------- answers

    /** "Yes, prayed": log it and replace the reminder with the after-prayer tasbih. */
    fun onPrayed(ctx: Context, salah: Salah, date: LocalDate, mark: PrayerMark) {
        val s = Repo.settings.value
        val lang = s.lang
        fun t(en: String, ur: String) = tx(lang, en, ur)
        val c = Repo.setPrayer(date, salah, mark)
        val book = Repo.book.value
        val streak = book.streak(date)
        val name = salah.label.get(lang)
        val head = t("✓ $name logged · ${book.prayedOn(date)}/5 today", "✓ $name درج · آج ${book.prayedOn(date)}/5")
        val body = buildString {
            if (c != null) append(c.emoji).append(' ').append(c.title.get(lang)).append('\n')
            c?.badges?.forEach { append(t("New badge: ", "نیا بیج: ")).append(it.badge.emoji).append(' ').append(it.badge.title.get(lang)).append(" · ").append(it.tier.label.get(lang)).append('\n') }
            if (streak > 1) append(t("🔥 $streak-day prayer streak\n", "🔥 $streak دن سے مسلسل نمازیں\n"))
            append(
                t(
                    "Now the tasbih: SubhanAllah 33 · Alhamdulillah 33 · Allahu Akbar 33 — sins forgiven even if like the foam of the sea (Sahih Muslim 597).",
                    "اب تسبیحات: سبحان اللہ 33 · الحمدللہ 33 · اللہ اکبر 33 — گناہ معاف چاہے سمندر کی جھاگ کے برابر ہوں (صحیح مسلم 597)۔",
                ),
            )
        }
        Notifier.show(
            ctx, Notifier.prayerId(salah),
            Notifier.base(ctx, Notifier.CH_DONE, head, body)
                .setContentIntent(openIntent(ctx, 80, "TASBEEH"))
                .addAction(0, t("Count on tasbeeh", "تسبیح پر گنیں"), openIntent(ctx, 81, "TASBEEH"))
                .setTimeoutAfter(20 * 60_000L)
                .build(),
        )
    }

    /** "Not yet": ask again in a while, unless the prayer's time is nearly over. */
    fun onNotYet(ctx: Context, salah: Salah, date: LocalDate, attempt: Int) {
        val s = Repo.settings.value
        val lang = s.lang
        fun t(en: String, ur: String) = tx(lang, en, ur)
        val is24 = DateFormat.is24HourFormat(ctx)
        val zone = ZoneId.of(s.timeConfig().city.zone)
        val now = AppClock.now(zone)
        val ends = AlarmPlanner.prayerEnds(salah, TimesEngine.dayTimes(s.timeConfig(), date))
        val wait = if (salah == Salah.FAJR) AlarmPlanner.FAJR_NUDGE_MIN else AlarmPlanner.NUDGE_MIN
        val next = now.plusMinutes(wait)
        val name = salah.label.get(lang)
        val text: String
        if (attempt < AlarmPlanner.MAX_NUDGES && next.plusMinutes(5).isBefore(ends)) {
            Scheduler.scheduleOneOff(
                ctx, AlarmEvent.PRAYER_NUDGE, AppClock.toReal(next),
                extra = "${salah.name}|${attempt + 1}|${date.toEpochDay()}",
            )
            text = t("OK — I'll remind you at ${Fmt.time(next, is24)} ⏰", "ٹھیک ہے — ${Fmt.time(next, is24)} پر یاد دلاؤں گا ⏰")
        } else if (now.isBefore(ends)) {
            text = t("$name ends at ${Fmt.time(ends, is24)}. There's still time 🤲", "$name کا وقت ${Fmt.time(ends, is24)} تک ہے۔ ابھی وقت ہے 🤲")
        } else {
            Notifier.cancel(ctx, Notifier.prayerId(salah))
            return
        }
        Notifier.show(
            ctx, Notifier.prayerId(salah),
            Notifier.base(ctx, Notifier.CH_DONE, text, "").setTimeoutAfter(8_000L).build(),
        )
    }

    /** Quiet thank-you after a deed, habit or dua is logged from a notification. */
    fun thanks(ctx: Context, notif: Int, title: String, text: String, c: Celebration?) {
        val s = Repo.settings.value
        if (c != null) {
            Notifier.postThanks(ctx, notif, c, s)
            return
        }
        Notifier.show(ctx, notif, Notifier.base(ctx, Notifier.CH_DONE, title, text).setTimeoutAfter(15 * 60_000L).build())
    }
}
