package com.ramadanrise.app.core

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

enum class PhaseKind {
    /** Ramadan has not started yet. */
    BEFORE_RAMADAN,

    /** Night before a fast (after Iftar, or after midnight until Sehri ends). */
    NIGHT,

    /** Fasting: between Sehri end and Iftar. */
    FASTING,

    /** Evening after the last Iftar (chand raat). */
    CHAND_RAAT,

    /** The days after Ramadan (Eid week). */
    AFTER_RAMADAN,
}

enum class TargetType { RAMADAN_START, SEHRI_END, IFTAR, NONE }

data class Phase(
    val kind: PhaseKind,
    val period: RamadanPeriod,
    /** The Ramadan day (fast) this phase belongs to, when there is one. */
    val day: Int?,
    val target: ZonedDateTime?,
    val targetType: TargetType,
    /** Today's times in the selected city. */
    val today: DayTimes,
)

object PhaseEngine {
    fun phase(now: ZonedDateTime, settings: AppSettings): Phase {
        val cfg = settings.timeConfig()
        val zone = ZoneId.of(cfg.city.zone)
        val local = now.withZoneSameInstant(zone)
        val date = local.toLocalDate()
        val period = RamadanCalendar.relevant(date, settings)
        return phase(local, period) { d: LocalDate -> TimesEngine.dayTimes(cfg, d) }
    }

    fun phase(now: ZonedDateTime, period: RamadanPeriod, times: (LocalDate) -> DayTimes): Phase {
        val date = now.toLocalDate()
        val t = times(date)
        val day = period.dayOf(date)
        if (day != null) {
            return when {
                now.isBefore(t.sehriEnd) -> Phase(PhaseKind.NIGHT, period, day, t.sehriEnd, TargetType.SEHRI_END, t)
                now.isBefore(t.iftar) -> Phase(PhaseKind.FASTING, period, day, t.iftar, TargetType.IFTAR, t)
                day < period.length -> Phase(
                    PhaseKind.NIGHT, period, day + 1, times(date.plusDays(1)).sehriEnd, TargetType.SEHRI_END, t,
                )
                else -> Phase(PhaseKind.CHAND_RAAT, period, day, null, TargetType.NONE, t)
            }
        }
        if (date.isBefore(period.start)) {
            // The first night of Ramadan begins at Maghrib on the eve of the first fast.
            if (date == period.start.minusDays(1) && !now.isBefore(t.maghrib)) {
                return Phase(PhaseKind.NIGHT, period, 1, times(period.start).sehriEnd, TargetType.SEHRI_END, t)
            }
            return Phase(PhaseKind.BEFORE_RAMADAN, period, null, times(period.start).sehriEnd, TargetType.RAMADAN_START, t)
        }
        return Phase(PhaseKind.AFTER_RAMADAN, period, null, null, TargetType.NONE, t)
    }

    /** Fraction (0..1) of today's fast that has passed. */
    fun fastProgress(now: ZonedDateTime, t: DayTimes): Float {
        val total = t.iftar.toEpochSecond() - t.sehriEnd.toEpochSecond()
        if (total <= 0) return 0f
        val done = now.toEpochSecond() - t.sehriEnd.toEpochSecond()
        return (done.toFloat() / total).coerceIn(0f, 1f)
    }
}
