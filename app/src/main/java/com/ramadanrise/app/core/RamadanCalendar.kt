package com.ramadanrise.app.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One Ramadan: [start] is the date of the first fast, [length] is 29 or 30. */
data class RamadanPeriod(val hijriYear: Int, val start: LocalDate, val length: Int) {
    val lastDay: LocalDate get() = start.plusDays(length - 1L)
    val eid: LocalDate get() = lastDay.plusDays(1)

    /** 1-based Ramadan day for [date], or null outside Ramadan. */
    fun dayOf(date: LocalDate): Int? {
        val d = ChronoUnit.DAYS.between(start, date).toInt() + 1
        return if (d in 1..length) d else null
    }

    fun dateOf(day: Int): LocalDate = start.plusDays(day - 1L)

    fun daysUntilStart(today: LocalDate): Long = ChronoUnit.DAYS.between(today, start)

    /** 1 = Mercy, 2 = Forgiveness, 3 = Freedom from the Fire. */
    fun ashraOf(day: Int): Int = ((day - 1) / 10 + 1).coerceIn(1, 3)

    /**
     * The night after Ramadan day [day] is night `day + 1` (Islamic nights come before
     * their day). Odd nights of the last ten are 21, 23, 25, 27 and 29.
     */
    fun nightAfter(day: Int): Int = day + 1

    fun isOddLastTenNight(night: Int): Boolean = night in 21..29 && night % 2 == 1
}

object RamadanCalendar {
    /**
     * 1 Ramadan by the Umm al-Qura calendar (Saudi Arabia). Generated with Java's
     * HijrahDate (Umm al-Qura data) and checked against 2026 (Saudi 18 Feb, Pakistan
     * 19 Feb) and the expected 2027 dates (Saudi 8 Feb, Pakistan 9 Feb).
     */
    private val ummAlQura: Map<Int, Pair<LocalDate, Int>> = linkedMapOf(
        1446 to (LocalDate.of(2025, 3, 1) to 29),
        1447 to (LocalDate.of(2026, 2, 18) to 30),
        1448 to (LocalDate.of(2027, 2, 8) to 29),
        1449 to (LocalDate.of(2028, 1, 28) to 29),
        1450 to (LocalDate.of(2029, 1, 16) to 29),
        1451 to (LocalDate.of(2030, 1, 5) to 30),
        1452 to (LocalDate.of(2030, 12, 26) to 29),
        1453 to (LocalDate.of(2031, 12, 16) to 29),
        1454 to (LocalDate.of(2032, 12, 4) to 30),
        1455 to (LocalDate.of(2033, 11, 23) to 30),
        1456 to (LocalDate.of(2034, 11, 12) to 30),
        1457 to (LocalDate.of(2035, 11, 1) to 30),
    )

    private const val LUNAR_YEAR_DAYS = 354.36707

    private fun baseStart(hijriYear: Int): Pair<LocalDate, Int> {
        ummAlQura[hijriYear]?.let { return it }
        // Outside the table: step whole lunar years from the last known entry.
        val lastYear = ummAlQura.keys.max()
        val (lastDate, _) = ummAlQura.getValue(lastYear)
        val days = Math.round((hijriYear - lastYear) * LUNAR_YEAR_DAYS)
        return lastDate.plusDays(days) to 30
    }

    fun period(hijriYear: Int, region: Region, startShift: Int = 0, lengthOverride: Int? = null): RamadanPeriod {
        val (base, uqLength) = baseStart(hijriYear)
        val start = base.plusDays((region.dayOffset + startShift).toLong())
        // South Asia follows local moon sighting: assume 30 until the Eid moon is reported.
        val length = lengthOverride ?: if (region == Region.ARABIA_AND_WEST) uqLength else 30
        return RamadanPeriod(hijriYear, start, length)
    }

    /**
     * The Ramadan the app should focus on: the one in progress, or the one that ended
     * less than [eidDays] days ago, otherwise the next one.
     */
    fun relevant(today: LocalDate, settings: AppSettings, eidDays: Int = 7): RamadanPeriod {
        val region = settings.city().region
        var year = ummAlQura.keys.min()
        while (true) {
            val p = period(year, region, settings.shiftFor(year), settings.lengthFor(year))
            if (!today.isAfter(p.eid.plusDays(eidDays - 1L))) return p
            year++
        }
    }

    /** The Ramadan after [period] (used for the "next Ramadan" countdown). */
    fun next(period: RamadanPeriod, settings: AppSettings): RamadanPeriod {
        val y = period.hijriYear + 1
        return period(y, settings.city().region, settings.shiftFor(y), settings.lengthFor(y))
    }
}
