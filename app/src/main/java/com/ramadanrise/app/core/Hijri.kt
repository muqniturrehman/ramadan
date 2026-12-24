package com.ramadanrise.app.core

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** The Islamic date for display, following the same moon offset as the Ramadan calendar. */
object Hijri {
    private val months = listOf(
        Tx("Muharram", "محرم"), Tx("Safar", "صفر"), Tx("Rabi al-Awwal", "ربیع الاول"), Tx("Rabi al-Thani", "ربیع الثانی"),
        Tx("Jumada al-Ula", "جمادی الاول"), Tx("Jumada al-Akhirah", "جمادی الثانی"), Tx("Rajab", "رجب"), Tx("Sha'ban", "شعبان"),
        Tx("Ramadan", "رمضان"), Tx("Shawwal", "شوال"), Tx("Dhu al-Qa'dah", "ذوالقعدہ"), Tx("Dhu al-Hijjah", "ذوالحجہ"),
    )

    /** Day, month (1-12) and year. Inside Ramadan the app's own (moon-corrected) calendar wins. */
    fun of(date: LocalDate, s: AppSettings): Triple<Int, Int, Int>? {
        val p = RamadanCalendar.relevant(date, s)
        p.dayOf(date)?.let { return Triple(it, 9, p.hijriYear) }
        return try {
            val h = HijrahDate.from(date.minusDays(s.city().region.dayOffset.toLong()))
            Triple(h.get(ChronoField.DAY_OF_MONTH), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.YEAR))
        } catch (e: Exception) {
            null
        }
    }

    /** "12 Ramadan": the day and month, without the year. */
    fun dayMonth(date: LocalDate, s: AppSettings): String {
        val (d, m, _) = of(date, s) ?: return ""
        return "$d ${months[m - 1].get(s.lang)}"
    }

    fun format(date: LocalDate, s: AppSettings): String {
        val (d, m, y) = of(date, s) ?: return ""
        val month = months[m - 1].get(s.lang)
        return if (s.lang == Lang.UR) "$d $month $y ہجری" else "$d $month $y AH"
    }
}
