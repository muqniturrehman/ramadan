package com.ramadanrise.app.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Everything the app can ring or notify for.
 * [exact]: booked as an exact alarm when allowed (inexact alarms can drift by hours).
 * [planned]: produced by [AlarmPlanner]; the others are one-off alarms the user starts.
 * [essential]: always sent, whatever the daily limit.
 * New entries go at the end: the ordinal is part of each alarm's request code.
 */
enum class AlarmEvent(val exact: Boolean, val planned: Boolean = true, val essential: Boolean = false) {
    SEHRI_WAKE(true, essential = true),
    SEHRI_LAST_CALL(true, essential = true),
    IFTAR_COUNTDOWN(true),
    IFTAR(true, essential = true),
    PRAYER(true),
    SPARK(true),
    CHECK_IN(true),
    COUNTDOWN(false),
    MOON_START(false, essential = true),
    MOON_EID(false, essential = true),
    TICK(false),
    SNOOZE(true, planned = false, essential = true),
    TEST(true, planned = false, essential = true),
    PRAYER_CHECK(true),
    PRAYER_NUDGE(true, planned = false, essential = true),
    DUA_DAY(true),
    QURAN_DAY(true),
    LATER(true, planned = false, essential = true),
    TARAWEEH_CHECK(true),
    LAST_TEN(true),
    FRIDAY(true),
    ADHKAR_AM(true),
    ADHKAR_PM(true),
    BEDTIME(true),
}

data class PlannedAlarm(
    val event: AlarmEvent,
    val at: ZonedDateTime,
    val hijriYear: Int = 0,
    /** Ramadan day the alarm belongs to (0 outside Ramadan). */
    val day: Int = 0,
    /** Event detail: the prayer for PRAYER and PRAYER_CHECK, days left for COUNTDOWN. */
    val extra: String = "",
)

/** What has already been logged, so the app never asks about something that is done. */
interface PlanState {
    fun prayerLogged(date: LocalDate, salah: Salah): Boolean = false
    fun habitDone(date: LocalDate, habit: Habit): Boolean = false
    fun deedDone(hijriYear: Int, day: Int, deed: Deed): Boolean = false
    fun fastLogged(hijriYear: Int, day: Int): Boolean = false

    companion object {
        val NONE: PlanState = object : PlanState {}
    }
}

/** One day's notifications after the daily limit: what is sent, and what the limit held back. */
data class DayPlan(val kept: List<PlannedAlarm>, val dropped: List<PlannedAlarm>) {
    val count: Int get() = kept.size
}

/**
 * Works out when each reminder should fire. Pure logic, so it is unit tested; the Android
 * side hands the result to AlarmManager and re-plans after every alarm and every change.
 */
object AlarmPlanner {
    const val LAST_CALL_MIN = 10L
    const val IFTAR_COUNTDOWN_MIN = 20L
    const val CHECK_IN_AFTER_IFTAR_MIN = 150L
    const val MOON_AFTER_MAGHRIB_MIN = 90L
    const val QURAN_BEFORE_ASR_MIN = 30L
    const val TARAWEEH_AFTER_ISHA_MIN = 150L
    const val LAST_TEN_BEFORE_ISHA_MIN = 15L
    const val ADHKAR_AM_AFTER_SUNRISE_MIN = 20L
    const val ADHKAR_PM_BEFORE_MAGHRIB_MIN = 25L
    const val BEDTIME_AFTER_ISHA_MIN = 180L

    /** "Not yet" asks again after this long, at most [MAX_NUDGES] times, and never after the prayer's time ends. */
    const val NUDGE_MIN = 30L
    const val FAJR_NUDGE_MIN = 15L
    const val MAX_NUDGES = 2

    val SPARK_TIME: LocalTime = LocalTime.of(12, 30)
    val DUA_TIME: LocalTime = LocalTime.of(10, 0)
    val FRIDAY_TIME: LocalTime = LocalTime.of(11, 0)
    val BEDTIME_EARLIEST: LocalTime = LocalTime.of(22, 30)
    val COUNTDOWN_TIME: LocalTime = LocalTime.of(20, 0)
    val COUNTDOWN_DAYS = listOf(30, 14, 7, 3, 1)
    val DAILY_LIMITS = listOf(10, 15, 20, 0)

    /** Minutes after a prayer starts that the check-in asks about it. */
    fun checkInDelay(s: Salah): Long = when (s) {
        Salah.FAJR -> 25
        Salah.DHUHR -> 45
        Salah.ASR -> 40
        Salah.MAGHRIB -> 25
        Salah.ISHA -> 60
    }

    /** When a prayer's time ends, for nudges: sunrise for Fajr, the next prayer for the rest, and 23:30 for Isha. */
    fun prayerEnds(s: Salah, t: DayTimes): ZonedDateTime = when (s) {
        Salah.FAJR -> t.sunrise
        Salah.DHUHR -> t.asr
        Salah.ASR -> t.maghrib
        Salah.MAGHRIB -> t.isha
        Salah.ISHA -> minOf(t.isha.plusHours(5), t.date.atTime(23, 30).atZone(t.isha.zone)).let { if (it.isAfter(t.isha)) it else t.isha.plusHours(1) }
    }

