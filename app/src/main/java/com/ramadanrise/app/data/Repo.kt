package com.ramadanrise.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.ramadanrise.app.core.Achievement
import com.ramadanrise.app.core.Achievements
import com.ramadanrise.app.core.AlarmPrefs
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.CalcMethod
import com.ramadanrise.app.core.Content
import com.ramadanrise.app.core.Deed
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.Fiqh
import com.ramadanrise.app.core.Goals
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.Tx
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.util.Locale

/** What to show after the user logs something: a message plus any badges just earned. */
data class Celebration(
    val emoji: String,
    val title: Tx,
    val message: Tx,
    val badges: List<Achievement> = emptyList(),
    val streak: Int = 0,
    val big: Boolean = true,
)

/**
 * All saved state, in one SharedPreferences file. Settings and each year's log are exposed
 * as StateFlows so the UI, notifications and the widget always agree.
 */
object Repo {
    private lateinit var prefs: SharedPreferences
    private val _settings = MutableStateFlow(AppSettings())
    private val _logs = MutableStateFlow<Map<Int, RamadanLog>>(emptyMap())

    private val _flags = MutableStateFlow<Set<String>>(emptySet())

    val settings: StateFlow<AppSettings> get() = _settings
    val logs: StateFlow<Map<Int, RamadanLog>> get() = _logs

    /** One-off flags (checklist items done, prompts answered). Observable so cards update at once. */
    val flags: StateFlow<Set<String>> get() = _flags

    /** Called after every change. The argument is true when settings (not just logs) changed. */
    var onChange: ((settingsChanged: Boolean) -> Unit)? = null

    @Volatile
    private var ready = false

    @Synchronized
    fun init(context: Context) {
        if (ready) return
        prefs = context.applicationContext.getSharedPreferences("rise", Context.MODE_PRIVATE)
        _settings.value = loadSettings()
        _logs.value = prefs.all.entries
            .filter { it.key.startsWith("log_") }
            .mapNotNull { RamadanLog.decode(it.value as? String) }
            .associateBy { it.hijriYear }
        _flags.value = prefs.getStringSet("flags", emptySet())?.toSet() ?: emptySet()
        if (!prefs.contains(KEY_INSTALL_DAY)) prefs.edit { putLong(KEY_INSTALL_DAY, LocalDate.now().toEpochDay()) }
        ready = true
    }

    // ------------------------------------------------------------------ settings

    fun updateSettings(f: (AppSettings) -> AppSettings) {
        val old = _settings.value
        val new = f(old)
        if (new == old) return
        _settings.value = new
        saveSettings(new)
        onChange?.invoke(true)
    }

    private fun loadSettings(): AppSettings {
        val p = prefs
        val d = AppSettings()
        val deviceUrdu = Locale.getDefault().language == "ur"
        val ad = AlarmPrefs()
        val gd = Goals()
        return AppSettings(
            onboardingDone = p.getBoolean("onboarded", false),
            lang = enumOr(p.getString("lang", null), if (deviceUrdu) Lang.UR else Lang.EN),
            cityId = p.getString("city", null) ?: d.cityId,
            customLat = p.getString("lat", null)?.toDoubleOrNull(),
            customLng = p.getString("lng", null)?.toDoubleOrNull(),
            customZone = p.getString("zone", null),
            fiqh = enumOr(p.getString("fiqh", null), d.fiqh),
            methodOverride = p.getString("method", null)?.let { n -> CalcMethod.entries.firstOrNull { it.name == n } },
            sehriAdjust = p.getInt("sehriAdj", 0),
            iftarAdjust = p.getInt("iftarAdj", 0),
            overrideHijriYear = p.getInt("ovYear", 0),
            startShift = p.getInt("ovShift", 0),
            lengthOverride = p.getInt("ovLen", 0).takeIf { it == 29 || it == 30 },
            alarms = AlarmPrefs(
                sehriWake = p.getBoolean("a_wake", ad.sehriWake),
                sehriWakeMinutes = p.getInt("a_wakeMin", ad.sehriWakeMinutes),
                sehriLastCall = p.getBoolean("a_last", ad.sehriLastCall),
                iftarAlert = p.getBoolean("a_iftar", ad.iftarAlert),
                iftarCountdown = p.getBoolean("a_countdown", ad.iftarCountdown),
                prayerReminders = p.getBoolean("a_prayer", ad.prayerReminders),
                motivation = p.getBoolean("a_motiv", ad.motivation),
                everyDay = p.getBoolean("a_every", ad.everyDay),
                moonPrompts = p.getBoolean("a_moon", ad.moonPrompts),
            ),
            goals = Goals(
                fasts = p.getInt("g_fasts", gd.fasts),
                khatams = p.getInt("g_khatams", gd.khatams),
                taraweeh = p.getInt("g_taraweeh", gd.taraweeh),
                dhikrDaily = p.getInt("g_dhikr", gd.dhikrDaily),
                charityDays = p.getInt("g_charity", gd.charityDays),
            ),
        )
    }

