package com.ramadanrise.app

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.ramadanrise.app.alarm.ActionReceiver
import com.ramadanrise.app.alarm.CheckIns
import com.ramadanrise.app.alarm.Notifier
import com.ramadanrise.app.alarm.Scheduler
import com.ramadanrise.app.core.AlarmEvent
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.Duas
import com.ramadanrise.app.core.Habit
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.PrayerMark
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.data.Repo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

/**
 * Answers given from the notification itself: the buttons are pressed by sending their own
 * PendingIntents to the receiver, as the system would.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationFlowTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val pk = ZoneId.of("Asia/Karachi")
    private val nm get() = shadowOf(ctx.getSystemService(NotificationManager::class.java))
    private val s get() = Repo.settings.value

    /** Tomorrow is always ahead of the real clock, so the prayer's time has not ended yet. */
    private val date = LocalDate.now(pk).plusDays(1)
    private val times get() = TimesEngine.dayTimes(s.timeConfig(), date)

    @Before
    fun setUp() {
        shadowOf(ctx as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Repo.resetForTests()
        Repo.init(ctx)
        Repo.updateSettings { AppSettings(onboardingDone = true, cityId = "lahore") }
        Notifier.createChannels(ctx, Lang.EN)
    }

    private fun title(n: Notification) = n.extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    private fun press(n: Notification, label: String) {
        val action = n.actions.first { it.title.toString().contains(label) }
        val intent: Intent = shadowOf(action.actionIntent).savedIntent
        ActionReceiver().onReceive(ctx, intent)
    }

    @Test
    fun yesFromTheNotificationLogsThePrayer() {
        CheckIns.post(ctx, AlarmEvent.PRAYER_CHECK, 0, 0, "DHUHR", s, times.dhuhr.plusMinutes(45), false)
        val ask = nm.getNotification(Notifier.prayerId(Salah.DHUHR))
        assertNotNull(ask)
        assertEquals("Did you pray Dhuhr? 🕌", title(ask))
        assertEquals(listOf("✓ Yes, prayed", "🕌 In jamaat", "⏰ Not yet"), ask.actions.map { it.title.toString() })

        press(ask, "In jamaat")
        assertEquals(PrayerMark.JAMAAT, Repo.book.value.mark(date, Salah.DHUHR))
        // The question is replaced by a short confirmation with the day's count.
        val done = nm.getNotification(Notifier.prayerId(Salah.DHUHR))
        assertTrue(title(done), title(done).contains("Dhuhr logged · 1/5 today"))

        // Already logged: a later check-in or nudge for it is not shown.
        ctx.getSystemService(NotificationManager::class.java).cancelAll()
        CheckIns.post(ctx, AlarmEvent.PRAYER_NUDGE, 0, 0, "DHUHR|1|${date.toEpochDay()}", s, times.dhuhr.plusMinutes(80), false)
        assertNull(nm.getNotification(Notifier.prayerId(Salah.DHUHR)))
    }

    @Test
    fun notYetAsksAgainLaterAndStops() {
        CheckIns.post(ctx, AlarmEvent.PRAYER_CHECK, 0, 0, "ASR", s, times.asr.plusMinutes(40), false)
        press(nm.getNotification(Notifier.prayerId(Salah.ASR)), "Not yet")
        assertEquals(PrayerMark.NONE, Repo.book.value.mark(date, Salah.ASR))
        assertTrue(title(nm.getNotification(Notifier.prayerId(Salah.ASR))).contains("I'll remind you at"))

        val am = shadowOf(ctx.getSystemService(AlarmManager::class.java))
        val nudge = am.scheduledAlarms
            .map { shadowOf(it.operation).savedIntent }
            .single { it.getStringExtra(Scheduler.EXTRA_EVENT) == AlarmEvent.PRAYER_NUDGE.name }
        assertEquals("ASR|1|${date.toEpochDay()}", nudge.getStringExtra(Scheduler.EXTRA_EXTRA))

        // The first nudge still offers "Not yet"; the last one offers "Not today" instead.
        // (Asr is short in winter: about an hour and a half in Lahore in December.)
        CheckIns.post(ctx, AlarmEvent.PRAYER_NUDGE, 0, 0, "ASR|1|${date.toEpochDay()}", s, times.maghrib.minusMinutes(45), false)
        val first = nm.getNotification(Notifier.prayerId(Salah.ASR))
        assertEquals("Asr is still waiting 🤲", title(first))
        assertTrue(first.actions.any { it.title.toString() == "⏰ Not yet" })
        CheckIns.post(ctx, AlarmEvent.PRAYER_NUDGE, 0, 0, "ASR|2|${date.toEpochDay()}", s, times.maghrib.minusMinutes(15), false)
        val last = nm.getNotification(Notifier.prayerId(Salah.ASR))
        assertTrue(last.actions.any { it.title.toString() == "Not today" })
        assertFalse(last.actions.any { it.title.toString() == "⏰ Not yet" })

        // After the prayer's time has ended nothing is shown at all.
        ctx.getSystemService(NotificationManager::class.java).cancelAll()
        CheckIns.post(ctx, AlarmEvent.PRAYER_NUDGE, 0, 0, "ASR|1|${date.toEpochDay()}", s, times.maghrib.plusMinutes(1), false)
        assertNull(nm.getNotification(Notifier.prayerId(Salah.ASR)))
    }

    @Test
    fun habitAndDuaButtonsLogFromTheNotification() {
        val today = LocalDate.now(pk)
        val ofTheDay = Duas.ofTheDay(today)
        Notifier.post(ctx, AlarmEvent.DUA_DAY, 0, 0, ofTheDay.id)
        val dua = nm.getNotification(Notifier.id(AlarmEvent.DUA_DAY))
        assertTrue(title(dua), title(dua).contains(ofTheDay.title.en))
        assertTrue(dua.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains(ofTheDay.source.en))
        press(dua, "I recited it")
        assertEquals(1, Repo.duaCounts.value[ofTheDay.id])
        // The dua of the day also ticks the "Dua of the day" habit.
        assertTrue(Repo.book.value.has(today, Habit.DUA))
    }

    @Test
    fun dailyLimitHoldsBackOptionalRemindersButNotEssentials() {
        val today = LocalDate.now(pk).toEpochDay()
        Notifier.post(ctx, AlarmEvent.DUA_DAY, 0, 0, "ayat_kursi")
        assertNotNull(nm.getNotification(Notifier.id(AlarmEvent.DUA_DAY)))
        assertEquals(1, Repo.notificationsSent(today))

        ctx.getSystemService(NotificationManager::class.java).cancelAll()
        repeat(14) { Repo.countNotification(today) }
        Notifier.post(ctx, AlarmEvent.DUA_DAY, 0, 0, "ayat_kursi")
        assertNull("over the limit of 15", nm.getNotification(Notifier.id(AlarmEvent.DUA_DAY)))

        // Essentials such as the alarm test always go out, and do not use up the limit.
        // (The test rings in the Sehri alarm's own slot.)
        Notifier.post(ctx, AlarmEvent.TEST, 0, 0, "")
        assertEquals("Test alarm ✓", title(nm.getNotification(Notifier.id(AlarmEvent.SEHRI_WAKE))))
        assertEquals(15, Repo.notificationsSent(today))

        // "No limit" lets it through again.
        Repo.updateSettings { it.copy(alarms = it.alarms.copy(dailyLimit = 0)) }
        Notifier.post(ctx, AlarmEvent.DUA_DAY, 0, 0, "ayat_kursi")
        assertNotNull(nm.getNotification(Notifier.id(AlarmEvent.DUA_DAY)))
    }
}