    /** Priority within the daily limit: higher is kept first. */
    fun priority(e: AlarmEvent): Int = when (e) {
        AlarmEvent.PRAYER_CHECK -> 90
        AlarmEvent.CHECK_IN -> 85
        AlarmEvent.IFTAR_COUNTDOWN -> 80
        AlarmEvent.PRAYER -> 78
        AlarmEvent.LAST_TEN -> 75
        AlarmEvent.TARAWEEH_CHECK -> 70
        AlarmEvent.DUA_DAY -> 65
        AlarmEvent.FRIDAY -> 62
        AlarmEvent.QURAN_DAY -> 60
        AlarmEvent.ADHKAR_AM, AlarmEvent.ADHKAR_PM -> 58
        AlarmEvent.BEDTIME -> 56
        AlarmEvent.SPARK -> 50
        else -> 100
    }

    /** Fast-day alarms are planned this many days ahead; TICK re-plans at least daily. */
    const val HORIZON_DAYS = 2L

    private class Ctx(val s: AppSettings) {
        val cfg = s.timeConfig()
        val zone: ZoneId = ZoneId.of(cfg.city.zone)
        private val cache = HashMap<LocalDate, DayTimes>()
        private val periodCache = HashMap<LocalDate, RamadanPeriod>()
        fun times(d: LocalDate): DayTimes = cache.getOrPut(d) { TimesEngine.dayTimes(cfg, d) }

        /** The Ramadan day [d] falls on, if any. */
        fun ramadan(d: LocalDate): Pair<RamadanPeriod, Int>? {
            val p = periodCache.getOrPut(d) { RamadanCalendar.relevant(d, s) }
            return p.dayOf(d)?.let { p to it }
        }
    }

    /** Every notification [date] would get before the limit, oldest first. */
    private fun candidates(date: LocalDate, c: Ctx, state: PlanState): List<PlannedAlarm> {
        val a = c.s.alarms
        val t = c.times(date)
        val r = c.ramadan(date)
        val year = r?.first?.hijriYear ?: 0
        val day = r?.second ?: 0
        // Taraweeh and the last-ten nights belong to the fast that follows tonight.
        val tonight = c.ramadan(date.plusDays(1))
        val out = mutableListOf<PlannedAlarm>()
        fun add(e: AlarmEvent, at: ZonedDateTime, y: Int = year, d: Int = day, extra: String = "") {
            out += PlannedAlarm(e, at, y, d, extra)
        }
        fun at(time: LocalTime) = date.atTime(time).atZone(c.zone)

        val fastDay = r != null || a.everyDay
        if (fastDay) {
            if (a.sehriWake) add(AlarmEvent.SEHRI_WAKE, t.sehriEnd.minusMinutes(a.sehriWakeMinutes.toLong()))
            if (a.sehriLastCall) add(AlarmEvent.SEHRI_LAST_CALL, t.sehriEnd.minusMinutes(LAST_CALL_MIN))
            if (a.iftarCountdown) add(AlarmEvent.IFTAR_COUNTDOWN, t.iftar.minusMinutes(IFTAR_COUNTDOWN_MIN))
            if (a.iftarAlert) add(AlarmEvent.IFTAR, t.iftar)
        }
        for (salah in Salah.entries) {
            val start = t.prayers.first { it.key == salah.key }.time
            if (a.prayerReminders) add(AlarmEvent.PRAYER, start, extra = salah.name)
            if (a.checkIn(salah) && !state.prayerLogged(date, salah)) {
                add(AlarmEvent.PRAYER_CHECK, start.plusMinutes(checkInDelay(salah)), extra = salah.name)
            }
        }
        if (a.duaOfDay && !state.habitDone(date, Habit.DUA)) add(AlarmEvent.DUA_DAY, at(DUA_TIME), extra = Duas.ofTheDay(date).id)
        if (a.quranReminder) {
            val done = if (r != null) state.deedDone(year, day, Deed.QURAN) else state.habitDone(date, Habit.QURAN)
            if (!done) add(AlarmEvent.QURAN_DAY, t.asr.minusMinutes(QURAN_BEFORE_ASR_MIN))
        }
        if (a.friday && date.dayOfWeek == DayOfWeek.FRIDAY) add(AlarmEvent.FRIDAY, at(FRIDAY_TIME))
        if (a.adhkar) {
            if (!state.habitDone(date, Habit.MORNING)) add(AlarmEvent.ADHKAR_AM, t.sunrise.plusMinutes(ADHKAR_AM_AFTER_SUNRISE_MIN))
            if (!state.habitDone(date, Habit.EVENING)) add(AlarmEvent.ADHKAR_PM, t.maghrib.minusMinutes(ADHKAR_PM_BEFORE_MAGHRIB_MIN))
        }
        if (a.bedtime) {
            val late = t.isha.plusMinutes(BEDTIME_AFTER_ISHA_MIN)
            add(AlarmEvent.BEDTIME, maxOf(late, at(BEDTIME_EARLIEST)))
        }
        if (r != null && a.motivation) {
            add(AlarmEvent.SPARK, at(SPARK_TIME))
            if (!state.fastLogged(year, day)) add(AlarmEvent.CHECK_IN, t.iftar.plusMinutes(CHECK_IN_AFTER_IFTAR_MIN))
        }
        if (tonight != null) {
            val (p, night) = tonight
            if (a.taraweehCheck && !state.deedDone(p.hijriYear, night, Deed.TARAWEEH)) {
                add(AlarmEvent.TARAWEEH_CHECK, t.isha.plusMinutes(TARAWEEH_AFTER_ISHA_MIN), p.hijriYear, night)
            }
            if (a.lastTenNights && p.isOddLastTenNight(night)) {
                add(AlarmEvent.LAST_TEN, t.isha.minusMinutes(LAST_TEN_BEFORE_ISHA_MIN), p.hijriYear, night)
            }
        }
        return out.sortedBy { it.at }
    }

