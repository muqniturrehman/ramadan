package com.ramadanrise.app.core

import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.Date

enum class PrayerKey(val label: Tx) {
    FAJR(Tx("Fajr", "فجر")),
    SUNRISE(Tx("Sunrise", "طلوعِ آفتاب")),
    DHUHR(Tx("Dhuhr", "ظہر")),
    ASR(Tx("Asr", "عصر")),
    MAGHRIB(Tx("Maghrib", "مغرب")),
    ISHA(Tx("Isha", "عشاء")),
}

data class PrayerSlot(val key: PrayerKey, val time: ZonedDateTime)

data class TimeConfig(
    val city: City,
    val fiqh: Fiqh,
    val method: CalcMethod,
    val sehriAdjust: Int = 0,
    val iftarAdjust: Int = 0,
)

data class DayTimes(
    val date: LocalDate,
    val fajr: ZonedDateTime,
    val sunrise: ZonedDateTime,
    val dhuhr: ZonedDateTime,
    val asr: ZonedDateTime,
    val maghrib: ZonedDateTime,
    val isha: ZonedDateTime,
    /** Last moment to eat (imsak). */
    val sehriEnd: ZonedDateTime,
    /** Time to break the fast. */
    val iftar: ZonedDateTime,
) {
    val prayers: List<PrayerSlot>
        get() = listOf(
            PrayerSlot(PrayerKey.FAJR, fajr),
            PrayerSlot(PrayerKey.SUNRISE, sunrise),
            PrayerSlot(PrayerKey.DHUHR, dhuhr),
            PrayerSlot(PrayerKey.ASR, asr),
            PrayerSlot(PrayerKey.MAGHRIB, maghrib),
            PrayerSlot(PrayerKey.ISHA, isha),
        )
}

/**
 * Sehri/Iftar and prayer times, computed offline with the Adhan library.
 *
 * Calibration (see TimesEngineTest): with the Karachi method, Sehri = Fajr - 1 min and
 * Iftar = sunset + 1 min reproduce Dawn's published Ramazan 2026 Hanafi timetables for
 * Islamabad, Karachi and Quetta exactly and Lahore within 2 minutes (on the safe side).
 */
object TimesEngine {
    const val SEHRI_SAFETY_MIN = 1L
    const val IFTAR_SAFETY_MIN = 1L

    fun dayTimes(cfg: TimeConfig, date: LocalDate): DayTimes {
        val params = cfg.method.adhan.parameters
        params.madhab = if (cfg.fiqh == Fiqh.HANAFI) Madhab.HANAFI else Madhab.SHAFI
        val pt = PrayerTimes(
            Coordinates(cfg.city.lat, cfg.city.lng),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            params,
        )
        val zone = ZoneId.of(cfg.city.zone)
        // Adhan rounds to the minute but leaks the current clock's milliseconds; drop them
        // so the same day always yields equal values.
        fun z(d: Date): ZonedDateTime = d.toInstant().atZone(zone).truncatedTo(ChronoUnit.MINUTES)

        val fajr = z(pt.fajr)
        var maghrib = z(pt.maghrib)
        var sehri = fajr.minusMinutes(SEHRI_SAFETY_MIN)
        var iftar = maghrib.plusMinutes(IFTAR_SAFETY_MIN)
        if (cfg.fiqh == Fiqh.JAFARIA) {
            sehri = sehri.plusMinutes(cfg.city.jafariaSehriOffset.toLong())
            iftar = iftar.plusMinutes(cfg.city.jafariaIftarOffset.toLong())
            maghrib = iftar
        }
        sehri = sehri.plusMinutes(cfg.sehriAdjust.toLong())
        iftar = iftar.plusMinutes(cfg.iftarAdjust.toLong())

        return DayTimes(
            date = date,
            fajr = fajr,
            sunrise = z(pt.sunrise),
            dhuhr = z(pt.dhuhr),
            asr = z(pt.asr),
            maghrib = maghrib,
            isha = z(pt.isha),
            sehriEnd = sehri,
            iftar = iftar,
        )
    }

    /** The next prayer after [now] (looks into tomorrow after Isha). Sunrise is skipped. */
    fun nextPrayer(cfg: TimeConfig, now: ZonedDateTime): PrayerSlot {
        val zone = ZoneId.of(cfg.city.zone)
        val local = now.withZoneSameInstant(zone)
        val today = dayTimes(cfg, local.toLocalDate()).prayers.filter { it.key != PrayerKey.SUNRISE }
        return today.firstOrNull { it.time.isAfter(local) }
            ?: dayTimes(cfg, local.toLocalDate().plusDays(1)).prayers.first()
    }
}
