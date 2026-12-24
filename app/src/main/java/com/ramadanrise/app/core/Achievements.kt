package com.ramadanrise.app.core

/** A badge with visible progress, so users always see how close the next win is. */
data class Achievement(
    val id: String,
    val emoji: String,
    val title: Tx,
    val desc: Tx,
    val target: Int,
    val progress: (RamadanLog, Goals) -> Int,
) {
    fun current(log: RamadanLog, goals: Goals): Int = progress(log, goals).coerceAtMost(target)
    fun unlocked(log: RamadanLog, goals: Goals): Boolean = progress(log, goals) >= target
}

object Achievements {
    private val oddNights = listOf(21, 23, 25, 27, 29)

    val all: List<Achievement> = listOf(
        Achievement(
            "first_step", "🌱", Tx("First Step", "پہلا قدم"),
            Tx("Keep your first fast.", "اپنا پہلا روزہ رکھیں۔"), 1,
        ) { log, _ -> log.fastedCount },
        Achievement(
            "week_warrior", "🔥", Tx("Week Warrior", "ہفتے کا ہیرو"),
            Tx("Keep 7 fasts.", "7 روزے رکھیں۔"), 7,
        ) { log, _ -> log.fastedCount },
        Achievement(
            "unbroken_7", "⛓️", Tx("Unbroken 7", "مسلسل سات"),
            Tx("Reach a 7-day streak (excused days count).", "7 دن کا تسلسل (شرعی عذر والے دن بھی شامل)۔"), 7,
        ) { log, _ -> log.bestStreak() },
        Achievement(
            "halfway_hero", "🏔️", Tx("Halfway Hero", "آدھے سفر کا ہیرو"),
            Tx("Keep 15 fasts.", "15 روزے رکھیں۔"), 15,
        ) { log, _ -> log.fastedCount },
        Achievement(
            "ramadan_champion", "🏆", Tx("Ramadan Champion", "رمضان چیمپئن"),
            Tx("Complete 29 days (kept or excused).", "29 دن مکمل کریں (رکھے یا عذر کے ساتھ)۔"), 29,
        ) { log, _ -> log.completedOrExcused },
        Achievement(
            "quran_explorer", "📖", Tx("Quran Explorer", "قرآن کا مسافر"),
            Tx("Read 10 juz.", "10 پارے پڑھیں۔"), 10,
        ) { log, _ -> log.quranJuz },
        Achievement(
            "khatam", "🌟", Tx("Khatam Complete", "ختمِ قرآن"),
            Tx("Finish the whole Quran (30 juz).", "پورا قرآن ختم کریں (30 پارے)۔"), 30,
        ) { log, _ -> log.quranJuz },
        Achievement(
            "night_seeker", "🌙", Tx("Night Seeker", "شب بیدار"),
            Tx("Pray Taraweeh on 10 nights.", "10 راتیں تراویح پڑھیں۔"), 10,
        ) { log, _ -> log.deedCount(Deed.TARAWEEH) },
        Achievement(
            "last_ten", "✨", Tx("Last-Ten Striver", "آخری عشرے کا مجاہد"),
            Tx("Worship on all 5 odd nights (21-29).", "پانچوں طاق راتوں (21 تا 29) میں عبادت کریں۔"), 5,
        ) { log, _ -> oddNights.count { log.deed(Deed.TARAWEEH, it) } },
        Achievement(
            "generous_heart", "🤲", Tx("Generous Heart", "سخی دل"),
            Tx("Give charity on 10 days.", "10 دن صدقہ دیں۔"), 10,
        ) { log, _ -> log.deedCount(Deed.CHARITY) },
        Achievement(
            "dhikr_devotee", "📿", Tx("Dhikr Devotee", "ذاکر"),
            Tx("Reach 1,000 dhikr in total.", "کل 1000 ذکر مکمل کریں۔"), 1000,
        ) { log, _ -> log.dhikrTotal.coerceAtMost(Int.MAX_VALUE.toLong()).toInt() },
        Achievement(
            "challenge_accepted", "⭐", Tx("Challenge Accepted", "چیلنج قبول"),
            Tx("Complete 10 daily mini challenges.", "10 روزانہ چیلنج مکمل کریں۔"), 10,
        ) { log, _ -> log.deedCount(Deed.CHALLENGE) },
        Achievement(
            "prayer_keeper", "🕌", Tx("Prayer Keeper", "نماز کا پابند"),
            Tx("Pray all 5 prayers on 20 days.", "20 دن پانچوں نمازیں پڑھیں۔"), 20,
        ) { log, _ -> log.deedCount(Deed.PRAYERS) },
    )

    fun unlockedIds(log: RamadanLog, goals: Goals): Set<String> =
        all.filter { it.unlocked(log, goals) }.map { it.id }.toSet()

    /** The locked badge the user is closest to earning (by fraction done). */
    fun nextUp(log: RamadanLog, goals: Goals): Achievement? =
        all.filterNot { it.unlocked(log, goals) }
            .maxByOrNull { it.current(log, goals).toDouble() / it.target }
}
