package com.ramadanrise.app.core

import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** The five daily prayers (sunrise is a time, not a prayer). */
enum class Salah(val code: Char, val key: PrayerKey) {
    FAJR('F', PrayerKey.FAJR),
    DHUHR('Z', PrayerKey.DHUHR),
    ASR('A', PrayerKey.ASR),
    MAGHRIB('M', PrayerKey.MAGHRIB),
    ISHA('I', PrayerKey.ISHA),
    ;

    val label: Tx get() = key.label

    companion object {
        fun of(key: PrayerKey): Salah? = entries.firstOrNull { it.key == key }
        fun named(name: String?): Salah? = entries.firstOrNull { it.name == name }
    }
}

/** How a prayer went. Prayed, prayed in jamaat and prayed late (qaza) all count as prayed. */
enum class PrayerMark(val code: Char, val label: Tx) {
    NONE('0', Tx("Not logged", "درج نہیں")),
    PRAYED('1', Tx("Prayed", "پڑھ لی")),
    JAMAAT('2', Tx("In jamaat", "باجماعت")),
    LATE('3', Tx("Prayed late", "قضا پڑھی")),
    MISSED('4', Tx("Missed", "رہ گئی")),
    EXCUSED('5', Tx("Excused", "عذر")),
    ;

    val prayed: Boolean get() = this == PRAYED || this == JAMAAT || this == LATE

    companion object {
        fun of(c: Char): PrayerMark = entries.firstOrNull { it.code == c } ?: NONE
        fun named(name: String?): PrayerMark? = entries.firstOrNull { it.name == name }
    }
}

/** Small daily habits tracked all year, stored as bits beside the prayers. */
enum class Habit(val bit: Int, val label: Tx, val emoji: String) {
    QURAN(1, Tx("Quran", "قرآن"), "📖"),
    MORNING(2, Tx("Morning adhkar", "صبح کے اذکار"), "🌅"),
    EVENING(4, Tx("Evening adhkar", "شام کے اذکار"), "🌆"),
    DUA(8, Tx("Dua of the day", "آج کی دعا"), "🤲"),
}

data class PrayerTotals(
    val prayed: Int = 0,
    val jamaat: Int = 0,
    val late: Int = 0,
    val fajr: Int = 0,
    val perfectDays: Int = 0,
    /** Missed prayers logged, by [Salah.ordinal]. */
    val missed: List<Int> = List(5) { 0 },
) {
    val missedTotal: Int get() = missed.sum()
}

/**
 * Year-round log of prayers and habits. One string per month, six characters a day:
 * five [PrayerMark] codes, then the day's [Habit] bits as one base-32 digit.
 * Trailing zeros are dropped, so an empty month costs nothing.
 */
data class DayBook(val months: Map<String, String> = emptyMap()) {

    fun mark(d: LocalDate, s: Salah): PrayerMark = PrayerMark.of(charAt(d, s.ordinal))

    fun day(d: LocalDate): List<PrayerMark> = Salah.entries.map { mark(d, it) }

    fun prayedOn(d: LocalDate): Int = day(d).count { it.prayed }

    /** Every prayer of [d] is prayed or excused (excused days, like periods, never break a streak). */
    fun complete(d: LocalDate): Boolean = day(d).all { it.prayed || it == PrayerMark.EXCUSED }

    fun habits(d: LocalDate): Int = Character.digit(charAt(d, HABIT_INDEX), 32).coerceAtLeast(0)

    fun has(d: LocalDate, h: Habit): Boolean = habits(d) and h.bit != 0

    fun withMark(d: LocalDate, s: Salah, m: PrayerMark): DayBook = set(d, s.ordinal, m.code)

    fun withHabit(d: LocalDate, h: Habit, on: Boolean): DayBook {
        val v = habits(d)
        val next = if (on) v or h.bit else v and h.bit.inv()
        return set(d, HABIT_INDEX, Character.forDigit(next, 32))
    }

    /** Days in a row, ending today (or yesterday while today is still open), with every prayer done. */
    fun streak(today: LocalDate): Int {
        var d = if (complete(today)) today else today.minusDays(1)
        var n = 0
        while (n < MAX_LOOKBACK && complete(d)) {
            n++
            d = d.minusDays(1)
        }
        return n
    }

