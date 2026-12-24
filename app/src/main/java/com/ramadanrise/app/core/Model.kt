package com.ramadanrise.app.core

import com.batoulapps.adhan.CalculationMethod

/** App language. Urdu switches the whole layout to right-to-left. */
enum class Lang { EN, UR }

/** A bilingual piece of text (English + Urdu). */
data class Tx(val en: String, val ur: String) {
    fun get(lang: Lang): String = if (lang == Lang.UR) ur else en
}

/** School of thought for Sehri/Iftar timings (Pakistan publishes both). */
enum class Fiqh(val label: Tx, val note: Tx) {
    HANAFI(
        Tx("Hanafi", "حنفی"),
        Tx("Standard timings used by most of Pakistan.", "پاکستان میں زیادہ تر استعمال ہونے والے اوقات۔"),
    ),
    JAFARIA(
        Tx("Jafaria", "جعفریہ"),
        Tx(
            "Sehri about 10 minutes earlier and Iftar about 10 minutes later (13 in Karachi, 18 in Quetta), as in Pakistan's published Fiqh-e-Jafaria tables.",
            "سحری تقریباً 10 منٹ پہلے اور افطار تقریباً 10 منٹ بعد (کراچی میں 13، کوئٹہ میں 18)، جیسا کہ فقہ جعفریہ کے شائع شدہ اوقات میں ہے۔",
        ),
    ),
}

/** Astronomical calculation conventions, mapped onto the Adhan library. */
enum class CalcMethod(val adhan: CalculationMethod, val label: Tx) {
    KARACHI(CalculationMethod.KARACHI, Tx("University of Islamic Sciences, Karachi", "جامعۃ العلوم الاسلامیہ، کراچی")),
    MWL(CalculationMethod.MUSLIM_WORLD_LEAGUE, Tx("Muslim World League", "مسلم ورلڈ لیگ")),
    UMM_AL_QURA(CalculationMethod.UMM_AL_QURA, Tx("Umm al-Qura, Makkah", "ام القریٰ، مکہ")),
    DUBAI(CalculationMethod.DUBAI, Tx("Dubai (UAE)", "دبئی (امارات)")),
    QATAR(CalculationMethod.QATAR, Tx("Qatar", "قطر")),
    KUWAIT(CalculationMethod.KUWAIT, Tx("Kuwait", "کویت")),
    MOONSIGHTING(CalculationMethod.MOON_SIGHTING_COMMITTEE, Tx("Moonsighting Committee (UK)", "مون سائٹنگ کمیٹی (برطانیہ)")),
    ISNA(CalculationMethod.NORTH_AMERICA, Tx("ISNA (North America)", "اسنا (شمالی امریکہ)")),
    SINGAPORE(CalculationMethod.SINGAPORE, Tx("Singapore / Malaysia", "سنگاپور / ملائیشیا")),
    EGYPT(CalculationMethod.EGYPTIAN, Tx("Egyptian General Authority", "مصری جنرل اتھارٹی")),
}

/**
 * When Ramadan starts relative to the Umm al-Qura (Saudi) calendar.
 * Pakistan, India and Bangladesh usually start one day later (2025 and 2026 both did).
 */
enum class Region(val dayOffset: Int) { SOUTH_ASIA(1), ARABIA_AND_WEST(0) }

/** Personal Ramadan goals chosen during onboarding. */
data class Goals(
    val fasts: Int = 30,
    val khatams: Int = 1,
    val taraweeh: Int = 30,
    val dhikrDaily: Int = 100,
    val charityDays: Int = 10,
) {
    /** 0 khatams means "at least 10 juz" for people starting small. */
    val quranJuzTarget: Int get() = if (khatams <= 0) 10 else khatams * 30
}

/** Reminder preferences. */
data class AlarmPrefs(
    val sehriWake: Boolean = true,
    val sehriWakeMinutes: Int = 45,
    val sehriLastCall: Boolean = true,
    val iftarAlert: Boolean = true,
    val iftarCountdown: Boolean = true,
    val prayerReminders: Boolean = false,
    val motivation: Boolean = true,
    /** Also ring Sehri/Iftar outside Ramadan (Shawwal, Mondays/Thursdays...). */
    val everyDay: Boolean = false,
    /** Ask "was the moon sighted?" on the evenings that decide the start and Eid. */
    val moonPrompts: Boolean = true,
)

/** Everything the user can configure. */
data class AppSettings(
    val onboardingDone: Boolean = false,
    val lang: Lang = Lang.EN,
    val cityId: String = "lahore",
    val customLat: Double? = null,
    val customLng: Double? = null,
    val customZone: String? = null,
    val fiqh: Fiqh = Fiqh.HANAFI,
    val methodOverride: CalcMethod? = null,
    val sehriAdjust: Int = 0,
    val iftarAdjust: Int = 0,
    /** Moon-sighting corrections, valid only for [overrideHijriYear]. */
    val overrideHijriYear: Int = 0,
    val startShift: Int = 0,
    val lengthOverride: Int? = null,
    val alarms: AlarmPrefs = AlarmPrefs(),
    val goals: Goals = Goals(),
) {
    fun city(): City {
        if (cityId == Cities.GPS_ID && customLat != null && customLng != null) {
            return Cities.custom(customLat, customLng, customZone)
        }
        return Cities.byId(cityId) ?: Cities.default
    }

    fun method(): CalcMethod = methodOverride ?: city().method

    fun timeConfig(): TimeConfig = TimeConfig(city(), fiqh, method(), sehriAdjust, iftarAdjust)

    fun shiftFor(hijriYear: Int): Int = if (hijriYear == overrideHijriYear) startShift else 0

    fun lengthFor(hijriYear: Int): Int? = if (hijriYear == overrideHijriYear) lengthOverride else null
}
