package com.ramadanrise.app.core

/** Badge levels. Every badge has four thresholds, one per tier. */
enum class Tier(val label: Tx, val argb: Long) {
    BRONZE(Tx("Bronze", "کانسی"), 0xFFE0A070),
    SILVER(Tx("Silver", "چاندی"), 0xFFC9D3EA),
    GOLD(Tx("Gold", "سونا"), 0xFFF5C451),
    DIAMOND(Tx("Diamond", "ہیرا"), 0xFF8BE3FF),
}

/** What badges and certificates are measured on: this Ramadan's log plus lifetime prayers and duas. */
data class BadgeStats(
    val fasted: Int = 0,
    val keptOrExcused: Int = 0,
    val bestFastStreak: Int = 0,
    val quranJuz: Int = 0,
    val taraweeh: Int = 0,
    val charityDays: Int = 0,
    val challenges: Int = 0,
    val oddNights: Int = 0,
    val dhikr: Long = 0,
    val prayed: Int = 0,
    val jamaat: Int = 0,
    val fajr: Int = 0,
    val perfectDays: Int = 0,
    val bestPrayerStreak: Int = 0,
    val duasKnown: Int = 0,
    val duasRecited: Int = 0,
) {
    companion object {
        /** Taraweeh of night n is stored on day n (the fast that follows it). */
        val ODD_NIGHTS = listOf(21, 23, 25, 27, 29)

        fun of(log: RamadanLog, book: DayBook, duaCounts: Map<String, Int>): BadgeStats {
            val t = book.totals()
            return BadgeStats(
                fasted = log.fastedCount,
                keptOrExcused = log.completedOrExcused,
                bestFastStreak = log.bestStreak(),
                quranJuz = log.quranJuz,
                taraweeh = log.deedCount(Deed.TARAWEEH),
                charityDays = log.deedCount(Deed.CHARITY),
                challenges = log.deedCount(Deed.CHALLENGE),
                oddNights = ODD_NIGHTS.count { log.deed(Deed.TARAWEEH, it) },
                dhikr = log.dhikrTotal,
                prayed = t.prayed,
                jamaat = t.jamaat,
                fajr = t.fajr,
                perfectDays = t.perfectDays,
                bestPrayerStreak = book.bestStreak(),
                duasKnown = duaCounts.count { it.value > 0 },
                duasRecited = duaCounts.values.sum(),
            )
        }
    }
}

data class Badge(
    val id: String,
    val emoji: String,
    val title: Tx,
    /** What is counted, e.g. "fasts kept this Ramadan". */
    val measure: Tx,
    /** Thresholds for bronze, silver, gold and diamond. */
    val tiers: List<Int>,
    /** Ramadan badges start again each Ramadan; the others count for life. */
    val ramadan: Boolean,
    val metric: (BadgeStats) -> Long,
) {
    fun value(s: BadgeStats): Long = metric(s)

    /** 0 = not earned yet, 1..4 = bronze..diamond. */
    fun level(s: BadgeStats): Int = tiers.count { value(s) >= it }

    fun tier(s: BadgeStats): Tier? = level(s).takeIf { it > 0 }?.let { Tier.entries[it - 1] }

    fun nextTarget(s: BadgeStats): Int? = tiers.getOrNull(level(s))

    fun nextTier(s: BadgeStats): Tier? = Tier.entries.getOrNull(level(s))

    /** Progress from the last tier earned to the next one. */
    fun progress(s: BadgeStats): Float {
        val l = level(s)
        val next = tiers.getOrNull(l) ?: return 1f
        val prev = if (l == 0) 0 else tiers[l - 1]
        return ((value(s) - prev).toFloat() / (next - prev)).coerceIn(0f, 1f)
    }
}

data class BadgeUnlock(val badge: Badge, val tier: Tier)

object Badges {
    private fun b(id: String, emoji: String, en: String, ur: String, mEn: String, mUr: String, tiers: List<Int>, ramadan: Boolean, metric: (BadgeStats) -> Long) =
        Badge(id, emoji, Tx(en, ur), Tx(mEn, mUr), tiers, ramadan, metric)

