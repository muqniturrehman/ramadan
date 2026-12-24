package com.ramadanrise.app.widget

import com.ramadanrise.app.core.ThemeId
import com.ramadanrise.app.core.AppClock
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import com.ramadanrise.app.R
import com.ramadanrise.app.alarm.Scheduler
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.PhaseEngine
import com.ramadanrise.app.core.PhaseKind
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.data.Repo
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * Home-screen countdown to Sehri or Iftar. The Chronometer counts down by itself, so the
 * widget only needs refreshing at phase changes (the TICK alarm) and when logs change.
 */
class RiseWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        Repo.init(ctx)
        val views = build(ctx)
        ids.forEach { mgr.updateAppWidget(it, views) }
    }

    override fun onEnabled(ctx: Context) {
        Repo.init(ctx)
        Scheduler.rescheduleAll(ctx)
    }

    companion object {
        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, RiseWidget::class.java))
            if (ids.isEmpty()) return
            Repo.init(ctx)
            val views = build(ctx)
            ids.forEach { mgr.updateAppWidget(it, views) }
        }

        /** [nowOverride] is for screenshot tests; the widget itself always uses the real clock. */
        fun build(ctx: Context, nowOverride: ZonedDateTime? = null): RemoteViews {
            val s = Repo.settings.value
            val lang = s.lang
            fun t(en: String, ur: String) = if (lang == Lang.UR) ur else en
            val is24 = DateFormat.is24HourFormat(ctx)
            val zone = ZoneId.of(s.timeConfig().city.zone)
            val now = nowOverride?.withZoneSameInstant(zone) ?: AppClock.now(zone)
            val phase = PhaseEngine.phase(now, s)
            val period = phase.period
            val log = Repo.log(period.hijriYear)
            // Each look has its own layout: RemoteViews can't change a font, only pick a layout that has it.
            val layout = when (s.theme) {
                ThemeId.SANDSTONE -> R.layout.widget_rise
                ThemeId.MUSHAF -> R.layout.widget_rise_mushaf
                ThemeId.KASHI -> R.layout.widget_rise_kashi
            }
            val v = RemoteViews(ctx.packageName, layout)
            v.setOnClickPendingIntent(R.id.widget_root, Scheduler.openAppIntent(ctx))

            fun countdownTo(target: ZonedDateTime) {
                val ms = ChronoUnit.MILLIS.between(now, target)
                v.setViewVisibility(R.id.w_chrono, View.VISIBLE)
                v.setViewVisibility(R.id.w_big, View.GONE)
                v.setChronometer(R.id.w_chrono, SystemClock.elapsedRealtime() + ms, null, true)
                v.setChronometerCountDown(R.id.w_chrono, true)
            }

            fun bigText(text: String) {
                v.setViewVisibility(R.id.w_chrono, View.GONE)
                v.setViewVisibility(R.id.w_big, View.VISIBLE)
                v.setTextViewText(R.id.w_big, text)
            }

            val city = s.city().name.get(lang)
            when (phase.kind) {
                PhaseKind.BEFORE_RAMADAN -> {
                    val days = period.daysUntilStart(now.toLocalDate())
                    v.setTextViewText(R.id.w_title, t("Ramadan ${period.hijriYear}", "رمضان ${period.hijriYear}"))
                    if (days >= 2 || phase.target == null) {
                        bigText(t("$days days", "$days دن"))
                        v.setTextViewText(R.id.w_label, t("to go · ${Fmt.date(period.start, lang, "d MMM")}", "باقی · ${Fmt.date(period.start, lang, "d MMM")}"))
                    } else {
                        countdownTo(phase.target)
                        v.setTextViewText(R.id.w_label, t("until the first Sehri ends", "پہلی سحری ختم ہونے میں"))
                    }
                    v.setTextViewText(R.id.w_footer, t("Rise for Sehri. Rise in Iman.", "سحری کے لیے اٹھیں، ایمان میں بلند ہوں۔"))
                }
                PhaseKind.NIGHT, PhaseKind.FASTING -> {
                    val day = phase.day ?: 1
                    v.setTextViewText(R.id.w_title, "${Fmt.dayLabel(day, lang)} · $city")
                    phase.target?.let { countdownTo(it) }
                    val time = phase.target?.let { Fmt.time(it, is24) } ?: ""
                    v.setTextViewText(
                        R.id.w_label,
                        if (phase.kind == PhaseKind.FASTING) t("until Iftar · $time", "افطار میں · $time")
                        else t("until Sehri ends · $time", "سحری ختم ہونے میں · $time"),
                    )
                    val lastDay = if (phase.kind == PhaseKind.FASTING) day else day - 1
                    val streak = log.streak(lastDay)
                    v.setTextViewText(
                        R.id.w_footer,
                        if (streak > 0) t("$streak-day streak · ${log.fastedCount} fasts", "$streak دن کا تسلسل · ${log.fastedCount} روزے")
                        else t("Every fast counts. Keep rising!", "ہر روزہ قیمتی ہے۔ بلند ہوتے رہیں!"),
                    )
                }
                PhaseKind.CHAND_RAAT -> {
                    v.setTextViewText(R.id.w_title, t("Chand Raat", "چاند رات"))
                    bigText(t("Eid Mubarak", "عید مبارک"))
                    v.setTextViewText(R.id.w_label, t("Eid ul-Fitr is expected tomorrow", "عید الفطر متوقع طور پر کل"))
                    v.setTextViewText(R.id.w_footer, t("${log.fastedCount} fasts kept", "${log.fastedCount} روزے مکمل"))
                }
                PhaseKind.AFTER_RAMADAN -> {
                    val next = RamadanCalendar.next(period, s)
                    val days = next.daysUntilStart(now.toLocalDate())
                    v.setTextViewText(R.id.w_title, t("Eid Mubarak", "عید مبارک"))
                    bigText(t("$days days", "$days دن"))
                    v.setTextViewText(R.id.w_label, t("until Ramadan ${next.hijriYear}", "رمضان ${next.hijriYear} تک"))
                    v.setTextViewText(R.id.w_footer, t("${log.fastedCount} fasts this Ramadan", "اس رمضان ${log.fastedCount} روزے"))
                }
            }
            return v
        }
    }
}
