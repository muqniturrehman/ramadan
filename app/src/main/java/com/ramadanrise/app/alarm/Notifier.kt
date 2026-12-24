package com.ramadanrise.app.alarm

import com.ramadanrise.app.core.AppClock
import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.ramadanrise.app.R
import com.ramadanrise.app.core.AlarmEvent
import com.ramadanrise.app.core.AlarmPlanner
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.Content
import com.ramadanrise.app.core.Deed
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.PrayerKey
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.data.Celebration
import com.ramadanrise.app.data.Repo
import java.time.ZoneId
import java.time.ZonedDateTime

/** Notification channels and the text of every reminder. */
object Notifier {
    const val CH_ALARM = "sehri_alarm"
    const val CH_REMIND = "reminders"
    const val CH_LIVE = "iftar_countdown"
    const val CH_MOTIV = "motivation"
    const val CH_PRAYER = "prayer_checkins"
    const val CH_DUA = "duas_quran"
    const val CH_DONE = "confirmations"

    fun id(e: AlarmEvent): Int = when (e) {
        AlarmEvent.SNOOZE -> 100 + AlarmEvent.SEHRI_WAKE.ordinal
        AlarmEvent.LATER -> 100 + AlarmEvent.QURAN_DAY.ordinal
        else -> 100 + e.ordinal
    }

    /** A prayer's check-in and its nudges share one notification, so a nudge replaces the check-in. */
    fun prayerId(s: Salah): Int = 300 + s.ordinal

    /** Set while posting a reminder that counts towards the daily limit. */
    private var countFor: Long = -1

    internal fun tx(lang: Lang, en: String, ur: String) = if (lang == Lang.UR) ur else en

    fun createChannels(ctx: Context, lang: Lang) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val alarm = NotificationChannel(CH_ALARM, tx(lang, "Sehri wake-up alarm", "سحری الارم"), NotificationManager.IMPORTANCE_HIGH).apply {
            description = tx(lang, "Loud alarm that wakes you for Sehri.", "سحری کے لیے جگانے والا الارم۔")
            setSound(alarmSound, alarmAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 700, 500, 700, 500, 700)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val remind = NotificationChannel(CH_REMIND, tx(lang, "Sehri, Iftar and prayer reminders", "سحری، افطار اور نماز کی یاد دہانی"), NotificationManager.IMPORTANCE_HIGH).apply {
            description = tx(lang, "Last call for Sehri, Iftar time, prayers and moon sighting.", "سحری کی آخری کال، افطار، نماز اور چاند کی خبر۔")
            enableVibration(true)
        }
        val live = NotificationChannel(CH_LIVE, tx(lang, "Iftar countdown", "افطار کاؤنٹ ڈاؤن"), NotificationManager.IMPORTANCE_LOW).apply {
            description = tx(lang, "A live countdown in the last minutes before Iftar.", "افطار سے پہلے آخری منٹوں کا لائیو کاؤنٹ ڈاؤن۔")
            setShowBadge(false)
        }
        val motiv = NotificationChannel(CH_MOTIV, tx(lang, "Daily motivation", "روزانہ حوصلہ افزائی"), NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = tx(lang, "Your daily Spark, streak check-ins and Ramadan countdown.", "روزانہ اسپارک، تسلسل کی یاد دہانی اور رمضان کاؤنٹ ڈاؤن۔")
        }
        val prayer = NotificationChannel(CH_PRAYER, tx(lang, "Prayer check-ins", "نماز کی یاد دہانی"), NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = tx(lang, "“Did you pray?” after each prayer, answered right from the notification.", "ہر نماز کے بعد ”کیا آپ نے نماز پڑھی؟“ — نوٹیفکیشن سے ہی جواب دیں۔")
        }
        val dua = NotificationChannel(CH_DUA, tx(lang, "Duas, Quran and adhkar", "دعائیں، قرآن اور اذکار"), NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = tx(lang, "Dua of the day, Quran goal, Taraweeh, Friday and adhkar reminders.", "آج کی دعا، قرآن کا ہدف، تراویح، جمعہ اور اذکار کی یاد دہانی۔")
        }
        val done = NotificationChannel(CH_DONE, tx(lang, "Confirmations", "تصدیق"), NotificationManager.IMPORTANCE_LOW).apply {
            description = tx(lang, "Quiet “well done” messages after you answer from a notification.", "نوٹیفکیشن سے جواب دینے کے بعد خاموش ”شاباش“ پیغام۔")
            setShowBadge(false)
        }
        nm.createNotificationChannels(listOf(alarm, remind, live, motiv, prayer, dua, done))
    }