    val all: List<Badge> = listOf(
        b("fasts", "🌙", "Faster", "روزہ دار", "fasts kept this Ramadan", "اس رمضان رکھے گئے روزے", listOf(1, 10, 20, 29), true) { it.fasted.toLong() },
        b("streak", "🔥", "Unbroken", "مسلسل", "days in a row (excused days count)", "مسلسل دن (عذر والے دن شامل)", listOf(3, 7, 15, 29), true) { it.bestFastStreak.toLong() },
        b("quran", "📖", "Quran Companion", "قرآن کا ساتھی", "juz read this Ramadan", "اس رمضان پڑھے گئے پارے", listOf(3, 10, 20, 30), true) { it.quranJuz.toLong() },
        b("taraweeh", "🌃", "Night Prayer", "قیام اللیل", "nights of Taraweeh", "تراویح کی راتیں", listOf(3, 10, 20, 29), true) { it.taraweeh.toLong() },
        b("qadr", "✨", "Qadr Seeker", "شبِ قدر کا متلاشی", "odd nights of the last ten in worship", "آخری عشرے کی طاق راتوں میں عبادت", listOf(1, 3, 4, 5), true) { it.oddNights.toLong() },
        b("charity", "🤲", "Generous Heart", "سخی دل", "days of charity", "صدقے کے دن", listOf(1, 5, 10, 20), true) { it.charityDays.toLong() },
        b("challenges", "⭐", "Challenge Accepted", "چیلنج قبول", "daily challenges done", "مکمل کیے گئے روزانہ چیلنج", listOf(3, 10, 20, 29), true) { it.challenges.toLong() },
        b("dhikr", "📿", "Remembrance", "ذاکر", "dhikr counted", "شمار کیا گیا ذکر", listOf(100, 1000, 5000, 10000), true) { it.dhikr },
        b("prayers", "🕌", "Steadfast in Salah", "نماز کا پابند", "prayers prayed", "پڑھی گئی نمازیں", listOf(5, 100, 500, 2000), false) { it.prayed.toLong() },
        b("perfect", "💯", "Perfect Days", "مکمل دن", "days with all five prayers", "پانچوں نمازوں والے دن", listOf(1, 7, 30, 100), false) { it.perfectDays.toLong() },
        b("salah_streak", "🔗", "Salah Streak", "نمازوں کا تسلسل", "days in a row with all five prayers", "مسلسل دن جن میں پانچوں نمازیں پڑھیں", listOf(3, 7, 40, 100), false) { it.bestPrayerStreak.toLong() },
        b("fajr", "🌄", "Fajr Warrior", "فجر کا مجاہد", "Fajr prayers", "فجر کی نمازیں", listOf(1, 10, 40, 100), false) { it.fajr.toLong() },
        b("jamaat", "🤝", "Jamaat", "باجماعت", "prayers in jamaat", "باجماعت نمازیں", listOf(1, 10, 40, 150), false) { it.jamaat.toLong() },
        b("duas_known", "📜", "Dua Learner", "دعائیں سیکھنے والا", "different duas recited", "پڑھی گئی مختلف دعائیں", listOf(1, 5, 15, 30), false) { it.duasKnown.toLong() },
        b("duas_recited", "🌟", "Devoted", "باقاعدہ", "duas and adhkar recited", "پڑھی گئی دعائیں اور اذکار", listOf(10, 50, 200, 500), false) { it.duasRecited.toLong() },
    )

    fun byId(id: String): Badge? = all.firstOrNull { it.id == id }

    /** Tiers earned between [before] and [after], highest tier per badge. */
    fun newlyEarned(before: BadgeStats, after: BadgeStats): List<BadgeUnlock> = all.mapNotNull { b ->
        val a = b.level(after)
        if (a > b.level(before)) BadgeUnlock(b, Tier.entries[a - 1]) else null
    }

    /** Tiers earned across all badges (out of [maxTiers]). */
    fun tiersEarned(s: BadgeStats): Int = all.sumOf { it.level(s) }

    val maxTiers: Int get() = all.size * Tier.entries.size

    /** The unfinished badge closest to its next tier. */
    fun nextUp(s: BadgeStats): Badge? = all.filter { it.level(s) < it.tiers.size }.maxByOrNull { it.progress(s) }
}

/** Shareable certificates for the big milestones. */
enum class Certificate(val emoji: String, val title: Tx, val achievement: Tx, val requirement: Tx) {
    RAMADAN(
        "🌙", Tx("Ramadan Completed", "تکمیلِ رمضان"),
        Tx("completed the fasts of Ramadan {year} AH", "نے رمضان {year} ہجری کے روزے مکمل کیے"),
        Tx("Log every day of Ramadan as fasted or excused.", "رمضان کا ہر دن رکھا یا عذر کے ساتھ درج کریں۔"),
    ),
    KHATAM(
        "📖", Tx("Khatm al-Quran", "ختمِ قرآن"),
        Tx("completed a full reading of the Holy Quran in Ramadan {year} AH", "نے رمضان {year} ہجری میں قرآنِ مجید مکمل پڑھا"),
        Tx("Read all 30 juz this Ramadan.", "اس رمضان تمام 30 پارے پڑھیں۔"),
    ),
    TARAWEEH(
        "🌃", Tx("Taraweeh Every Night", "ہر رات تراویح"),
        Tx("prayed Taraweeh every night of Ramadan {year} AH", "نے رمضان {year} ہجری کی ہر رات تراویح پڑھی"),
        Tx("Pray Taraweeh on every night of Ramadan.", "رمضان کی ہر رات تراویح پڑھیں۔"),
    ),
    QADR(
        "✨", Tx("Seeker of Laylatul Qadr", "شبِ قدر کا متلاشی"),
        Tx("worshipped on all five odd nights of the last ten of Ramadan {year} AH", "نے رمضان {year} ہجری کے آخری عشرے کی پانچوں طاق راتوں میں عبادت کی"),
        Tx("Worship on all five odd nights (21, 23, 25, 27, 29).", "پانچوں طاق راتوں (21، 23، 25، 27، 29) میں عبادت کریں۔"),
    ),
    SALAH_40(
        "🕌", Tx("40 Days of Salah", "چالیس دن نماز"),
        Tx("prayed all five daily prayers for 40 days in a row", "نے مسلسل 40 دن پانچوں نمازیں ادا کیں"),
        Tx("Pray all five prayers 40 days in a row.", "مسلسل 40 دن پانچوں نمازیں پڑھیں۔"),
    ),
    ;

    /** Progress as (done, needed). */
    fun progress(s: BadgeStats, monthLength: Int): Pair<Int, Int> = when (this) {
        RAMADAN -> s.keptOrExcused to monthLength
        KHATAM -> s.quranJuz to 30
        TARAWEEH -> s.taraweeh to monthLength
        QADR -> s.oddNights to 5
        SALAH_40 -> s.bestPrayerStreak to 40
    }

    fun unlocked(s: BadgeStats, monthLength: Int): Boolean = progress(s, monthLength).let { it.first >= it.second }
}
