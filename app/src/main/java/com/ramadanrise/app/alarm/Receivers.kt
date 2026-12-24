package com.ramadanrise.app.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ramadanrise.app.core.AlarmEvent
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.widget.RiseWidget

/** Fires for every scheduled alarm: posts the reminder, then books the next ones. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Repo.init(ctx)
        val event = intent.getStringExtra(Scheduler.EXTRA_EVENT)
            ?.let { name -> AlarmEvent.entries.firstOrNull { it.name == name } }
        if (event != null) {
            val at = intent.getLongExtra(Scheduler.EXTRA_AT, 0L)
            val late = System.currentTimeMillis() - at
            // A reminder delivered long after its time (phone was off) is worse than none.
            if (at == 0L || late < staleAfterMs(event)) {
                Notifier.post(
                    ctx, event,
                    intent.getIntExtra(Scheduler.EXTRA_YEAR, 0),
                    intent.getIntExtra(Scheduler.EXTRA_DAY, 0),
                    intent.getStringExtra(Scheduler.EXTRA_EXTRA).orEmpty(),
                )
            }
        }
        Scheduler.rescheduleAll(ctx)
        RiseWidget.updateAll(ctx)
    }

    private fun staleAfterMs(e: AlarmEvent): Long = 60_000L * when (e) {
        AlarmEvent.SEHRI_WAKE, AlarmEvent.SNOOZE -> 40
        AlarmEvent.SEHRI_LAST_CALL -> 9
        AlarmEvent.IFTAR_COUNTDOWN -> 19
        AlarmEvent.IFTAR -> 30
        AlarmEvent.PRAYER -> 20
        AlarmEvent.TEST -> 10
        AlarmEvent.SPARK -> 240
        AlarmEvent.CHECK_IN -> 180
        AlarmEvent.COUNTDOWN -> 300
        AlarmEvent.MOON_START, AlarmEvent.MOON_EID -> 180
        AlarmEvent.TICK -> Long.MAX_VALUE / 120_000L
    }
}

/** Re-books alarms after reboot, clock or time-zone changes, app updates and permission changes. */
class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            -> {
                Repo.init(ctx)
                Scheduler.rescheduleAll(ctx)
                RiseWidget.updateAll(ctx)
            }
        }
    }
}

/** Buttons on notifications: stop/snooze the alarm, log a fast, answer moon-sighting prompts. */
class ActionReceiver : BroadcastReceiver() {
    companion object {
        const val AWAKE = "com.ramadanrise.AWAKE"
        const val SNOOZE = "com.ramadanrise.SNOOZE"
        const val MARK = "com.ramadanrise.MARK"
        const val MOON_START_YES = "com.ramadanrise.MOON_START_YES"
        const val MOON_START_NO = "com.ramadanrise.MOON_START_NO"
        const val EID_YES = "com.ramadanrise.EID_YES"
        const val EID_NO = "com.ramadanrise.EID_NO"
        const val EXTRA_MARK = "mark"
        const val EXTRA_NOTIF = "notif"
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        Repo.init(ctx)
        val year = intent.getIntExtra(Scheduler.EXTRA_YEAR, 0)
        when (intent.action) {
            AWAKE -> Notifier.cancel(ctx, Notifier.id(AlarmEvent.SEHRI_WAKE))
            SNOOZE -> {
                Notifier.cancel(ctx, Notifier.id(AlarmEvent.SEHRI_WAKE))
                Scheduler.scheduleOneOff(
                    ctx, AlarmEvent.SNOOZE, System.currentTimeMillis() + 5 * 60_000L,
                    year, intent.getIntExtra(Scheduler.EXTRA_DAY, 0),
                )
            }
            MARK -> {
                val day = intent.getIntExtra(Scheduler.EXTRA_DAY, 0)
                val mark = FastMark.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_MARK) } ?: return
                val notif = intent.getIntExtra(EXTRA_NOTIF, 0)
                if (year <= 0 || day <= 0) return
                val c = Repo.markFast(year, day, mark)
                Notifier.postThanks(ctx, notif, c, Repo.settings.value)
            }
            MOON_START_YES -> Notifier.cancel(ctx, Notifier.id(AlarmEvent.MOON_START))
            MOON_START_NO -> {
                Notifier.cancel(ctx, Notifier.id(AlarmEvent.MOON_START))
                if (year > 0) Repo.setMoonCorrection(year, shift = Repo.settings.value.shiftFor(year) + 1)
            }
            EID_YES -> {
                Notifier.cancel(ctx, Notifier.id(AlarmEvent.MOON_EID))
                if (year > 0) Repo.setMoonCorrection(year, length = 29)
            }
            EID_NO -> {
                Notifier.cancel(ctx, Notifier.id(AlarmEvent.MOON_EID))
                if (year > 0) Repo.setMoonCorrection(year, length = 30)
            }
        }
        RiseWidget.updateAll(ctx)
    }
}
