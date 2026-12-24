package com.ramadanrise.app.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * What one person shares with a group: points, a streak and fasts kept. Nothing day by day, and nothing that
 * tells an excused day from a kept one: excused fasts and prayers (illness, travel, periods) score exactly like
 * kept ones, so a board can never show why someone stepped back.
 */
data class Standing(
    /** Points since the start of this Ramadan. */
    val points: Int,
    /** Points this week (Monday to Sunday), year-round. */
    val week: Int,
    /** Which week [week] counts, e.g. "2027-W08"; a member who has not synced this week shows 0. */
    val weekKey: String,
    /** Days in a row with all five prayers (excused ones count). */
    val streak: Int,
    /** Fasts kept this Ramadan (excused ones count). */
    val fasts: Int,
)

object GroupScore {
    const val FAST = 10
    const val PRAYER = 2
    const val JAMAAT = 3
    const val LATE = 1
    const val TARAWEEH = 3
    const val QURAN = 3
    const val CHARITY = 2
    const val DHIKR = 1
    const val CHALLENGE = 1

    /** The most a day can score, for checks on the server. */
    const val DAY_MAX = FAST + 5 * JAMAAT + TARAWEEH + QURAN + CHARITY + DHIKR + CHALLENGE

    fun prayer(m: PrayerMark): Int = when (m) {
        PrayerMark.PRAYED, PrayerMark.EXCUSED -> PRAYER
        PrayerMark.JAMAAT -> JAMAAT
        PrayerMark.LATE -> LATE
        PrayerMark.MISSED, PrayerMark.NONE -> 0
    }

    fun fast(m: FastMark): Int = if (m == FastMark.FASTED || m == FastMark.EXCUSED) FAST else 0

    /** Ramadan deeds of [day]. The "5 prayers" deed is left out: prayers score from the prayer log. */
    fun deeds(log: RamadanLog, day: Int): Int =
        (if (log.deed(Deed.TARAWEEH, day)) TARAWEEH else 0) +
            (if (log.deed(Deed.QURAN, day)) QURAN else 0) +
            (if (log.deed(Deed.CHARITY, day)) CHARITY else 0) +
            (if (log.deed(Deed.DHIKR, day)) DHIKR else 0) +
            (if (log.deed(Deed.CHALLENGE, day)) CHALLENGE else 0)

    /** Everything [date] scores: its five prayers and, in Ramadan, the fast and the deeds. */
    fun day(date: LocalDate, book: DayBook, log: RamadanLog, period: RamadanPeriod): Int {
        val prayers = book.day(date).sumOf { prayer(it) }
        val rd = period.dayOf(date)?.takeIf { period.hijriYear == log.hijriYear } ?: return prayers
        return prayers + fast(log.fast(rd)) + deeds(log, rd)
    }

    fun weekKey(d: LocalDate): String =
        String.format(Locale.ROOT, "%d-W%02d", d.get(IsoFields.WEEK_BASED_YEAR), d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))

    fun standing(today: LocalDate, book: DayBook, log: RamadanLog, period: RamadanPeriod): Standing {
        var points = 0
        if (!today.isBefore(period.start)) {
            var d = period.start
            val end = minOf(today, period.lastDay)
            while (!d.isAfter(end)) {
                points += day(d, book, log, period)
                d = d.plusDays(1)
            }
        }
        var week = 0
        var d = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        while (!d.isAfter(today)) {
            week += day(d, book, log, period)
            d = d.plusDays(1)
        }
        val today1 = period.dayOf(today)
        val fasts = if (period.hijriYear == log.hijriYear) log.completedOrExcused else 0
        return Standing(
            points = points,
            week = week,
            weekKey = weekKey(today),
            streak = book.streak(today),
            fasts = if (today1 == null && today.isBefore(period.start)) 0 else fasts,
        )
    }
}