    private fun saveSettings(s: AppSettings) = prefs.edit {
        putBoolean("onboarded", s.onboardingDone)
        putString("lang", s.lang.name)
        putString("city", s.cityId)
        putString("lat", s.customLat?.toString())
        putString("lng", s.customLng?.toString())
        putString("zone", s.customZone)
        putString("fiqh", s.fiqh.name)
        putString("method", s.methodOverride?.name)
        putInt("sehriAdj", s.sehriAdjust)
        putInt("iftarAdj", s.iftarAdjust)
        putInt("ovYear", s.overrideHijriYear)
        putInt("ovShift", s.startShift)
        putInt("ovLen", s.lengthOverride ?: 0)
        with(s.alarms) {
            putBoolean("a_wake", sehriWake)
            putInt("a_wakeMin", sehriWakeMinutes)
            putBoolean("a_last", sehriLastCall)
            putBoolean("a_iftar", iftarAlert)
            putBoolean("a_countdown", iftarCountdown)
            putBoolean("a_prayer", prayerReminders)
            putBoolean("a_motiv", motivation)
            putBoolean("a_every", everyDay)
            putBoolean("a_moon", moonPrompts)
        }
        with(s.goals) {
            putInt("g_fasts", fasts)
            putInt("g_khatams", khatams)
            putInt("g_taraweeh", taraweeh)
            putInt("g_dhikr", dhikrDaily)
            putInt("g_charity", charityDays)
        }
    }

    /** Record a moon-sighting correction for [hijriYear]: start [shift] days later, or a known [length]. */
    fun setMoonCorrection(hijriYear: Int, shift: Int? = null, length: Int? = null, clearLength: Boolean = false) {
        updateSettings { s ->
            val sameYear = s.overrideHijriYear == hijriYear
            s.copy(
                overrideHijriYear = hijriYear,
                startShift = shift ?: if (sameYear) s.startShift else 0,
                lengthOverride = when {
                    clearLength -> null
                    length != null -> length
                    sameYear -> s.lengthOverride
                    else -> null
                },
            )
        }
    }

    // ---------------------------------------------------------------------- logs

    fun log(year: Int): RamadanLog = _logs.value[year] ?: RamadanLog(year)

    /** [notify] = false for rapid updates (tasbeeh taps) that should not refresh the widget. */
    fun updateLog(year: Int, notify: Boolean = true, f: (RamadanLog) -> RamadanLog): RamadanLog {
        val old = log(year)
        val new = f(old)
        if (new != old) {
            _logs.value = _logs.value + (year to new)
            prefs.edit { putString("log_$year", new.encode()) }
            if (notify) onChange?.invoke(false)
        }
        return new
    }