    fun canPost(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return ctx.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() == true
    }

    internal fun show(ctx: Context, id: Int, n: Notification) {
        if (!canPost(ctx)) return
        try {
            ctx.getSystemService(NotificationManager::class.java)?.notify(id, n)
            if (countFor >= 0) Repo.countNotification(countFor)
        } catch (se: SecurityException) {
            // Permission revoked while we were building the notification.
        } finally {
            countFor = -1
        }
    }

    fun cancel(ctx: Context, id: Int) {
        ctx.getSystemService(NotificationManager::class.java)?.cancel(id)
    }

    internal fun action(ctx: Context, code: Int, act: String, fill: (Intent) -> Unit = {}): PendingIntent {
        val i = Intent(ctx, ActionReceiver::class.java).setAction(act)
        fill(i)
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    internal fun base(ctx: Context, channel: String, title: String, text: String): NotificationCompat.Builder =
        NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_stat_rise)
            .setColor(0xFFF5C451.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(Scheduler.openAppIntent(ctx))
            .setAutoCancel(true)

    internal fun streakLine(lang: Lang, streak: Int): String =
        if (streak > 0) tx(lang, " 🔥 $streak-day streak.", " 🔥 $streak دن کا تسلسل۔") else ""

    /** Post the notification for an alarm that just fired. */
    fun post(ctx: Context, event: AlarmEvent, year: Int, day: Int, extra: String) {
        val s = Repo.settings.value
        val lang = s.lang
        val is24 = DateFormat.is24HourFormat(ctx)
        val cfg = s.timeConfig()
        val zone = ZoneId.of(cfg.city.zone)
        val now = AppClock.now(zone)
        val today = now.toLocalDate()
        fun t(en: String, ur: String) = tx(lang, en, ur)

        // The daily limit: essentials (Sehri, Iftar, moon, snoozes, nudges you asked for) always go out.
        countFor = -1
        if (!event.essential && event != AlarmEvent.TICK) {
            val limit = s.alarms.dailyLimit
            // While the test clock is moved, repeated test jumps would use the limit up; the planner still applies it.
            if (limit > 0 && !AppClock.shifted && Repo.notificationsSent(today.toEpochDay()) >= limit) return
            countFor = today.toEpochDay()
        }

        when (event) {
            AlarmEvent.PRAYER_CHECK, AlarmEvent.PRAYER_NUDGE, AlarmEvent.DUA_DAY, AlarmEvent.QURAN_DAY, AlarmEvent.LATER,
            AlarmEvent.TARAWEEH_CHECK, AlarmEvent.LAST_TEN, AlarmEvent.FRIDAY, AlarmEvent.ADHKAR_AM, AlarmEvent.ADHKAR_PM,
            AlarmEvent.BEDTIME,
            -> CheckIns.post(ctx, event, year, day, extra, s, now, is24)

            AlarmEvent.SEHRI_WAKE, AlarmEvent.SNOOZE, AlarmEvent.TEST -> {
                val test = event == AlarmEvent.TEST
                var times = TimesEngine.dayTimes(cfg, today)
                if (!now.isBefore(times.sehriEnd)) times = TimesEngine.dayTimes(cfg, today.plusDays(1))
                val sehri = Fmt.time(times.sehriEnd, is24)
                val streak = if (year > 0) Repo.log(year).streak((day - 1).coerceAtLeast(0)) else 0
                val title = if (test) t("Test alarm ✓", "ٹیسٹ الارم ✓") else t("Rise for Sehri 🌙", "سحری کے لیے اٹھیں 🌙")
                val text = when {
                    test -> t(
                        "If you can hear this, your Sehri alarm will work. Tap \"I'm awake\" to stop it.",
                        "اگر یہ آواز آ رہی ہے تو آپ کا سحری الارم کام کرے گا۔ بند کرنے کے لیے \"میں جاگ گیا\" دبائیں۔",
                    )
                    day > 0 -> t(
                        "Sehri ends at $sehri. Fast $day of ${Repo.settings.value.goals.fasts} — you've got this!",
                        "سحری $sehri پر ختم ہوگی۔ آج $day رمضان ہے — آپ یہ کر سکتے ہیں!",
                    ) + streakLine(lang, streak)
                    else -> t("Sehri ends at $sehri.", "سحری $sehri پر ختم ہوگی۔")
                }
                val b = base(ctx, CH_ALARM, title, text)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setTimeoutAfter(if (test) 60_000L else 10 * 60_000L)
                    .addAction(0, t("I'm awake", "میں جاگ گیا"), action(ctx, 11, ActionReceiver.AWAKE))
                val snoozeAt = AppClock.millis() + 5 * 60_000L
                if (!test && snoozeAt < times.sehriEnd.toInstant().toEpochMilli() - 5 * 60_000L) {
                    b.addAction(0, t("Snooze 5 min", "5 منٹ بعد"), action(ctx, 12, ActionReceiver.SNOOZE) {
                        it.putExtra(Scheduler.EXTRA_YEAR, year).putExtra(Scheduler.EXTRA_DAY, day)
                    })
                }
                val n = b.build()
                n.flags = n.flags or Notification.FLAG_INSISTENT
                show(ctx, id(AlarmEvent.SEHRI_WAKE), n)
            }

            AlarmEvent.SEHRI_LAST_CALL -> {
                val times = TimesEngine.dayTimes(cfg, today)
                val sehri = Fmt.time(times.sehriEnd, is24)
                show(
                    ctx, id(event),
                    base(
                        ctx, CH_REMIND,
                        t("${AlarmPlanner.LAST_CALL_MIN} minutes left for Sehri ⏳", "سحری کے ${AlarmPlanner.LAST_CALL_MIN} منٹ باقی ⏳"),
                        t(
                            "Sehri ends at $sehri. Finish eating, drink water and make your intention.",
                            "سحری $sehri پر ختم ہوگی۔ کھانا مکمل کریں، پانی پی لیں اور روزے کی نیت کریں۔",
                        ),
                    ).setTimeoutAfter(AlarmPlanner.LAST_CALL_MIN * 60_000L).build(),
                )
            }

            AlarmEvent.IFTAR_COUNTDOWN -> {
                val times = TimesEngine.dayTimes(cfg, today)
                val iftarMs = times.iftar.toInstant().toEpochMilli()
                val left = iftarMs - AppClock.millis()
                if (left <= 0) return
                val n = NotificationCompat.Builder(ctx, CH_LIVE)
                    .setSmallIcon(R.drawable.ic_stat_rise)
                    .setColor(0xFFE58E3A.toInt())
                    .setContentTitle(t("Iftar at ${Fmt.time(times.iftar, is24)} 🌙", "افطار ${Fmt.time(times.iftar, is24)} پر 🌙"))
                    .setContentText(
                        if (day > 0) t("Fast $day is almost complete. Get your dates and dua ready!", "$day رمضان کا روزہ تقریباً مکمل۔ کھجور اور دعا تیار رکھیں!")
                        else t("Almost there! Get your dates and dua ready.", "بس تھوڑی دیر! کھجور اور دعا تیار رکھیں۔"),
                    )
                    .setUsesChronometer(true)
                    .setChronometerCountDown(true)
                    .setWhen(AppClock.toReal(iftarMs))
                    .setShowWhen(true)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setTimeoutAfter(left + 30_000L)
                    .setContentIntent(Scheduler.openAppIntent(ctx))
                    .build()
                show(ctx, id(event), n)
            }

            AlarmEvent.IFTAR -> {
                cancel(ctx, id(AlarmEvent.IFTAR_COUNTDOWN))
                val b = base(
                    ctx, CH_REMIND,
                    t("It's Iftar time! 🌙", "افطار کا وقت ہو گیا! 🌙"),
                    if (day > 0) t(
                        "Fast $day complete, alhamdulillah. Break your fast, make dua, then tap below to log it.",
                        "$day رمضان کا روزہ مکمل، الحمدللہ۔ افطار کریں، دعا مانگیں، پھر نیچے دبا کر درج کریں۔",
                    ) else t("Break your fast and make dua. Allah accepts the dua of the fasting person.", "روزہ افطار کریں اور دعا مانگیں۔"),
                ).setCategory(NotificationCompat.CATEGORY_REMINDER)
                if (day > 0 && year > 0 && Repo.log(year).fast(day) == FastMark.NONE) {
                    b.addAction(0, t("✓ I fasted", "✓ روزہ رکھا"), markAction(ctx, 21, year, day, FastMark.FASTED, id(event)))
                    b.addAction(0, t("Excused", "عذر"), markAction(ctx, 22, year, day, FastMark.EXCUSED, id(event)))
                }
                show(ctx, id(event), b.build())
            }

            AlarmEvent.PRAYER -> {
                val key = PrayerKey.entries.firstOrNull { it.name == extra } ?: return
                val slot = TimesEngine.dayTimes(cfg, today).prayers.firstOrNull { it.key == key }
                val time = slot?.let { Fmt.time(it.time, is24) } ?: ""
                val name = key.label.get(lang)
                show(
                    ctx, id(event),
                    base(
                        ctx, CH_REMIND,
                        t("Time for $name 🕌", "$name کا وقت 🕌"),
                        t("$name · $time · ${cfg.city.name.en}", "$name · $time · ${cfg.city.name.ur}"),
                    ).setTimeoutAfter(45 * 60_000L).build(),
                )
            }

            AlarmEvent.SPARK -> {
                val spark = Content.spark(day)
                val body = spark.text.get(lang) + (spark.ref?.let { "\n— " + it.get(lang) } ?: "")
                show(ctx, id(event), base(ctx, CH_MOTIV, t("Day $day Spark ✨", "$day رمضان کا اسپارک ✨"), body).build())
            }

            AlarmEvent.CHECK_IN -> {
                if (year <= 0 || day <= 0) return
                val log = Repo.log(year)
                if (log.fast(day) != FastMark.NONE) return
                val streak = log.streak(day - 1)
                val text = if (streak > 0) {
                    t("Log today's fast to keep your 🔥 $streak-day streak alive.", "اپنا 🔥 $streak دن کا تسلسل برقرار رکھنے کے لیے آج کا روزہ درج کریں۔")
                } else {
                    t("Log today's fast. Every day you log is a step up.", "آج کا روزہ درج کریں۔ ہر دن کا اندراج ایک قدم آگے ہے۔")
                }
                show(
                    ctx, id(event),
                    base(ctx, CH_MOTIV, t("How did fast $day go? 🌙", "$day رمضان کا روزہ کیسا رہا؟ 🌙"), text)
                        .addAction(0, t("✓ I fasted", "✓ روزہ رکھا"), markAction(ctx, 31, year, day, FastMark.FASTED, id(event)))
                        .addAction(0, t("Excused", "عذر"), markAction(ctx, 32, year, day, FastMark.EXCUSED, id(event)))
                        .build(),
                )
            }

            AlarmEvent.COUNTDOWN -> {
                val days = extra.toIntOrNull() ?: return
                val title = if (days == 1) t("Ramadan is expected tomorrow 🌙", "رمضان متوقع طور پر کل سے 🌙")
                else t("Ramadan in $days days 🌙", "رمضان میں $days دن باقی 🌙")
                show(
                    ctx, id(event),
                    base(
                        ctx, CH_MOTIV, title,
                        t(
                            "Get ready: set your goals, test your Sehri alarm and add the widget. Rise into Ramadan strong!",
                            "تیاری کریں: اپنے اہداف طے کریں، سحری الارم ٹیسٹ کریں اور ویجٹ لگائیں۔ رمضان کا آغاز بھرپور طریقے سے کریں!",
                        ),
                    ).build(),
                )
            }

            AlarmEvent.MOON_START -> {
                val southAsia = cfg.city.region.dayOffset == 1
                show(
                    ctx, id(event),
                    base(
                        ctx, CH_REMIND,
                        t("Ramadan moon tonight? 🌙", "آج رمضان کا چاند؟ 🌙"),
                        if (southAsia) t(
                            "Has the moon-sighting committee announced the first fast for tomorrow? Your Sehri alarm depends on it.",
                            "کیا رویتِ ہلال کمیٹی نے کل پہلے روزے کا اعلان کیا ہے؟ آپ کا سحری الارم اسی پر منحصر ہے۔",
                        ) else t(
                            "Has your local authority announced the first fast for tomorrow? Your Sehri alarm depends on it.",
                            "کیا آپ کے علاقے میں کل پہلے روزے کا اعلان ہوا ہے؟ آپ کا سحری الارم اسی پر منحصر ہے۔",
                        ),
                    )
                        .addAction(0, t("Yes, fast tomorrow", "ہاں، کل روزہ"), moonAction(ctx, 41, ActionReceiver.MOON_START_YES, year))
                        .addAction(0, t("No, a day later", "نہیں، ایک دن بعد"), moonAction(ctx, 42, ActionReceiver.MOON_START_NO, year))
                        .build(),
                )
            }

            AlarmEvent.MOON_EID -> {
                show(
                    ctx, id(event),
                    base(
                        ctx, CH_REMIND,
                        t("Eid moon tonight? 🌙", "آج عید کا چاند؟ 🌙"),
                        t(
                            "If the Shawwal moon was sighted, Eid is tomorrow and there's no Sehri. Was Eid announced?",
                            "اگر شوال کا چاند نظر آ گیا ہے تو کل عید ہے اور سحری نہیں ہوگی۔ کیا عید کا اعلان ہوا؟",
                        ),
                    )
                        .addAction(0, t("Yes, Eid tomorrow", "ہاں، کل عید"), moonAction(ctx, 43, ActionReceiver.EID_YES, year))
                        .addAction(0, t("No, one more fast", "نہیں، ایک روزہ اور"), moonAction(ctx, 44, ActionReceiver.EID_NO, year))
                        .build(),
                )
            }

            AlarmEvent.TICK -> Unit
        }
        countFor = -1
    }

    private fun markAction(ctx: Context, code: Int, year: Int, day: Int, mark: FastMark, notifId: Int) =
        action(ctx, code, ActionReceiver.MARK) {
            it.putExtra(Scheduler.EXTRA_YEAR, year)
                .putExtra(Scheduler.EXTRA_DAY, day)
                .putExtra(ActionReceiver.EXTRA_MARK, mark.name)
                .putExtra(ActionReceiver.EXTRA_NOTIF, notifId)
        }

    private fun moonAction(ctx: Context, code: Int, act: String, year: Int) =
        action(ctx, code, act) { it.putExtra(Scheduler.EXTRA_YEAR, year) }

    /** Replace a reminder with a short "well done" after the user logs from a notification. */
    fun postThanks(ctx: Context, notifId: Int, c: Celebration?, s: AppSettings) {
        if (c == null) {
            cancel(ctx, notifId)
            return
        }
        val lang = s.lang
        val badges = if (c.badges.isNotEmpty()) {
            "\n" + tx(lang, "New badge: ", "نیا بیج: ") + c.badges.joinToString { it.badge.emoji + " " + it.badge.title.get(lang) + " · " + it.tier.label.get(lang) }
        } else ""
        show(
            ctx, notifId,
            base(ctx, CH_DONE, c.emoji + " " + c.title.get(lang), c.message.get(lang) + streakLine(lang, c.streak) + badges)
                .setTimeoutAfter(30 * 60_000L)
                .build(),
        )
    }

    /** Whether a deed was already logged; used to avoid nagging. */
    fun deedDone(year: Int, day: Int, deed: Deed): Boolean = Repo.log(year).deed(deed, day)
}