    /** Apply the daily limit: essentials always, then the most important of the rest. */
    private fun cap(all: List<PlannedAlarm>, limit: Int): DayPlan {
        if (limit <= 0) return DayPlan(all, emptyList())
        val essentials = all.filter { it.event.essential }
        val ranked = all.filterNot { it.event.essential }
            .sortedWith(compareByDescending<PlannedAlarm> { priority(it.event) }.thenBy { it.at })
        val room = (limit - essentials.size).coerceAtLeast(0)
        val kept = (essentials + ranked.take(room)).sortedBy { it.at }
        return DayPlan(kept, ranked.drop(room).sortedBy { it.at })
    }

    /** The notifications of one day under the user's limit (used by the settings preview too). */
    fun dayPlan(date: LocalDate, s: AppSettings, state: PlanState = PlanState.NONE): DayPlan {
        val c = Ctx(s)
        return cap(candidates(date, c, state), s.alarms.dailyLimit)
    }

    fun plan(now: ZonedDateTime, s: AppSettings, state: PlanState = PlanState.NONE): List<PlannedAlarm> {
        val c = Ctx(s)
        val local = now.withZoneSameInstant(c.zone)
        val today = local.toLocalDate()
        val current = RamadanCalendar.relevant(today, s)
        val periods = listOf(current, RamadanCalendar.next(current, s))
        val a = s.alarms

        val out = mutableListOf<PlannedAlarm>()
        val upcoming = (0..HORIZON_DAYS).flatMap { cap(candidates(today.plusDays(it), c, state), a.dailyLimit).kept }
            .filter { it.at.isAfter(local) }
        // AlarmManager holds one alarm per event, so book the next of each; firing re-plans the rest.
        out += upcoming.groupBy { it.event }.map { (_, list) -> list.minBy { it.at } }

        if (a.motivation) {
            val milestones = if (a.moonPrompts) COUNTDOWN_DAYS.filter { it > 1 } else COUNTDOWN_DAYS
            periods.flatMap { p ->
                milestones.map { k -> Triple(p, k, p.start.minusDays(k.toLong()).atTime(COUNTDOWN_TIME).atZone(c.zone)) }
            }.filter { it.third.isAfter(local) }
                .minByOrNull { it.third }
                ?.let { (p, k, at) -> out += PlannedAlarm(AlarmEvent.COUNTDOWN, at, p.hijriYear, 0, k.toString()) }
        }
        if (a.moonPrompts) {
            periods.filter { !(s.overrideHijriYear == it.hijriYear && s.startShift != 0) }
                .map { p -> p to c.times(p.start.minusDays(1)).maghrib.plusMinutes(MOON_AFTER_MAGHRIB_MIN) }
                .filter { it.second.isAfter(local) }
                .minByOrNull { it.second }
                ?.let { (p, at) -> out += PlannedAlarm(AlarmEvent.MOON_START, at, p.hijriYear, 0) }

            periods.filter { s.lengthFor(it.hijriYear) == null }
                .map { p -> p to c.times(p.dateOf(29)).maghrib.plusMinutes(MOON_AFTER_MAGHRIB_MIN) }
                .filter { it.second.isAfter(local) }
                .minByOrNull { it.second }
                ?.let { (p, at) -> out += PlannedAlarm(AlarmEvent.MOON_EID, at, p.hijriYear, 29) }
        }

        // TICK refreshes the widget at each boundary and re-plans everything at least daily.
        val t0 = c.times(today)
        val tick = listOf(t0.sehriEnd, t0.iftar, today.plusDays(1).atStartOfDay(c.zone))
            .map { it.plusSeconds(5) }
            .filter { it.isAfter(local) }
            .min()
        out += PlannedAlarm(AlarmEvent.TICK, tick)

        return out.sortedBy { it.at }
    }
}