    fun bestStreak(): Int {
        val keys = months.keys.sorted()
        if (keys.isEmpty()) return 0
        var d = monthOf(keys.first()).atDay(1)
        val end = monthOf(keys.last()).atEndOfMonth()
        var best = 0
        var run = 0
        while (!d.isAfter(end)) {
            if (complete(d)) {
                run++
                best = maxOf(best, run)
            } else {
                run = 0
            }
            d = d.plusDays(1)
        }
        return best
    }

    fun totals(): PrayerTotals {
        var prayed = 0
        var jamaat = 0
        var late = 0
        var fajr = 0
        var perfect = 0
        val missed = IntArray(5)
        for ((key, s) in months) {
            val ym = monthOf(key)
            for (dom in 1..ym.lengthOfMonth()) {
                val base = (dom - 1) * PER_DAY
                if (base >= s.length) break
                var done = 0
                for (i in 0 until 5) {
                    val m = PrayerMark.of(s.getOrElse(base + i) { '0' })
                    if (m.prayed) {
                        prayed++
                        done++
                        if (i == Salah.FAJR.ordinal) fajr++
                    }
                    if (m == PrayerMark.JAMAAT) jamaat++
                    if (m == PrayerMark.LATE) late++
                    if (m == PrayerMark.MISSED) missed[i]++
                }
                if (done == 5) perfect++
            }
        }
        return PrayerTotals(prayed, jamaat, late, fajr, perfect, missed.toList())
    }

    private fun charAt(d: LocalDate, i: Int): Char {
        val m = months[key(d)] ?: return '0'
        return m.getOrElse((d.dayOfMonth - 1) * PER_DAY + i) { '0' }
    }

    private fun set(d: LocalDate, i: Int, c: Char): DayBook {
        val k = key(d)
        val chars = (months[k] ?: "").padEnd(31 * PER_DAY, '0').toCharArray()
        chars[(d.dayOfMonth - 1) * PER_DAY + i] = c
        val s = String(chars).trimEnd('0')
        return DayBook(if (s.isEmpty()) months - k else months + (k to s))
    }

    companion object {
        const val PER_DAY = 6
        const val HABIT_INDEX = 5
        private const val MAX_LOOKBACK = 3660

        fun key(d: LocalDate): String = String.format(Locale.ROOT, "%04d_%02d", d.year, d.monthValue)

        fun monthOf(key: String): YearMonth = YearMonth.of(key.substring(0, 4).toInt(), key.substring(5, 7).toInt())

        fun isKey(key: String): Boolean = key.length == 7 && key[4] == '_' && key.substring(0, 4).all(Char::isDigit) && key.substring(5).all(Char::isDigit)
    }
}

/**
 * Prayers to make up (qaza), per [Salah]: the user's own estimate of older missed prayers,
 * plus missed prayers logged in the app, minus those made up since.
 */
data class Qaza(val estimate: List<Int> = List(5) { 0 }, val madeUp: List<Int> = List(5) { 0 }) {
    fun owed(s: Salah, totals: PrayerTotals): Int =
        (estimate[s.ordinal] + totals.missed[s.ordinal] - madeUp[s.ordinal]).coerceAtLeast(0)

    fun owedTotal(totals: PrayerTotals): Int = Salah.entries.sumOf { owed(it, totals) }

    fun withEstimate(s: Salah, n: Int): Qaza = copy(estimate = estimate.toMutableList().also { it[s.ordinal] = n.coerceIn(0, 99_999) })

    fun withMadeUp(s: Salah, n: Int): Qaza = copy(madeUp = madeUp.toMutableList().also { it[s.ordinal] = n.coerceIn(0, 99_999) })

    fun encode(): String = estimate.joinToString(",") + ";" + madeUp.joinToString(",")

    companion object {
        fun decode(s: String?): Qaza {
            if (s.isNullOrBlank()) return Qaza()
            val parts = s.split(';')
            fun list(p: String?): List<Int> {
                val v = p?.split(',')?.map { it.toIntOrNull() ?: 0 } ?: emptyList()
                return List(5) { v.getOrElse(it) { 0 } }
            }
            return Qaza(list(parts.getOrNull(0)), list(parts.getOrNull(1)))
        }
    }
}
