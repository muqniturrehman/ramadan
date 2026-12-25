package com.ramadanrise.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.ramadanrise.app.core.Tasbeeh
import com.ramadanrise.app.core.TasbeehState
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.ramadanrise.app.core.AppClock
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.Badges
import com.ramadanrise.app.core.Certificate
import com.ramadanrise.app.core.Content
import com.ramadanrise.app.core.Deed
import com.ramadanrise.app.core.Duas
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.Habit
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.PrayerMark
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.core.ThemeId
import com.ramadanrise.app.core.Tier
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.data.Groups
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.data.SampleGroups
import com.ramadanrise.app.share.ShareCards
import com.ramadanrise.app.share.Stories
import com.ramadanrise.app.ui.Page
import com.ramadanrise.app.ui.RiseRoot
import com.ramadanrise.app.ui.Palettes
import com.ramadanrise.app.ui.RiseColors
import com.ramadanrise.app.ui.Route
import com.ramadanrise.app.ui.Tab
import com.ramadanrise.app.widget.RiseWidget
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import kotlinx.coroutines.runBlocking
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Renders real screens on the JVM and saves PNGs to app/build/screenshots for review.
 * Not a pixel-diff test: it fails only if a screen crashes while rendering.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w393dp-h852dp-xhdpi")
class ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val out = File("build/screenshots").apply { mkdirs() }
    private val pk: ZoneId = ZoneId.of("Asia/Karachi")

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0) = ZonedDateTime.of(y, m, d, h, min, 0, 0, pk).toEpochSecond()

    /** A believable mid-Ramadan log: 11 fasts kept, 1 excused, deeds sprinkled in. */
    private fun sampleLog(upTo: Int): RamadanLog {
        var l = RamadanLog(1448)
        for (d in 1 until upTo) {
            l = l.withFast(d, if (d == 4) FastMark.EXCUSED else FastMark.FASTED)
            l = l.withDeed(Deed.PRAYERS, d, d % 3 != 0)
            l = l.withDeed(Deed.TARAWEEH, d, d != 6)
            l = l.withDeed(Deed.QURAN, d, true)
            l = l.withDeed(Deed.CHARITY, d, d % 2 == 0)
            l = l.withDeed(Deed.CHALLENGE, d, d % 4 != 0)
        }
        return l.copy(quranJuz = upTo - 2, dhikrTotal = 840)
    }

    private fun setup(lang: Lang = Lang.EN, onboarded: Boolean = true, log: RamadanLog? = null, prayersUpTo: LocalDate? = null, name: String = "", theme: ThemeId = ThemeId.SANDSTONE) {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        Repo.resetForTests()
        Repo.init(ctx)
        AppClock.offsetSeconds = 0
        // A test build without a Firebase project uses the made-up groups.
        Groups.resetForTests(ctx, SampleGroups())
        RiseColors.current = Palettes.of(theme)
        Repo.updateSettings { AppSettings(onboardingDone = onboarded, lang = lang, cityId = "lahore", displayName = name, theme = theme) }
        val l = log ?: RamadanLog(1448)
        Repo.updateLog(1448) { l }
        prayersUpTo?.let { samplePrayers(it) }
    }

    /** Three weeks of prayers with a few late, missed and jamaat ones, and today's Fajr and Dhuhr. */
    private fun samplePrayers(today: LocalDate) {
        for (i in 1..21) {
            val d = today.minusDays(i.toLong())
            for (s in Salah.entries) {
                val m = when {
                    i == 9 && s == Salah.FAJR -> PrayerMark.LATE
                    i == 15 && s == Salah.ASR -> PrayerMark.MISSED
                    s == Salah.MAGHRIB || (s == Salah.ISHA && i % 2 == 0) -> PrayerMark.JAMAAT
                    else -> PrayerMark.PRAYED
                }
                Repo.setPrayer(d, s, m)
            }
            if (i % 2 == 0) Repo.setHabit(d, Habit.QURAN, true)
            Repo.setHabit(d, Habit.MORNING, true)
        }
        Repo.setPrayer(today, Salah.FAJR, PrayerMark.JAMAAT)
        Repo.setPrayer(today, Salah.DHUHR, PrayerMark.PRAYED)
        Repo.setHabit(today, Habit.MORNING, true)
        Repo.reciteDua("ayat_kursi", today.minusDays(3), 14)
        Repo.reciteDua("sayyidul_istighfar", today.minusDays(2), 9)
        Repo.reciteDua("tasbih_after", today.minusDays(1), 30)
        Repo.toggleFavDua("ayat_kursi")
    }

    private fun render(name: String, clock: Long, tab: Tab = Tab.TODAY, pages: List<Route> = emptyList(), dialog: Boolean = false, before: () -> Unit = {}) {
        var host: View? = null
        val clockState = mutableLongStateOf(clock)
        compose.setContent {
            host = LocalView.current
            RiseRoot(is24 = false, clockOverride = clockState, startTab = tab, startPages = pages)
        }
        compose.waitForIdle()
        before()
        compose.waitForIdle()
        ShadowLooper.idleMainLooper()
        // Draw the whole window ourselves: Compose's captureToImage() waits for a frame
        // callback that Robolectric's paused looper never delivers.
        lateinit var bmp: Bitmap
        compose.runOnIdle {
            val v = host!!.rootView
            val dm = v.resources.displayMetrics
            if (v.width == 0 || v.height == 0) {
                v.measure(
                    View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY),
                )
                v.layout(0, 0, dm.widthPixels, dm.heightPixels)
            }
            bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            v.draw(canvas)
            // A dialog has its own window: dim the screen and draw it in the middle, as a phone would.
            if (dialog) {
                val d = ShadowDialog.getLatestDialog() ?: error("no dialog open")
                val decor = d.window!!.decorView
                if (decor.width == 0 || decor.height == 0) {
                    decor.measure(
                        View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.AT_MOST),
                        View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.AT_MOST),
                    )
                    decor.layout(0, 0, decor.measuredWidth, decor.measuredHeight)
                }
                canvas.drawColor(0x99000000.toInt())
                canvas.save()
                canvas.translate((v.width - decor.width) / 2f, (v.height - decor.height) / 2f)
                decor.draw(canvas)
                canvas.restore()
            }
        }
        save(name, bmp)
    }

    private fun save(name: String, bmp: Bitmap) {
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    // ------------------------------------------------------------- onboarding

    @Test
    fun onboardingWelcome() {
        setup(onboarded = false)
        render("01_onboarding_welcome", at(2026, 12, 21, 20))
    }

    @Test
    @Config(qualifiers = "w393dp-h1400dp-xhdpi")
    fun onboardingReminders() {
        setup(onboarded = false)
        render("02_onboarding_reminders", at(2026, 12, 21, 20)) {
            compose.onNodeWithText("Let's begin").performClick()
            repeat(3) {
                compose.waitForIdle()
                compose.onNodeWithText("Next").performClick()
            }
        }
    }

    // ------------------------------------------------------------------ today

    @Test
    @Config(qualifiers = "w393dp-h2300dp-xhdpi")
    fun todayBeforeRamadan() {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21), name = "Ayesha")
        render("03_today_before_ramadan", at(2026, 12, 21, 20))
    }

    @Test
    fun todayFastingPhone() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("04_today_fasting_phone", at(2027, 2, 20, 14, 10)) // day 12
    }

    @Test
    @Config(qualifiers = "w393dp-h3400dp-xhdpi")
    fun todayFastingFull() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("05_today_fasting_full", at(2027, 2, 20, 14, 10))
    }

    @Test
    @Config(qualifiers = "w393dp-h1300dp-xhdpi")
    fun todayOddNight() {
        setup(log = sampleLog(21))
        render("06_today_odd_night", at(2027, 2, 28, 21, 0)) // after Iftar of day 20 = night 21
    }

    @Test
    @Config(qualifiers = "w393dp-h2000dp-xhdpi")
    fun todayUrdu() {
        setup(lang = Lang.UR, log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("07_today_urdu", at(2027, 2, 20, 14, 10))
    }

    @Test
    fun todayEid() {
        setup(log = sampleLog(31))
        render("08_today_eid", at(2027, 3, 11, 10))
    }

    // ------------------------------------------------------------------- tabs

    @Test
    @Config(qualifiers = "w393dp-h2300dp-xhdpi")
    fun prayers() {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21))
        render("09_prayers", at(2026, 12, 21, 16, 20), Tab.PRAYERS)
    }

    @Test
    fun prayersPhone() {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21))
        render("09c_prayers_phone", at(2026, 12, 21, 16, 20), Tab.PRAYERS)
    }

    @Test
    @Config(qualifiers = "w393dp-h2300dp-xhdpi")
    fun prayersUrdu() {
        setup(lang = Lang.UR, prayersUpTo = LocalDate.of(2026, 12, 21))
        render("09b_prayers_urdu", at(2026, 12, 21, 16, 20), Tab.PRAYERS)
    }

    @Test
    @Config(qualifiers = "w393dp-h2600dp-xhdpi")
    fun journey() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("10_journey", at(2027, 2, 20, 14, 10), Tab.JOURNEY)
    }

    @Test
    @Config(qualifiers = "w393dp-h2600dp-xhdpi")
    fun journeyUrdu() {
        setup(lang = Lang.UR, log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("10b_journey_urdu", at(2027, 2, 20, 14, 10), Tab.JOURNEY)
    }

    @Test
    @Config(qualifiers = "w393dp-h1300dp-xhdpi")
    fun more() {
        setup()
        render("11_more", at(2027, 2, 20, 14, 10), Tab.MORE)
    }

    @Test
    @Config(qualifiers = "w393dp-h1900dp-xhdpi")
    fun duas() {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21))
        render("18_duas", at(2026, 12, 21, 20), Tab.MORE, listOf(Route(Page.DUAS)))
    }

    @Test
    @Config(qualifiers = "w393dp-h1600dp-xhdpi")
    fun duaDetail() {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21))
        render("18b_dua_detail", at(2026, 12, 21, 20), Tab.MORE, listOf(Route(Page.DUAS), Route(Page.DUA, "tasbih_after")))
    }

    @Test
    @Config(qualifiers = "w393dp-h1600dp-xhdpi")
    fun duaDetailUrdu() {
        setup(lang = Lang.UR)
        render("18c_dua_detail_urdu", at(2026, 12, 21, 20), Tab.MORE, listOf(Route(Page.DUAS), Route(Page.DUA, "sayyidul_istighfar")))
    }

    // ------------------------------------------------------------------ pages

    @Test
    fun tasbeeh() {
        setup(log = sampleLog(12).copy(dhikrToday = 66, dhikrDay = 12))
        Repo.setTasbeeh(TasbeehState("tasbih_fatimah", 1, 12))
        render("12_tasbeeh", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TASBEEH)))
    }

    @Test
    fun tasbeehFresh() {
        setup(log = sampleLog(12))
        render("12b_tasbeeh_fresh", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TASBEEH)))
    }

    @Test
    fun tasbeehHundredImamDue() {
        setup(log = sampleLog(12).copy(dhikrToday = 99, dhikrDay = 12))
        Repo.setTasbeeh(TasbeehState("subhanallahi_wa_bihamdihi", 0, 99))
        render("12c_tasbeeh_hundred", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TASBEEH)))
    }

    @Test
    fun tasbeehDone() {
        setup(log = sampleLog(12).copy(dhikrToday = 166, dhikrDay = 12))
        Repo.setTasbeeh(TasbeehState("tasbih_fatimah", 2, 34))
        render("12d_tasbeeh_done", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TASBEEH)))
    }

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun tasbeehSmallPhoneLongPhrase() {
        setup(log = sampleLog(12).copy(dhikrToday = 99, dhikrDay = 12))
        Repo.setTasbeeh(TasbeehState("after_prayer", 3, 0))
        render("12e_tasbeeh_small_seal", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TASBEEH)))
    }

    @Test
    fun tasbeehUrdu() {
        setup(lang = Lang.UR, log = sampleLog(12).copy(dhikrToday = 20, dhikrDay = 12))
        Repo.setTasbeeh(TasbeehState("tasbih_fatimah", 0, 20))
        render("12f_tasbeeh_urdu", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TASBEEH)))
    }

    @Test
    fun tasbeehLightLookFreeCount() {
        setup(log = sampleLog(12).copy(dhikrToday = 41, dhikrDay = 12), theme = ThemeId.MUSHAF)
        Repo.updateTasbeehPrefs { it.copy(goal = 0) }
        Repo.setTasbeeh(TasbeehState(Tasbeeh.FREE, 0, 41))
        render("12g_tasbeeh_mushaf_free", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TASBEEH)))
    }

    @Test
    fun tasbeehCountsWithTapsAndUndo() {
        setup(log = sampleLog(12))
        render("12h_tasbeeh_tapped", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TASBEEH))) {
            repeat(35) { compose.onNodeWithContentDescription("Count one", substring = true).performClick() }
            compose.onNodeWithText("Undo").performClick()
        }
        // 35 counts and one undo: the second phrase, one in; today's total follows.
        assertEquals(TasbeehState("tasbih_fatimah", 1, 1), Repo.tasbeeh.value)
        assertEquals(34, Repo.log(1448).dhikrToday)
    }

    @Test
    @Config(qualifiers = "w393dp-h1300dp-xhdpi")
    fun tasbeehPicker() {
        setup(log = sampleLog(12))
        // Each dhikr keeps its own count: leave istighfar at 40 and come back to it.
        Repo.setTasbeeh(TasbeehState("istighfar_100", 0, 40))
        Repo.switchTasbeeh("tasbih_fatimah")
        Repo.setTasbeeh(TasbeehState("tasbih_fatimah", 1, 12))
        Repo.switchTasbeeh("istighfar_100")
        assertEquals(TasbeehState("istighfar_100", 0, 40), Repo.tasbeeh.value)
        Repo.switchTasbeeh("tasbih_fatimah")
        assertEquals(TasbeehState("tasbih_fatimah", 1, 12), Repo.tasbeeh.value)
        assertEquals(setOf("istighfar_100"), Repo.tasbeehShelf.value.keys)
        render("12i_tasbeeh_picker", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TASBEEH)), dialog = true) {
            compose.onNodeWithText("Change").performClick()
        }
        // Picking another dhikr from the sheet keeps this one's place too.
        compose.onNodeWithText("Astaghfirullah").performClick()
        compose.waitForIdle()
        assertEquals(TasbeehState("istighfar_100", 0, 40), Repo.tasbeeh.value)
        assertEquals(TasbeehState("tasbih_fatimah", 1, 12), Repo.tasbeehShelf.value["tasbih_fatimah"])
    }

    @Test
    fun tasbeehSettings() {
        setup(log = sampleLog(12))
        render("12j_tasbeeh_settings", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TASBEEH)), dialog = true) {
            compose.onNodeWithContentDescription("Counter settings").performClick()
        }
    }

    @Test
    fun qibla() {
        setup()
        render("13_qibla", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.QIBLA)))
    }

    @Test
    @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun zakat() {
        setup()
        render("14_zakat", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.ZAKAT)))
    }

    @Test
    @Config(qualifiers = "w393dp-h1300dp-xhdpi")
    fun fitrana() {
        setup()
        render("15_fitrana", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.FITRANA)))
    }

    @Test
    @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun alarmCheck() {
        setup()
        render("16_alarm_check", at(2026, 12, 21, 20), pages = listOf(Route(Page.ALARMS)))
    }

    @Test
    @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun alarmCheckUrdu() {
        setup(lang = Lang.UR)
        render("16b_alarm_check_urdu", at(2026, 12, 21, 20), pages = listOf(Route(Page.ALARMS)))
    }

    @Test
    @Config(qualifiers = "w393dp-h2400dp-xhdpi")
    fun settings() {
        setup()
        render("17_location", at(2026, 12, 21, 20), pages = listOf(Route(Page.LOCATION)))
    }

    @Test
    @Config(qualifiers = "w393dp-h2400dp-xhdpi")
    fun settingsUrdu() {
        setup(lang = Lang.UR)
        render("19_location_urdu", at(2026, 12, 21, 20), pages = listOf(Route(Page.LOCATION)))
    }

    @Test
    fun timetable() {
        setup(log = sampleLog(12))
        render("09t_timetable", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TIMETABLE)))
    }

    @Test
    fun timetableUrdu() {
        setup(lang = Lang.UR, log = sampleLog(12))
        render("09u_timetable_urdu", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TIMETABLE)))
    }

    @Test
    @Config(qualifiers = "w393dp-h3000dp-xhdpi")
    fun notifications() {
        setup()
        render("27_notifications", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.NOTIFICATIONS))) {
            compose.onNodeWithText("See today's schedule").performClick()
        }
    }

    @Test
    @Config(qualifiers = "w393dp-h3000dp-xhdpi")
    fun notificationsUrdu() {
        setup(lang = Lang.UR)
        render("27b_notifications_urdu", at(2026, 12, 21, 14, 10), pages = listOf(Route(Page.NOTIFICATIONS)))
    }

    @Test
    @Config(qualifiers = "w393dp-h1700dp-xhdpi")
    fun certificates() {
        var l = sampleLog(31)
        for (d in 1..30) l = l.withDeed(Deed.TARAWEEH, d, true)
        setup(log = l.copy(quranJuz = 30), name = "Ayesha Khan")
        render("28_certificates", at(2027, 3, 11, 10), pages = listOf(Route(Page.CERTIFICATES)))
    }

    @Test
    @Config(qualifiers = "w393dp-h1300dp-xhdpi")
    fun qaza() {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21))
        render("29_qaza", at(2026, 12, 21, 20), pages = listOf(Route(Page.QAZA)))
    }

    @Test
    @Config(qualifiers = "w393dp-h2000dp-xhdpi")
    fun testMode() {
        setup()
        Repo.setTestOffset(3_600)
        render("39_test_mode", at(2027, 2, 20, 14, 10), pages = listOf(Route(Page.TEST_MODE)))
    }

    // ---------------------------------------------------- the simpler layout

    @Test
    fun todayBeforeRamadanPhone() {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21))
        render("50_today_before_phone", at(2026, 12, 21, 16, 20))
    }

    @Test
    fun journeyPhone() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("51_journey_phone", at(2027, 2, 20, 14, 10), Tab.JOURNEY)
    }

    @Test
    fun morePhone() {
        setup()
        render("52_more_phone", at(2027, 2, 20, 14, 10), Tab.MORE)
    }

    @Test
    fun prayersRamadanPhone() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        Repo.setPrayer(LocalDate.of(2027, 2, 20), Salah.DHUHR, PrayerMark.NONE)
        render("53_prayers_ramadan_phone", at(2027, 2, 20, 14, 10), Tab.PRAYERS)
    }

    @Test
    fun fastSheet() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("54_fast_sheet", at(2027, 2, 20, 14, 10), dialog = true) {
            compose.onNodeWithText("Mark fast").performClick()
        }
    }

    @Test
    fun iftarMoment() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("64_iftar_moment", at(2027, 2, 20, 18, 5))
    }

    @Test
    fun iftarMomentUrdu() {
        setup(lang = Lang.UR, log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("64b_iftar_moment_urdu", at(2027, 2, 20, 18, 5))
    }

    @Test
    fun celebrationFast() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("65_celebration_fast", at(2027, 2, 20, 18, 5)) {
            compose.onNodeWithText("I kept my fast").performClick()
        }
    }

    @Test
    fun celebrationPerfectDay() {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21))
        Repo.setPrayer(LocalDate.of(2026, 12, 21), Salah.ASR, PrayerMark.PRAYED)
        Repo.setPrayer(LocalDate.of(2026, 12, 21), Salah.MAGHRIB, PrayerMark.JAMAAT)
        render("66_celebration_perfect", at(2026, 12, 21, 20, 30), Tab.PRAYERS) {
            compose.onNodeWithText("Mark Isha").performClick()
            compose.waitForIdle()
            compose.onNodeWithText("In jamaat").performClick()
        }
    }

    @Test
    @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun celebrationBadge() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("67_celebration_badge", at(2027, 2, 20, 14, 10), Tab.JOURNEY) {
            compose.onNodeWithText("Today's challenge").performClick()
        }
    }

    @Test
    fun prayerSheet() {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21))
        render("55_prayer_sheet", at(2026, 12, 21, 16, 20), Tab.PRAYERS, dialog = true) {
            compose.onNodeWithText("Mark Asr").performClick()
        }
    }

    @Test
    @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun earlierDays() {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21))
        render("56_earlier_days", at(2026, 12, 21, 16, 20), Tab.PRAYERS, listOf(Route(Page.EARLIER)))
    }

    @Test
    @Config(qualifiers = "w393dp-h2400dp-xhdpi")
    fun badges() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("57_badges", at(2027, 2, 20, 14, 10), Tab.JOURNEY, listOf(Route(Page.BADGES)))
    }

    @Test
    @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun fasts() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("58_fasts", at(2027, 2, 20, 14, 10), Tab.JOURNEY, listOf(Route(Page.FASTS)))
    }

    @Test
    fun prep() {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21))
        render("59_get_ready", at(2026, 12, 21, 16, 20), pages = listOf(Route(Page.PREP)))
    }

    @Test
    @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun goals() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        render("60_goals", at(2027, 2, 20, 14, 10), Tab.JOURNEY, listOf(Route(Page.GOALS)))
    }

    @Test
    @Config(qualifiers = "w393dp-h1300dp-xhdpi")
    fun dates() {
        setup()
        render("61_dates", at(2026, 12, 21, 20), Tab.MORE, listOf(Route(Page.DATES)))
    }

    @Test
    fun lookPage() {
        setup()
        render("62_look", at(2026, 12, 21, 20), Tab.MORE, listOf(Route(Page.LOOK)))
    }

    @Test
    fun languagePage() {
        setup()
        render("63_language", at(2026, 12, 21, 20), Tab.MORE, listOf(Route(Page.LANGUAGE)))
    }

    @Test
    fun todayTestBanner() {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20))
        Repo.setTestOffset(3_600)
        render("40_today_test_banner", at(2027, 2, 20, 14, 10))
    }

    // ----------------------------------------------------------------- looks

    private fun look(theme: ThemeId) = theme.name.lowercase()

    private fun lookToday(theme: ThemeId) {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20), theme = theme)
        render("t_${look(theme)}_01_today", at(2027, 2, 20, 14, 10))
    }

    private fun lookTodayFull(theme: ThemeId) {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20), theme = theme)
        render("t_${look(theme)}_02_today_full", at(2027, 2, 20, 14, 10))
    }

    private fun lookUrdu(theme: ThemeId) {
        setup(lang = Lang.UR, log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20), theme = theme)
        render("t_${look(theme)}_03_today_urdu", at(2027, 2, 20, 14, 10))
    }

    private fun lookPrayers(theme: ThemeId) {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21), theme = theme)
        render("t_${look(theme)}_04_prayers", at(2026, 12, 21, 16, 20), Tab.PRAYERS)
    }

    private fun lookJourney(theme: ThemeId) {
        setup(log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20), theme = theme)
        render("t_${look(theme)}_05_journey", at(2027, 2, 20, 14, 10), Tab.JOURNEY)
    }

    private fun lookDuas(theme: ThemeId) {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21), theme = theme)
        render("t_${look(theme)}_06_duas", at(2026, 12, 21, 20), Tab.MORE, listOf(Route(Page.DUAS)))
    }

    private fun lookDua(theme: ThemeId) {
        setup(prayersUpTo = LocalDate.of(2026, 12, 21), theme = theme)
        render("t_${look(theme)}_07_dua", at(2026, 12, 21, 20), Tab.MORE, listOf(Route(Page.DUAS), Route(Page.DUA, "tasbih_after")))
    }

    private fun lookMore(theme: ThemeId) {
        setup(theme = theme)
        render("t_${look(theme)}_08_more", at(2027, 2, 20, 14, 10), Tab.MORE)
    }

    private fun lookOnboarding(theme: ThemeId) {
        setup(onboarded = false, theme = theme)
        render("t_${look(theme)}_09_onboarding", at(2026, 12, 21, 20))
    }

    private fun lookEid(theme: ThemeId) {
        setup(log = sampleLog(31), theme = theme)
        render("t_${look(theme)}_10_eid", at(2027, 3, 11, 10))
    }

    private fun lookSettings(theme: ThemeId) {
        setup(theme = theme)
        render("t_${look(theme)}_11_location", at(2026, 12, 21, 20), pages = listOf(Route(Page.LOCATION)))
    }

    @Test fun mushafToday() = lookToday(ThemeId.MUSHAF)
    @Test fun kashiToday() = lookToday(ThemeId.KASHI)
    @Test @Config(qualifiers = "w393dp-h3400dp-xhdpi") fun mushafTodayFull() = lookTodayFull(ThemeId.MUSHAF)
    @Test @Config(qualifiers = "w393dp-h3400dp-xhdpi") fun kashiTodayFull() = lookTodayFull(ThemeId.KASHI)
    @Test @Config(qualifiers = "w393dp-h1300dp-xhdpi") fun mushafUrdu() = lookUrdu(ThemeId.MUSHAF)
    @Test @Config(qualifiers = "w393dp-h1300dp-xhdpi") fun kashiUrdu() = lookUrdu(ThemeId.KASHI)
    @Test @Config(qualifiers = "w393dp-h2300dp-xhdpi") fun mushafPrayers() = lookPrayers(ThemeId.MUSHAF)
    @Test @Config(qualifiers = "w393dp-h2300dp-xhdpi") fun kashiPrayers() = lookPrayers(ThemeId.KASHI)
    @Test @Config(qualifiers = "w393dp-h2600dp-xhdpi") fun mushafJourney() = lookJourney(ThemeId.MUSHAF)
    @Test @Config(qualifiers = "w393dp-h2600dp-xhdpi") fun kashiJourney() = lookJourney(ThemeId.KASHI)
    @Test @Config(qualifiers = "w393dp-h1900dp-xhdpi") fun mushafDuas() = lookDuas(ThemeId.MUSHAF)
    @Test @Config(qualifiers = "w393dp-h1900dp-xhdpi") fun kashiDuas() = lookDuas(ThemeId.KASHI)
    @Test @Config(qualifiers = "w393dp-h1600dp-xhdpi") fun mushafDua() = lookDua(ThemeId.MUSHAF)
    @Test @Config(qualifiers = "w393dp-h1600dp-xhdpi") fun kashiDua() = lookDua(ThemeId.KASHI)
    @Test @Config(qualifiers = "w393dp-h1300dp-xhdpi") fun mushafMore() = lookMore(ThemeId.MUSHAF)
    @Test @Config(qualifiers = "w393dp-h1300dp-xhdpi") fun kashiMore() = lookMore(ThemeId.KASHI)
    @Test fun mushafOnboarding() = lookOnboarding(ThemeId.MUSHAF)
    @Test fun kashiOnboarding() = lookOnboarding(ThemeId.KASHI)
    @Test fun mushafEid() = lookEid(ThemeId.MUSHAF)
    @Test fun kashiEid() = lookEid(ThemeId.KASHI)
    @Test @Config(qualifiers = "w393dp-h2000dp-xhdpi") fun mushafSettings() = lookSettings(ThemeId.MUSHAF)
    @Test @Config(qualifiers = "w393dp-h2000dp-xhdpi") fun kashiSettings() = lookSettings(ThemeId.KASHI)

    /** Share images, the certificate and the widget in a look. */
    private fun lookShares(theme: ThemeId) {
        val today = LocalDate.of(2027, 2, 20)
        setup(log = sampleLog(12), prayersUpTo = today, name = "Ayesha Khan", theme = theme)
        Salah.entries.forEach { Repo.setPrayer(today, it, if (it == Salah.MAGHRIB) PrayerMark.JAMAAT else PrayerMark.PRAYED) }
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val s = Repo.settings.value
        val n = "t_${look(theme)}"
        val period = RamadanCalendar.relevant(today, s)
        val times = TimesEngine.dayTimes(s.timeConfig(), period.dateOf(12))
        val book = Repo.book.value
        val stats = Repo.stats(1448)
        save("${n}_20_share_today", ShareCards.today(ctx, s, period, 12, times, Content.spark(12), false))
        save("${n}_21_share_progress", ShareCards.progress(ctx, s, Repo.log(1448), period, 11, stats))
        save("${n}_22_share_timetable", ShareCards.timetable(ctx, s, period, false))
        save("${n}_30_story_today", Stories.prayerDay(ctx, Lang.EN, today, book, book.streak(today), 12, 11, 1448))
        save("${n}_31_story_streak", Stories.streak(ctx, Lang.EN, book.streak(today), Tx("days of all five prayers", "دن سے پانچوں نمازیں"), book.bestStreak()))
        save("${n}_32_story_badge", Stories.badge(ctx, Lang.EN, Badges.byId("fajr")!!, Tier.SILVER, stats))
        save("${n}_33_story_dua", Stories.dua(ctx, Lang.EN, Duas.get("laylatul_qadr")))
        save("${n}_34_story_journey", Stories.journey(ctx, Lang.EN, 1448, stats, 30, 30, Badges.all.count { it.level(stats) > 0 }))
        save("${n}_35_certificate", Stories.certificate(ctx, Lang.EN, Certificate.RAMADAN, 1448, "Ayesha Khan", LocalDate.of(2027, 3, 10)))
        save("${n}_36_story_dua_urdu", Stories.dua(ctx, Lang.UR, Duas.get("laylatul_qadr")))
        val dm = ctx.resources.displayMetrics
        for ((name, at) in listOf("25_widget_fasting" to at(2027, 2, 20, 14, 10), "24_widget_before" to at(2026, 12, 21, 20))) {
            val v = RiseWidget.build(ctx, Instant.ofEpochSecond(at).atZone(pk)).apply(ctx, FrameLayout(ctx))
            val w = (250 * dm.density).toInt()
            val h = (130 * dm.density).toInt()
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
            v.layout(0, 0, w, h)
            val bmp = Bitmap.createBitmap(w + 40, h + 40, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawColor(0xFF4A5A6E.toInt())
            c.translate(20f, 20f)
            v.draw(c)
            save("${n}_$name", bmp)
        }
    }

    @Test fun mushafShares() = lookShares(ThemeId.MUSHAF)
    @Test fun kashiShares() = lookShares(ThemeId.KASHI)

    // ----------------------------------------------------------------- widget

    @Test
    fun widget() {
        setup(log = sampleLog(12))
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val cases = listOf(
            "24_widget_before" to at(2026, 12, 21, 20),
            "25_widget_fasting" to at(2027, 2, 20, 14, 10),
            "26_widget_night" to at(2027, 2, 28, 21, 0),
        )
        val dm = ctx.resources.displayMetrics
        for ((name, t) in cases) {
            for ((suffix, wDp, hDp) in listOf(Triple("", 250, 130), Triple("_small", 180, 110))) {
                val v = RiseWidget.build(ctx, Instant.ofEpochSecond(t).atZone(pk)).apply(ctx, FrameLayout(ctx))
                val w = (wDp * dm.density).toInt()
                val h = (hDp * dm.density).toInt()
                v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
                v.layout(0, 0, w, h)
                val bmp = Bitmap.createBitmap(w + 40, h + 40, Bitmap.Config.ARGB_8888)
                val c = Canvas(bmp)
                c.drawColor(0xFF4A5A6E.toInt()) // a plain "wallpaper" so the rounded corners show
                c.translate(20f, 20f)
                v.draw(c)
                save(name + suffix, bmp)
            }
        }
    }

    // ------------------------------------------------------------ share cards

    @Test
    fun shareCards() {
        setup(log = sampleLog(12))
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val s = Repo.settings.value
        val period = RamadanCalendar.relevant(LocalDate.of(2027, 2, 20), s)
        val t = TimesEngine.dayTimes(s.timeConfig(), period.dateOf(12))
        save("20_share_today", ShareCards.today(ctx, s, period, 12, t, Content.spark(12), false))
        save("21_share_progress", ShareCards.progress(ctx, s, Repo.log(1448), period, 11, Repo.stats(1448)))
        save("22_share_timetable", ShareCards.timetable(ctx, s, period, false))
        val ur = s.copy(lang = Lang.UR)
        save("23_share_today_urdu", ShareCards.today(ctx, ur, period, 12, t, Content.spark(12), false))
    }

    @Test
    fun stories() {
        val today = LocalDate.of(2027, 2, 20)
        setup(log = sampleLog(12), prayersUpTo = today, name = "Ayesha Khan")
        Salah.entries.forEach { Repo.setPrayer(today, it, if (it == Salah.MAGHRIB) PrayerMark.JAMAAT else PrayerMark.PRAYED) }
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val book = Repo.book.value
        val stats = Repo.stats(1448)
        save("30_story_today", Stories.prayerDay(ctx, Lang.EN, today, book, book.streak(today), 12, 11, 1448))
        save("31_story_streak", Stories.streak(ctx, Lang.EN, book.streak(today), Tx("days of all five prayers", "دن سے پانچوں نمازیں"), book.bestStreak()))
        save("32_story_badge", Stories.badge(ctx, Lang.EN, Badges.byId("fajr")!!, Tier.SILVER, stats))
        save("33_story_dua", Stories.dua(ctx, Lang.EN, Duas.get("laylatul_qadr")))
        save("33b_story_dua_long", Stories.dua(ctx, Lang.EN, Duas.get("sayyidul_istighfar")))
        save("34_story_journey", Stories.journey(ctx, Lang.EN, 1448, stats, 30, 30, Badges.all.count { it.level(stats) > 0 }))
        save("35_certificate", Stories.certificate(ctx, Lang.EN, Certificate.RAMADAN, 1448, "Ayesha Khan", LocalDate.of(2027, 3, 10)))
        save("36_story_dua_urdu", Stories.dua(ctx, Lang.UR, Duas.get("laylatul_qadr")))
        save("37_certificate_urdu", Stories.certificate(ctx, Lang.UR, Certificate.KHATAM, 1448, "عائشہ خان", LocalDate.of(2027, 3, 10)))
        save("38_story_today_urdu", Stories.prayerDay(ctx, Lang.UR, today, book, book.streak(today), 12, 11, 1448))
    }

    // ------------------------------------------------------------------ groups

    /** Mid-Ramadan with a name set, in the made-up "Khan family" and a group of your own. */
    private fun groupsSetup(theme: ThemeId = ThemeId.SANDSTONE, lang: Lang = Lang.EN, agreed: Boolean = true, joined: Boolean = true) {
        setup(lang = lang, log = sampleLog(12), prayersUpTo = LocalDate.of(2027, 2, 20), name = "Aisha", theme = theme)
        AppClock.offsetSeconds = AppClock.offsetFor(ZonedDateTime.of(2027, 2, 20, 14, 10, 0, 0, pk))
        if (agreed) Groups.agree()
        if (joined) runBlocking {
            Groups.join(Groups.SAMPLE_CODE)
            Groups.create(if (lang == Lang.UR) "دفتر کے دوست" else "Office friends")
        }
    }

    private val groupsAt get() = at(2027, 2, 20, 14, 10)

    @Test @Config(qualifiers = "w393dp-h1700dp-xhdpi")
    fun groups() {
        groupsSetup()
        render("40_groups", groupsAt, Tab.JOURNEY, listOf(Route(Page.GROUPS)))
    }

    @Test
    fun groupsEmpty() {
        groupsSetup(agreed = false, joined = false)
        render("40b_groups_empty", groupsAt, Tab.JOURNEY, listOf(Route(Page.GROUPS)))
    }

    @Test @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun groupBoard() {
        groupsSetup()
        render("41_group_board", groupsAt, Tab.JOURNEY, listOf(Route(Page.GROUPS), Route(Page.GROUP, Groups.SAMPLE_CODE)))
    }

    @Test @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun groupBoardWeek() {
        groupsSetup()
        render("42_group_board_week", groupsAt, Tab.JOURNEY, listOf(Route(Page.GROUPS), Route(Page.GROUP, Groups.SAMPLE_CODE))) {
            compose.onNodeWithText("This week").performClick()
        }
    }

    @Test @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun groupBoardUrdu() {
        groupsSetup(lang = Lang.UR)
        render("43_group_board_urdu", groupsAt, Tab.JOURNEY, listOf(Route(Page.GROUPS), Route(Page.GROUP, Groups.SAMPLE_CODE)))
    }

    @Test
    fun groupRules() {
        groupsSetup(agreed = false, joined = false)
        render("44_group_rules", groupsAt, Tab.JOURNEY, listOf(Route(Page.GROUPS)), dialog = true) {
            compose.onNodeWithText("Start a group").performClick()
        }
    }

    @Test
    fun groupMember() {
        groupsSetup()
        render("46_group_member", groupsAt, Tab.JOURNEY, listOf(Route(Page.GROUPS), Route(Page.GROUP, Groups.SAMPLE_CODE)), dialog = true) {
            compose.onNodeWithText("Sara").performClick()
            compose.waitForIdle()
            compose.onNodeWithText("Report this name").performClick()
        }
    }

    @Test @Config(qualifiers = "w393dp-h2400dp-xhdpi")
    fun privacy() {
        setup()
        render("48_privacy", at(2027, 2, 20, 14, 10), Tab.MORE, listOf(Route(Page.PRIVACY)))
    }

    private fun lookBoard(theme: ThemeId) {
        groupsSetup(theme = theme)
        render("t_${look(theme)}_12_board", groupsAt, Tab.JOURNEY, listOf(Route(Page.GROUPS), Route(Page.GROUP, Groups.SAMPLE_CODE)))
    }

    @Test @Config(qualifiers = "w393dp-h1500dp-xhdpi") fun mushafBoard() = lookBoard(ThemeId.MUSHAF)
    @Test @Config(qualifiers = "w393dp-h1500dp-xhdpi") fun kashiBoard() = lookBoard(ThemeId.KASHI)
}
