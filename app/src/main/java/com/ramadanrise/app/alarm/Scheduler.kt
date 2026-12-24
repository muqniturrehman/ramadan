package com.ramadanrise.app.alarm

import com.ramadanrise.app.core.AppClock
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ramadanrise.app.MainActivity
import com.ramadanrise.app.core.AlarmEvent
import com.ramadanrise.app.core.AlarmPlanner
import com.ramadanrise.app.data.Repo
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Hands the plan from [AlarmPlanner] to AlarmManager. Only the next occurrence of each
 * event is booked; every alarm re-plans when it fires, and so do boot, time-zone changes,
 * app updates and settings changes.
 */
object Scheduler {
    const val EXTRA_EVENT = "event"
    const val EXTRA_YEAR = "year"
    const val EXTRA_DAY = "day"
    const val EXTRA_EXTRA = "extra"
    const val EXTRA_AT = "at"
    private const val KEY_NEXT_SEHRI = "nextSehriAlarm"

    fun canExact(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }

    fun rescheduleAll(ctx: Context) {
        Repo.init(ctx)
        val s = Repo.settings.value
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val zone = ZoneId.of(s.timeConfig().city.zone)
        val plan = if (s.onboardingDone) AlarmPlanner.plan(AppClock.now(zone).plusSeconds(5), s, Repo.planState) else emptyList()
        val byEvent = plan.associateBy { it.event }
        for (e in AlarmEvent.entries.filter { it.planned }) {
            val p = byEvent[e]
            if (p == null) {
                cancel(ctx, am, e)
            } else {
                // Planned on the app's clock, rung on the real one.
                set(ctx, am, e, AppClock.toReal(p.at), p.hijriYear, p.day, p.extra)
            }
        }
        Repo.putLong(KEY_NEXT_SEHRI, byEvent[AlarmEvent.SEHRI_WAKE]?.at?.toInstant()?.toEpochMilli() ?: 0L)
    }

    /** Epoch millis of the next Sehri wake-up alarm on the app's clock, or 0 when none is set. */
    fun nextSehriAlarm(): Long = Repo.getLong(KEY_NEXT_SEHRI)

    /** One-off alarms the user starts: snooze, "not yet", "later" and the reliability test. */
    fun scheduleOneOff(ctx: Context, event: AlarmEvent, atMillis: Long, year: Int = 0, day: Int = 0, extra: String = "") {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        set(ctx, am, event, atMillis, year, day, extra)
    }

    private fun pending(ctx: Context, e: AlarmEvent, flags: Int, fill: (Intent) -> Unit = {}): PendingIntent? {
        val i = Intent(ctx, AlarmReceiver::class.java).setAction("com.ramadanrise.ALARM." + e.name)
        fill(i)
        return PendingIntent.getBroadcast(ctx, 1000 + e.ordinal, i, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun cancel(ctx: Context, am: AlarmManager, e: AlarmEvent) {
        pending(ctx, e, PendingIntent.FLAG_NO_CREATE)?.let {
            am.cancel(it)
            it.cancel()
        }
    }

    private fun set(ctx: Context, am: AlarmManager, e: AlarmEvent, at: Long, year: Int, day: Int, extra: String) {
        val pi = pending(ctx, e, PendingIntent.FLAG_UPDATE_CURRENT) {
            it.putExtra(EXTRA_EVENT, e.name)
                .putExtra(EXTRA_YEAR, year)
                .putExtra(EXTRA_DAY, day)
                .putExtra(EXTRA_EXTRA, extra)
                .putExtra(EXTRA_AT, at)
        } ?: return
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            when {
                e.exact && exactAllowed && (e == AlarmEvent.SEHRI_WAKE || e == AlarmEvent.SNOOZE || e == AlarmEvent.TEST) ->
                    am.setAlarmClock(AlarmManager.AlarmClockInfo(at, openAppIntent(ctx)), pi)
                e.exact && exactAllowed -> am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                e == AlarmEvent.TICK -> am.set(AlarmManager.RTC, at, pi)
                else -> am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (se: SecurityException) {
            // Exact alarms were revoked between the check and the call: fall back to inexact.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun openAppIntent(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 1,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
