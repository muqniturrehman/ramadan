package com.ramadanrise.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.ramadanrise.app.BuildConfig
import com.ramadanrise.app.core.AppClock
import com.ramadanrise.app.core.AlarmPrefs
import com.ramadanrise.app.core.BadgeStats
import com.ramadanrise.app.core.BadgeUnlock
import com.ramadanrise.app.core.Badges
import com.ramadanrise.app.core.DayBook
import com.ramadanrise.app.core.Duas
import com.ramadanrise.app.core.Habit
import com.ramadanrise.app.core.PlanState
import com.ramadanrise.app.core.PrayerMark
import com.ramadanrise.app.core.Qaza
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.CalcMethod
import com.ramadanrise.app.core.Content
import com.ramadanrise.app.core.Deed
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.Fiqh
import com.ramadanrise.app.core.Goals
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.TasbeehPrefs
import com.ramadanrise.app.core.TasbeehState
import com.ramadanrise.app.core.Tx
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.util.Locale

/** What to show after the user logs something: a message plus any badges just earned. */
/** What a celebration is for: it picks the picture (a lantern, five lanterns, a medal...). */
enum class MomentKind { FAST, EXCUSED, MISSED, PERFECT, BADGE, DHIKR, QURAN, WELCOME }

data class Celebration(
    val emoji: String,
    val title: Tx,
    val message: Tx,
    val badges: List<BadgeUnlock> = emptyList(),
    val streak: Int = 0,
    val big: Boolean = true,
    val kind: MomentKind = MomentKind.BADGE,
    /** For a fast: its Ramadan day, how many days are lit so far (fasted or excused), and the month's length. */
    val day: Int = 0,
    val lit: Int = 0,
    val length: Int = 30,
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
    private val _testOffset = MutableStateFlow(0L)
    private val _book = MutableStateFlow(DayBook())
    private val _qaza = MutableStateFlow(Qaza())
    private val _duaCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val _favDuas = MutableStateFlow<Set<String>>(emptySet())
    private val _tasbeeh = MutableStateFlow(TasbeehState())
    private val _tasbeehPrefs = MutableStateFlow(TasbeehPrefs())
    private val _tasbeehShelf = MutableStateFlow<Map<String, TasbeehState>>(emptyMap())

    val settings: StateFlow<AppSettings> get() = _settings
    val logs: StateFlow<Map<Int, RamadanLog>> get() = _logs

    /** Year-round prayers and habits. */
    val book: StateFlow<DayBook> get() = _book
    val qaza: StateFlow<Qaza> get() = _qaza

    /** How many times each dua was recited (by id). */
    val duaCounts: StateFlow<Map<String, Int>> get() = _duaCounts
    val favDuas: StateFlow<Set<String>> get() = _favDuas

    /** Where the tasbeeh counter is, so a count survives leaving the page or closing the app. */
    val tasbeeh: StateFlow<TasbeehState> get() = _tasbeeh
    val tasbeehPrefs: StateFlow<TasbeehPrefs> get() = _tasbeehPrefs

    /** Where each of the other dhikr was left, so switching between them loses no count. */
    val tasbeehShelf: StateFlow<Map<String, TasbeehState>> get() = _tasbeehShelf

    /** One-off flags (checklist items done, prompts answered). Observable so cards update at once. */
    val flags: StateFlow<Set<String>> get() = _flags

    /** Seconds the test clock is moved by (0 = real time). Test build only. */
    val testOffset: StateFlow<Long> get() = _testOffset

    /** Called after every change. The argument is true when settings (not just logs) changed. */
    var onChange: ((settingsChanged: Boolean) -> Unit)? = null

    @Volatile
    private var ready = false

    /** Tests only: forget what was loaded, so the next [init] reads the (fresh) store of the new test. */
    @androidx.annotation.VisibleForTesting
    fun resetForTests() {
        ready = false
        AppClock.offsetSeconds = 0
        _testOffset.value = 0
    }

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
        _book.value = DayBook(
            prefs.all.entries.mapNotNull { (k, v) ->
                val key = k.removePrefix(BOOK_PREFIX)
                if (k.startsWith(BOOK_PREFIX) && DayBook.isKey(key) && v is String) key to v else null
            }.toMap(),
        )
        _qaza.value = Qaza.decode(prefs.getString("qaza", null))
        _duaCounts.value = prefs.getString("duaCounts", null).orEmpty().split(',').mapNotNull { e ->
            val i = e.indexOf(':')
            if (i <= 0) null else e.substring(i + 1).toIntOrNull()?.let { e.substring(0, i) to it }
        }.toMap()
        _favDuas.value = prefs.getStringSet("favDuas", emptySet())?.toSet() ?: emptySet()
        _tasbeeh.value = TasbeehState.decode(prefs.getString(KEY_TASBEEH, null)) ?: TasbeehState()
        _tasbeehPrefs.value = TasbeehPrefs.decode(prefs.getString(KEY_TASBEEH_PREFS, null))
        _tasbeehShelf.value = TasbeehState.decodeShelf(prefs.getString(KEY_TASBEEH_SHELF, null)) - _tasbeeh.value.presetId
        if (!prefs.contains(KEY_INSTALL_DAY)) prefs.edit { putLong(KEY_INSTALL_DAY, LocalDate.now().toEpochDay()) }
        // Test mode only exists in the test build; the Play build always runs on the real clock.
        AppClock.offsetSeconds = if (BuildConfig.DEBUG) prefs.getLong(KEY_TEST_OFFSET, 0L) else 0L
        _testOffset.value = AppClock.offsetSeconds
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
            theme = enumOr(p.getString("theme", null), d.theme),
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
                prayerCheckIns = p.getBoolean("a_pcheck", ad.prayerCheckIns),
                checkInPrayers = p.getString("a_pcheckSet", null) ?: ad.checkInPrayers,
                duaOfDay = p.getBoolean("a_dua", ad.duaOfDay),
                quranReminder = p.getBoolean("a_quran", ad.quranReminder),
                taraweehCheck = p.getBoolean("a_taraweeh", ad.taraweehCheck),
                lastTenNights = p.getBoolean("a_lastTen", ad.lastTenNights),
                friday = p.getBoolean("a_friday", ad.friday),
                adhkar = p.getBoolean("a_adhkar", ad.adhkar),
                bedtime = p.getBoolean("a_bedtime", ad.bedtime),
                dailyLimit = p.getInt("a_limit", ad.dailyLimit),
            ),
            goals = Goals(
                fasts = p.getInt("g_fasts", gd.fasts),
                khatams = p.getInt("g_khatams", gd.khatams),
                taraweeh = p.getInt("g_taraweeh", gd.taraweeh),
                dhikrDaily = p.getInt("g_dhikr", gd.dhikrDaily),
                charityDays = p.getInt("g_charity", gd.charityDays),
            ),
            displayName = p.getString("name", null) ?: "",
            moments = p.getBoolean("moments", true),
        )
    }

    private fun saveSettings(s: AppSettings) = prefs.edit {
        putBoolean("onboarded", s.onboardingDone)
        putString("theme", s.theme.name)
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
            putBoolean("a_pcheck", prayerCheckIns)
            putString("a_pcheckSet", checkInPrayers)
            putBoolean("a_dua", duaOfDay)
            putBoolean("a_quran", quranReminder)
            putBoolean("a_taraweeh", taraweehCheck)
            putBoolean("a_lastTen", lastTenNights)
            putBoolean("a_friday", friday)
            putBoolean("a_adhkar", adhkar)
            putBoolean("a_bedtime", bedtime)
            putInt("a_limit", dailyLimit)
        }
        putString("name", s.displayName)
        putBoolean("moments", s.moments)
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
        val before = stats(year)
        val after = updateLog(year) { it.withFast(day, mark) }
        val newBadges = Badges.newlyEarned(before, stats(year))
        val s = _settings.value
        val length = RamadanCalendar.period(year, s.city().region, s.shiftFor(year), s.lengthFor(year)).length
        val lit = after.fastedCount + after.excusedCount
        return when (mark) {
            FastMark.FASTED -> Celebration(
                "🌙", Tx("MashaAllah!", "ماشاءاللہ!"),
                Content.fastCelebration(after.fastedCount, goals.fasts), newBadges, after.streak(day),
                kind = MomentKind.FAST, day = day, lit = lit, length = length,
            )
            FastMark.EXCUSED -> Celebration(
                "🤍", Tx("Excused day", "عذر والا دن"), Content.excusedMessage, newBadges, after.streak(day), big = false,
                kind = MomentKind.EXCUSED, day = day, lit = lit, length = length,
            )
            FastMark.MISSED -> Celebration(
                "🌱", Tx("Keep going", "ہمت نہ ہاریں"), Content.missedMessage, newBadges, 0, big = false,
                kind = MomentKind.MISSED, day = day, lit = lit, length = length,
            )
            FastMark.NONE -> null
        }
    }

    /** Toggle a daily deed; returns a celebration only when a badge was just earned. */
    fun setDeed(year: Int, day: Int, deed: Deed, done: Boolean): Celebration? {
        val before = stats(year)
        updateLog(year) { it.withDeed(deed, day, done) }
        if (deed == Deed.QURAN) syncQuranHabit(year, day, done)
        val newBadges = Badges.newlyEarned(before, stats(year))
        if (newBadges.isEmpty()) return null
        return Celebration("🏅", Tx("New badge!", "نیا بیج!"), Tx("You earned a new badge. Keep rising!", "آپ نے نیا بیج حاصل کیا۔ بلند ہوتے رہیں!"), newBadges)
    }

    /** Count dhikr. [dayKey] is the Ramadan day, or the epoch day outside Ramadan. */
    fun addDhikr(year: Int, dayKey: Int, n: Int, dailyGoal: Int, ramadanDay: Int?): Celebration? {
        var reachedGoal = false
        val before = stats(year)
        val after = updateLog(year, notify = false) { l ->
            val today = if (l.dhikrDay == dayKey) l.dhikrToday else 0
            val now = today + n
            reachedGoal = today < dailyGoal && now >= dailyGoal
            var u = l.copy(dhikrToday = now, dhikrDay = dayKey, dhikrTotal = l.dhikrTotal + n)
            if (reachedGoal && ramadanDay != null) u = u.withDeed(Deed.DHIKR, ramadanDay, true)
            u
        }
        val newBadges = Badges.newlyEarned(before, stats(year))
        if (!reachedGoal && newBadges.isEmpty()) return null
        if (reachedGoal) onChange?.invoke(false)
        return Celebration(
            "📿", Tx("Daily dhikr goal reached!", "روزانہ ذکر کا ہدف مکمل!"),
            Tx("$dailyGoal remembrances of Allah today. Hearts find rest in His remembrance.", "آج اللہ کا $dailyGoal مرتبہ ذکر۔ دلوں کا سکون اللہ کے ذکر میں ہے۔"),
            newBadges, big = false, kind = MomentKind.DHIKR,
        )
    }

    /** Takes back one count (the tasbeeh's Undo). */
    fun removeDhikr(year: Int, dayKey: Int) {
        updateLog(year, notify = false) { l ->
            if (l.dhikrDay != dayKey || l.dhikrToday <= 0) l
            else l.copy(dhikrToday = l.dhikrToday - 1, dhikrTotal = (l.dhikrTotal - 1).coerceAtLeast(0))
        }
    }

    // ------------------------------------------------------------------ tasbeeh

    fun setTasbeeh(state: TasbeehState) {
        if (state == _tasbeeh.value) return
        _tasbeeh.value = state
        prefs.edit { putString(KEY_TASBEEH, state.encode()) }
    }

    /** Moves the counter to [presetId]: the current dhikr keeps its place, and [presetId] picks up where it was left. */
    fun switchTasbeeh(presetId: String) {
        val cur = _tasbeeh.value
        if (presetId == cur.presetId) return
        val shelf = _tasbeehShelf.value - cur.presetId + (if (cur.started) mapOf(cur.presetId to cur) else emptyMap())
        val next = shelf[presetId] ?: TasbeehState(presetId)
        _tasbeehShelf.value = shelf - presetId
        _tasbeeh.value = next
        prefs.edit {
            putString(KEY_TASBEEH, next.encode())
            putString(KEY_TASBEEH_SHELF, TasbeehState.encodeShelf(_tasbeehShelf.value))
        }
    }

    fun updateTasbeehPrefs(f: (TasbeehPrefs) -> TasbeehPrefs) {
        val next = f(_tasbeehPrefs.value)
        if (next == _tasbeehPrefs.value) return
        _tasbeehPrefs.value = next
        prefs.edit { putString(KEY_TASBEEH_PREFS, next.encode()) }
    }

    // ------------------------------------------------------------ badges & book

    /** Badge figures for the Ramadan of [year] plus lifetime prayers and duas. */
    fun stats(year: Int): BadgeStats = BadgeStats.of(log(year), _book.value, _duaCounts.value)

    private fun badgeCelebration(badges: List<BadgeUnlock>): Celebration =
        Celebration("🏅", Tx("New badge!", "نیا بیج!"), Tx("You earned a new badge. Keep rising!", "آپ نے نیا بیج حاصل کیا۔ بلند ہوتے رہیں!"), badges)

    private fun saveBook(new: DayBook, date: LocalDate) {
        _book.value = new
        val key = DayBook.key(date)
        prefs.edit {
            val v = new.months[key]
            if (v == null) remove(BOOK_PREFIX + key) else putString(BOOK_PREFIX + key, v)
        }
    }

    /** The Ramadan year and day a date falls in, if it is a Ramadan day. */
    fun ramadanDayOf(date: LocalDate): Pair<Int, Int>? {
        val p = RamadanCalendar.relevant(date, _settings.value)
        return p.dayOf(date)?.let { p.hijriYear to it }
    }

    /** Log one prayer. Celebrates only a perfect day or a new badge, never every tap. */
    fun setPrayer(date: LocalDate, salah: Salah, mark: PrayerMark): Celebration? {
        val year = RamadanCalendar.relevant(date, _settings.value).hijriYear
        val before = stats(year)
        val old = _book.value
        val new = old.withMark(date, salah, mark)
        if (new == old) return null
        saveBook(new, date)
        // Keep the Ramadan "5 prayers" deed in step with the five marks.
        ramadanDayOf(date)?.let { (y, day) ->
            updateLog(y, notify = false) { it.withDeed(Deed.PRAYERS, day, new.complete(date) && new.prayedOn(date) > 0) }
        }
        onChange?.invoke(false)
        val badges = Badges.newlyEarned(before, stats(year))
        if (badges.isNotEmpty()) return badgeCelebration(badges)
        if (new.prayedOn(date) == 5 && old.prayedOn(date) < 5) {
            val streak = new.streak(date)
            return Celebration(
                "💯", Tx("All five prayers!", "پانچوں نمازیں!"),
                Tx("A complete day of salah. Allah loves the deeds done consistently.", "نماز کا مکمل دن۔ اللہ کو وہ عمل پسند ہے جو پابندی سے کیا جائے۔"),
                streak = streak, big = false, kind = MomentKind.PERFECT,
            )
        }
        return null
    }

    fun setHabit(date: LocalDate, habit: Habit, on: Boolean) {
        val old = _book.value
        val new = old.withHabit(date, habit, on)
        if (new == old) return
        saveBook(new, date)
        if (habit == Habit.QURAN) {
            ramadanDayOf(date)?.let { (y, day) -> updateLog(y, notify = false) { it.withDeed(Deed.QURAN, day, on) } }
        }
        onChange?.invoke(false)
    }

    private fun syncQuranHabit(year: Int, day: Int, on: Boolean) {
        val p = RamadanCalendar.period(year, _settings.value.city().region, _settings.value.shiftFor(year), _settings.value.lengthFor(year))
        val date = p.dateOf(day)
        val new = _book.value.withHabit(date, Habit.QURAN, on)
        if (new != _book.value) saveBook(new, date)
    }

    /** Count a recitation; ticks "dua of the day" when it is that dua. */
    fun reciteDua(id: String, date: LocalDate, times: Int = 1): Celebration? {
        val year = RamadanCalendar.relevant(date, _settings.value).hijriYear
        val before = stats(year)
        val next = _duaCounts.value + (id to ((_duaCounts.value[id] ?: 0) + times).coerceAtLeast(0))
        _duaCounts.value = next
        prefs.edit { putString("duaCounts", next.entries.joinToString(",") { "${it.key}:${it.value}" }) }
        if (Duas.ofTheDay(date).id == id) setHabit(date, Habit.DUA, true)
        val badges = Badges.newlyEarned(before, stats(year))
        return if (badges.isNotEmpty()) badgeCelebration(badges) else null
    }

    fun toggleFavDua(id: String) {
        val next = if (id in _favDuas.value) _favDuas.value - id else _favDuas.value + id
        _favDuas.value = next
        prefs.edit { putStringSet("favDuas", next) }
    }

    fun setQaza(q: Qaza) {
        if (q == _qaza.value) return
        _qaza.value = q
        prefs.edit { putString("qaza", q.encode()) }
    }

    /** What the alarm planner needs to skip reminders for things already logged. */
    val planState: PlanState = object : PlanState {
        override fun prayerLogged(date: LocalDate, salah: Salah) = _book.value.mark(date, salah) != PrayerMark.NONE
        override fun habitDone(date: LocalDate, habit: Habit) = _book.value.has(date, habit)
        override fun deedDone(hijriYear: Int, day: Int, deed: Deed) = log(hijriYear).deed(deed, day)
        override fun fastLogged(hijriYear: Int, day: Int) = log(hijriYear).fast(day) != FastMark.NONE
    }

    // ------------------------------------------------------------ notification budget

    /** Non-essential notifications posted on [epochDay]. */
    fun notificationsSent(epochDay: Long): Int = if (prefs.getLong("nDay", -1) == epochDay) prefs.getInt("nCount", 0) else 0

    fun countNotification(epochDay: Long) = prefs.edit {
        putInt("nCount", notificationsSent(epochDay) + 1)
        putLong("nDay", epochDay)
    }

    // ----------------------------------------------------------------- test mode

    /** Moves the app's clock (test build only) and re-books every alarm on the new clock. */
    fun setTestOffset(seconds: Long) {
        if (!BuildConfig.DEBUG) return
        AppClock.offsetSeconds = seconds
        prefs.edit { if (seconds == 0L) remove(KEY_TEST_OFFSET) else putLong(KEY_TEST_OFFSET, seconds) }
        _testOffset.value = seconds
        onChange?.invoke(false)
    }

    // ---------------------------------------------------------------------- misc

    private const val BOOK_PREFIX = "pb_"

    private const val KEY_INSTALL_DAY = "installDay"
    private const val KEY_TEST_OFFSET = "testClockOffset"
    private const val KEY_TASBEEH = "tasbeeh"
    private const val KEY_TASBEEH_PREFS = "tasbeehPrefs"
    private const val KEY_TASBEEH_SHELF = "tasbeehShelf"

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
