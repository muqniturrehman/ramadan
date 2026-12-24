package com.ramadanrise.app.core

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Everything the app can ring or notify for.
 * [exact]: needs an exact alarm to be useful. [planned]: produced by [AlarmPlanner]
 * (SNOOZE and TEST are one-off alarms the user starts).
 */
enum class AlarmEvent(val exact: Boolean, val planned: Boolean = true) {
    SEHRI_WAKE(true),
    SEHRI_LAST_CALL(true),
    IFTAR_COUNTDOWN(true),
    IFTAR(true),
    PRAYER(true),
    SPARK(false),
    CHECK_IN(false),
    COUNTDOWN(false),
    MOON_START(false),
    MOON_EID(false),
    TICK(false),
    SNOOZE(true, planned = false),
    TEST(true, planned = false),
}

data class PlannedAlarm(
    val event: AlarmEvent,
    val at: ZonedDateTime,
    val hijriYear: Int = 0,
    /** Ramadan day the alarm belongs to (0 outside Ramadan). */
    val day: Int = 0,
    /** Event detail: the prayer for PRAYER, days left for COUNTDOWN. */
    val extra: String = "",
)

/**
 * Works out the next time each reminder should fire. Pure logic, so it is unit tested;
 * the Android side only hands the result to AlarmManager and re-plans after each alarm.
 */
object AlarmPlanner {
    const val LAST_CALL_MIN = 10L
    const val IFTAR_COUNTDOWN_MIN = 20L
    const val CHECK_IN_AFTER_IFTAR_MIN = 180L
    const val MOON_AFTER_MAGHRIB_MIN = 90L
    val SPARK_TIME: LocalTime = LocalTime.of(12, 30)
    val COUNTDOWN_TIME: LocalTime = LocalTime.of(20, 0)
    val COUNTDOWN_DAYS = listOf(30, 14, 7, 3, 1)

    /** Fast-day alarms are planned this many days ahead; TICK re-plans at least daily. */
    const val HORIZON_DAYS = 2L

    fun plan(now: ZonedDateTime, s: AppSettings): List<PlannedAlarm> {
        val cfg = s.timeConfig()
        val zone = ZoneId.of(cfg.city.zone)
        val local = now.withZoneSameInstant(zone)
        val today = local.toLocalDate()
        val current = RamadanCalendar.relevant(today, s)
        val periods = listOf(current, RamadanCalendar.next(current, s))
        val cache = HashMap<LocalDate, DayTimes>()
        fun times(d: LocalDate): DayTimes = cache.getOrPut(d) { TimesEngine.dayTimes(cfg, d) }
        fun ramadan(d: LocalDate): Pair<RamadanPeriod, Int>? {
            for (p in periods) p.dayOf(d)?.let { return p to it }
            return null
        }

        val a = s.alarms
        val out = mutableListOf<PlannedAlarm>()

        fun firstAfter(event: AlarmEvent, everyDayAllowed: Boolean, at: (LocalDate, DayTimes) -> ZonedDateTime) {
            for (i in 0..HORIZON_DAYS) {
                val d = today.plusDays(i)
                val r = ramadan(d)
                if (r == null && !(everyDayAllowed && a.everyDay)) continue
                val t = at(d, times(d))
                if (t.isAfter(local)) {
                    out += PlannedAlarm(event, t, r?.first?.hijriYear ?: 0, r?.second ?: 0)
                    return
                }
            }
        }

        if (a.sehriWake) {
            firstAfter(AlarmEvent.SEHRI_WAKE, true) { _, t -> t.sehriEnd.minusMinutes(a.sehriWakeMinutes.toLong()) }
        }
        if (a.sehriLastCall) {
            firstAfter(AlarmEvent.SEHRI_LAST_CALL, true) { _, t -> t.sehriEnd.minusMinutes(LAST_CALL_MIN) }
        }
        if (a.iftarCountdown) {
            firstAfter(AlarmEvent.IFTAR_COUNTDOWN, true) { _, t -> t.iftar.minusMinutes(IFTAR_COUNTDOWN_MIN) }
        }
        if (a.iftarAlert) {
            firstAfter(AlarmEvent.IFTAR, true) { _, t -> t.iftar }
        }
        if (a.motivation) {
            firstAfter(AlarmEvent.SPARK, false) { d, _ -> d.atTime(SPARK_TIME).atZone(zone) }
            firstAfter(AlarmEvent.CHECK_IN, false) { _, t -> t.iftar.plusMinutes(CHECK_IN_AFTER_IFTAR_MIN) }

            val milestones = if (a.moonPrompts) COUNTDOWN_DAYS.filter { it > 1 } else COUNTDOWN_DAYS
            periods.flatMap { p ->
                milestones.map { k -> Triple(p, k, p.start.minusDays(k.toLong()).atTime(COUNTDOWN_TIME).atZone(zone)) }
            }.filter { it.third.isAfter(local) }
                .minByOrNull { it.third }
                ?.let { (p, k, at) -> out += PlannedAlarm(AlarmEvent.COUNTDOWN, at, p.hijriYear, 0, k.toString()) }
        }
        if (a.prayerReminders) {
            val next = TimesEngine.nextPrayer(cfg, local)
            out += PlannedAlarm(AlarmEvent.PRAYER, next.time, 0, 0, next.key.name)
        }
        if (a.moonPrompts) {
            periods.filter { !(s.overrideHijriYear == it.hijriYear && s.startShift != 0) }
                .map { p -> p to times(p.start.minusDays(1)).maghrib.plusMinutes(MOON_AFTER_MAGHRIB_MIN) }
                .filter { it.second.isAfter(local) }
                .minByOrNull { it.second }
                ?.let { (p, at) -> out += PlannedAlarm(AlarmEvent.MOON_START, at, p.hijriYear, 0) }

            periods.filter { s.lengthFor(it.hijriYear) == null }
                .map { p -> p to times(p.dateOf(29)).maghrib.plusMinutes(MOON_AFTER_MAGHRIB_MIN) }
                .filter { it.second.isAfter(local) }
                .minByOrNull { it.second }
                ?.let { (p, at) -> out += PlannedAlarm(AlarmEvent.MOON_EID, at, p.hijriYear, 29) }
        }

        // TICK refreshes the widget at each boundary and re-plans everything at least daily.
        val t0 = times(today)
        val tick = listOf(t0.sehriEnd, t0.iftar, today.plusDays(1).atStartOfDay(zone))
            .map { it.plusSeconds(5) }
            .filter { it.isAfter(local) }
            .min()
        out += PlannedAlarm(AlarmEvent.TICK, tick)

        return out.sortedBy { it.at }
    }
}