    /** Mark a fast and work out what to celebrate. */
    fun markFast(year: Int, day: Int, mark: FastMark): Celebration? {
        val goals = _settings.value.goals
        val before = Achievements.unlockedIds(log(year), goals)
        val after = updateLog(year) { it.withFast(day, mark) }
        val newBadges = Achievements.all.filter { it.id in Achievements.unlockedIds(after, goals) && it.id !in before }
        return when (mark) {
            FastMark.FASTED -> Celebration(
                "🌙", Tx("MashaAllah!", "ماشاءاللہ!"),
                Content.fastCelebration(after.fastedCount, goals.fasts), newBadges, after.streak(day),
            )
            FastMark.EXCUSED -> Celebration("🤍", Tx("Excused day", "عذر والا دن"), Content.excusedMessage, newBadges, after.streak(day), big = false)
            FastMark.MISSED -> Celebration("🌱", Tx("Keep going", "ہمت نہ ہاریں"), Content.missedMessage, newBadges, 0, big = false)
            FastMark.NONE -> null
        }
    }

    /** Toggle a daily deed; returns a celebration only when a badge was just earned. */
    fun setDeed(year: Int, day: Int, deed: Deed, done: Boolean): Celebration? {
        val goals = _settings.value.goals
        val before = Achievements.unlockedIds(log(year), goals)
        val after = updateLog(year) { it.withDeed(deed, day, done) }
        val newBadges = Achievements.all.filter { it.id in Achievements.unlockedIds(after, goals) && it.id !in before }
        if (newBadges.isEmpty()) return null
        return Celebration("🏅", Tx("New badge!", "نیا بیج!"), Tx("You earned a new badge. Keep rising!", "آپ نے نیا بیج حاصل کیا۔ بلند ہوتے رہیں!"), newBadges)
    }

    /** Count dhikr. [dayKey] is the Ramadan day, or the epoch day outside Ramadan. */
    fun addDhikr(year: Int, dayKey: Int, n: Int, dailyGoal: Int, ramadanDay: Int?): Celebration? {
        var reachedGoal = false
        val goals = _settings.value.goals
        val before = Achievements.unlockedIds(log(year), goals)
        val after = updateLog(year, notify = false) { l ->
            val today = if (l.dhikrDay == dayKey) l.dhikrToday else 0
            val now = today + n
            reachedGoal = today < dailyGoal && now >= dailyGoal
            var u = l.copy(dhikrToday = now, dhikrDay = dayKey, dhikrTotal = l.dhikrTotal + n)
            if (reachedGoal && ramadanDay != null) u = u.withDeed(Deed.DHIKR, ramadanDay, true)
            u
        }
        val newBadges = Achievements.all.filter { it.id in Achievements.unlockedIds(after, goals) && it.id !in before }
        if (!reachedGoal && newBadges.isEmpty()) return null
        if (reachedGoal) onChange?.invoke(false)
        return Celebration(
            "📿", Tx("Daily dhikr goal reached!", "روزانہ ذکر کا ہدف مکمل!"),
            Tx("$dailyGoal remembrances of Allah today. Hearts find rest in His remembrance.", "آج اللہ کا $dailyGoal مرتبہ ذکر۔ دلوں کا سکون اللہ کے ذکر میں ہے۔"),
            newBadges, big = false,
        )
    }

    fun resetDhikrToday(year: Int, dayKey: Int) {
        updateLog(year, notify = false) { it.copy(dhikrToday = 0, dhikrDay = dayKey) }
    }

    // ---------------------------------------------------------------------- misc

    private const val KEY_INSTALL_DAY = "installDay"

    val installDay: Long get() = prefs.getLong(KEY_INSTALL_DAY, LocalDate.now().toEpochDay())

    fun getLong(key: String, def: Long = 0): Long = prefs.getLong(key, def)
    fun putLong(key: String, value: Long) = prefs.edit { putLong(key, value) }
    fun getInt(key: String, def: Int = 0): Int = prefs.getInt(key, def)
    fun putInt(key: String, value: Int) = prefs.edit { putInt(key, value) }
    fun getFlag(key: String): Boolean = key in _flags.value

    fun setFlag(key: String, value: Boolean = true) {
        val next = if (value) _flags.value + key else _flags.value - key
        if (next == _flags.value) return
        _flags.value = next
        prefs.edit { putStringSet("flags", next) }
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, def: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: def
}
