package com.ramadanrise.app.core

import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

/** Formatting shared by the UI, notifications, the widget and share images. */
object Fmt {
    private val h12 = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val h24 = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
    private val urdu: Locale = Locale.forLanguageTag("ur-PK")

    fun locale(lang: Lang): Locale = if (lang == Lang.UR) urdu else Locale.ENGLISH

    /**
     * "5:18 AM". Wrapped in invisible left-to-right marks so Urdu (right-to-left) text
     * shows "5:18 AM" rather than "AM 5:18". The marks change nothing in English.
     */
    fun time(t: ZonedDateTime, is24: Boolean): String = LRM + t.format(if (is24) h24 else h12) + LRM

    private const val LRM = "\u200E"

    fun date(d: LocalDate, lang: Lang, pattern: String = "EEE d MMM"): String =
        d.format(DateTimeFormatter.ofPattern(pattern, locale(lang)))

    /** 3:04:09 style countdown (never negative). */
    fun hms(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0)
        return "%02d:%02d:%02d".format(Locale.ENGLISH, s / 3600, (s % 3600) / 60, s % 60)
    }

    fun money(v: Double): String = "Rs " + NumberFormat.getIntegerInstance(Locale.ENGLISH).format(v.roundToLong())

    fun num(v: Long): String = NumberFormat.getIntegerInstance(Locale.ENGLISH).format(v)

    /** "Day 12" in English, "12 رمضان" in Urdu. */
    fun dayLabel(day: Int, lang: Lang): String = if (lang == Lang.UR) "$day رمضان" else "Day $day"
}
