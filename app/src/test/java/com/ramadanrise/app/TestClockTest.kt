package com.ramadanrise.app

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ramadanrise.app.alarm.CheckIns
import com.ramadanrise.app.alarm.Notifier
import com.ramadanrise.app.alarm.Scheduler
import com.ramadanrise.app.core.AlarmEvent
import com.ramadanrise.app.core.AlarmPlanner
import com.ramadanrise.app.core.AppClock
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.data.Repo
import org.junit.After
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
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Test mode: the app's clock moves, alarms still ring on the real clock at the right moment. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TestClockTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val pk = ZoneId.of("Asia/Karachi")
    private val am get() = shadowOf(ctx.getSystemService(AlarmManager::class.java))
    private val s get() = Repo.settings.value

    /** Ramadan as the app sees it: the coming one by the real date. */
    private val period get() = RamadanCalendar.relevant(LocalDate.now(pk), s)

    @Before
    fun setUp() {
        shadowOf(ctx as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Repo.resetForTests()
        Repo.init(ctx)
        Repo.updateSettings { AppSettings(onboardingDone = true, cityId = "lahore") }
        Notifier.createChannels(ctx, Lang.EN)
    }

    @After
    fun tearDown() = Repo.setTestOffset(0)

    /** Real epoch millis that the alarm for [e] is set to ring at, or null. */
    private fun alarmAt(e: AlarmEvent): Long? = am.scheduledAlarms
        .firstOrNull { shadowOf(it.operation).savedIntent.getStringExtra(Scheduler.EXTRA_EVENT) == e.name }
        ?.triggerAtMs

    private fun jump(target: ZonedDateTime) {
        Repo.setTestOffset(AppClock.offsetFor(target))
        Scheduler.rescheduleAll(ctx)
    }

    @Test
    fun theClockFollowsTheOffset() {
        val target = ZonedDateTime.of(period.dateOf(12), LocalTime.of(14, 0), pk)
        jump(target)
        assertTrue(AppClock.shifted)
        val drift = java.time.Duration.between(target, AppClock.now(pk)).abs().seconds
        assertTrue("app clock is $drift s away", drift < 5)
        assertEquals(period.dateOf(12), AppClock.today(pk))
        // A moment on the app's clock maps back to now on the real clock.
        assertTrue(Math.abs(AppClock.toReal(target) - System.currentTimeMillis()) < 5_000)
        Repo.setTestOffset(0)
        assertFalse(AppClock.shifted)
        assertEquals(LocalDate.now(pk), AppClock.today(pk))
    }

    @Test
    fun aJumpToAMinuteBeforeSehriRingsTheAlarmInAMinute() {
        val wake = AlarmPlanner.dayPlan(period.dateOf(12), s).kept.first { it.event == AlarmEvent.SEHRI_WAKE }.at
        jump(wake.minusMinutes(1))
        val at = alarmAt(AlarmEvent.SEHRI_WAKE)
        assertNotNull("the Sehri alarm is booked", at)
        val inMs = at!! - System.currentTimeMillis()
        assertTrue("rings in $inMs ms", inMs in 50_000L..65_000L)
        // The Alarm check page shows the alarm on the app's clock.
        assertEquals(wake.toInstant().toEpochMilli(), Scheduler.nextSehriAlarm())

        // Back to real time (before Ramadan): no Sehri alarm.
        Repo.setTestOffset(0)
        Scheduler.rescheduleAll(ctx)
        if (RamadanCalendar.relevant(LocalDate.now(pk), s).daysUntilStart(LocalDate.now(pk)) > 2) {
            assertNull(alarmAt(AlarmEvent.SEHRI_WAKE))
        }
    }

    @Test
    fun prayerCheckInsAndNotYetWorkOnTheMovedClock() {
        val day = period.dateOf(12)
        val t = TimesEngine.dayTimes(s.timeConfig(), day)
        jump(t.asr.plusMinutes(AlarmPlanner.checkInDelay(Salah.ASR) - 1L))
        val check = alarmAt(AlarmEvent.PRAYER_CHECK)
        assertNotNull(check)
        assertTrue(check!! - System.currentTimeMillis() in 50_000L..65_000L)

        // "Not yet" books its reminder half an hour ahead on the real clock too.
        CheckIns.onNotYet(ctx, Salah.ASR, day, 0)
        val nudge = alarmAt(AlarmEvent.PRAYER_NUDGE)
        assertNotNull(nudge)
        val inMin = (nudge!! - System.currentTimeMillis()) / 60_000.0
        assertTrue("nudge in $inMin min", inMin in 29.0..31.0)
    }

    @Test
    fun theIftarCountdownTimerRunsOnTheRealClock() {
        val t = TimesEngine.dayTimes(s.timeConfig(), period.dateOf(12))
        jump(t.iftar.minusMinutes(10))
        Notifier.post(ctx, AlarmEvent.IFTAR_COUNTDOWN, period.hijriYear, 12, "")
        val n = shadowOf(ctx.getSystemService(NotificationManager::class.java)).getNotification(Notifier.id(AlarmEvent.IFTAR_COUNTDOWN))
        assertNotNull(n)
        val inMin = (n.`when` - System.currentTimeMillis()) / 60_000.0
        assertTrue("countdown ends in $inMin min", inMin in 9.5..10.5)
    }
}
