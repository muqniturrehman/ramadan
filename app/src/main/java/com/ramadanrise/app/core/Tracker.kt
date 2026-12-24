package com.ramadanrise.app.core

/** What happened with one day's fast. EXCUSED (illness, travel, periods...) never breaks a streak. */
enum class FastMark(val code: Char) {
    NONE('0'), FASTED('F'), EXCUSED('E'), MISSED('M');

    companion object {
        fun of(c: Char): FastMark = entries.firstOrNull { it.code == c } ?: NONE
    }
}

/** Daily good deeds the user can check in. */
enum class Deed(val code: Char, val label: Tx, val emoji: String) {
    PRAYERS('P', Tx("5 prayers", "پانچ نمازیں"), "🕌"),
    QURAN('Q', Tx("Quran", "قرآن"), "📖"),
    TARAWEEH('T', Tx("Taraweeh", "تراویح"), "🌙"),
    DHIKR('D', Tx("Dhikr goal", "ذکر کا ہدف"), "📿"),
    CHARITY('C', Tx("Charity", "صدقہ"), "🤲"),
    CHALLENGE('H', Tx("Mini challenge", "روزانہ چیلنج"), "⭐"),
}

const val MAX_DAYS = 30

/**
 * Everything the user logged during one Ramadan. Stored as one compact string,
 * so it survives app updates without a database.
 */
data class RamadanLog(
    val hijriYear: Int,
    val fasts: List<FastMark> = List(MAX_DAYS) { FastMark.NONE },
    val deeds: Map<Deed, List<Boolean>> = Deed.entries.associateWith { List(MAX_DAYS) { false } },
    /** Quran progress in juz (30 = one khatam). */
    val quranJuz: Int = 0,
    val dhikrTotal: Long = 0,
    /** Dhikr counted on [dhikrDay] (Ramadan day, or epoch day outside Ramadan). */
    val dhikrToday: Int = 0,
    val dhikrDay: Int = 0,
    val qazaMadeUp: Int = 0,
) {
    fun fast(day: Int): FastMark = fasts.getOrElse(day - 1) { FastMark.NONE }

    fun deed(deed: Deed, day: Int): Boolean = deeds[deed]?.getOrElse(day - 1) { false } ?: false

    fun withFast(day: Int, mark: FastMark): RamadanLog {
        if (day !in 1..MAX_DAYS) return this
        return copy(fasts = fasts.toMutableList().also { it[day - 1] = mark })
    }

    fun withDeed(deed: Deed, day: Int, done: Boolean): RamadanLog {
        if (day !in 1..MAX_DAYS) return this
        val list = (deeds[deed] ?: List(MAX_DAYS) { false }).toMutableList().also { it[day - 1] = done }
        return copy(deeds = deeds + (deed to list))
    }

    val fastedCount: Int get() = fasts.count { it == FastMark.FASTED }
    val excusedCount: Int get() = fasts.count { it == FastMark.EXCUSED }
    val missedCount: Int get() = fasts.count { it == FastMark.MISSED }

    /** Fasts still to make up (qaza). */
    val owedFasts: Int get() = (excusedCount + missedCount - qazaMadeUp).coerceAtLeast(0)

    fun deedCount(deed: Deed): Int = deeds[deed]?.count { it } ?: 0

    /** Deeds (including the fast itself) checked on [day]. */
    fun checkInsOn(day: Int): Int =
        Deed.entries.count { deed(it, day) } + if (fast(day) == FastMark.FASTED) 1 else 0

    /**
     * Consecutive days, ending today (or yesterday if today is not marked yet), with a
     * fast that was kept or excused. A forgiving streak: excused days never break it.
     */
    fun streak(today: Int): Int {
        if (today < 1) return 0
        var d = today.coerceAtMost(MAX_DAYS)
        if (fast(d) == FastMark.NONE) d--
        var n = 0
        while (d >= 1 && (fast(d) == FastMark.FASTED || fast(d) == FastMark.EXCUSED)) {
            n++
            d--
        }
        return n
    }

    fun bestStreak(): Int {
        var best = 0
        var run = 0
        for (m in fasts) {
            if (m == FastMark.FASTED || m == FastMark.EXCUSED) {
                run++
                best = maxOf(best, run)
            } else {
                run = 0
            }
        }
        return best
    }

    /** Fasts kept or excused (with the intention to make them up). */
    val completedOrExcused: Int get() = fastedCount + excusedCount

    fun encode(): String = buildString {
        append("v1;").append(hijriYear).append(';')
        fasts.forEach { append(it.code) }
        Deed.entries.forEach { deed ->
            append(';').append(deed.code).append(':')
            (deeds[deed] ?: List(MAX_DAYS) { false }).forEach { append(if (it) '1' else '0') }
        }
        append(';').append(quranJuz)
        append(';').append(dhikrTotal)
        append(';').append(dhikrToday)
        append(';').append(dhikrDay)
        append(';').append(qazaMadeUp)
    }

    companion object {
        fun decode(s: String?): RamadanLog? {
            if (s.isNullOrBlank()) return null
            return try {
                val parts = s.split(';')
                if (parts[0] != "v1") return null
                val year = parts[1].toInt()
                val fasts = parts[2].padEnd(MAX_DAYS, '0').take(MAX_DAYS).map { FastMark.of(it) }
                val deeds = mutableMapOf<Deed, List<Boolean>>()
                var i = 3
                while (i < parts.size && parts[i].length > 2 && parts[i][1] == ':') {
                    val deed = Deed.entries.firstOrNull { it.code == parts[i][0] }
                    if (deed != null) {
                        deeds[deed] = parts[i].substring(2).padEnd(MAX_DAYS, '0').take(MAX_DAYS).map { it == '1' }
                    }
                    i++
                }
                Deed.entries.forEach { deeds.putIfAbsent(it, List(MAX_DAYS) { false }) }
                RamadanLog(
                    hijriYear = year,
                    fasts = fasts,
                    deeds = deeds,
                    quranJuz = parts.getOrNull(i)?.toIntOrNull() ?: 0,
                    dhikrTotal = parts.getOrNull(i + 1)?.toLongOrNull() ?: 0,
                    dhikrToday = parts.getOrNull(i + 2)?.toIntOrNull() ?: 0,
                    dhikrDay = parts.getOrNull(i + 3)?.toIntOrNull() ?: 0,
                    qazaMadeUp = parts.getOrNull(i + 4)?.toIntOrNull() ?: 0,
                )
            } catch (e: RuntimeException) {
                null
            }
        }
    }
}
