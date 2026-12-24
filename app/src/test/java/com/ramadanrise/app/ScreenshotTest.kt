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
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.Content
import com.ramadanrise.app.core.Deed
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.share.ShareCards
import com.ramadanrise.app.ui.Page
import com.ramadanrise.app.ui.RiseRoot
import com.ramadanrise.app.ui.RiseTheme
import com.ramadanrise.app.ui.Tab
import com.ramadanrise.app.widget.RiseWidget
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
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

    private fun setup(lang: Lang = Lang.EN, onboarded: Boolean = true, log: RamadanLog? = null) {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        Repo.init(ctx)
        Repo.updateSettings { AppSettings(onboardingDone = onboarded, lang = lang, cityId = "lahore") }
        val l = log ?: RamadanLog(1448)
        Repo.updateLog(1448) { l }
    }

    private fun render(name: String, clock: Long, tab: Tab = Tab.TODAY, pages: List<Page> = emptyList(), before: () -> Unit = {}) {
        var host: View? = null
        val clockState = mutableLongStateOf(clock)
        compose.setContent {
            host = LocalView.current
            RiseTheme { RiseRoot(is24 = false, clockOverride = clockState, startTab = tab, startPages = pages) }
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
            v.draw(Canvas(bmp))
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
    @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun todayBeforeRamadan() {
        setup()
        render("03_today_before_ramadan", at(2026, 12, 21, 20))
    }

    @Test
    fun todayFastingPhone() {
        setup(log = sampleLog(12))
        render("04_today_fasting_phone", at(2027, 2, 20, 14, 10)) // day 12
    }

    @Test
    @Config(qualifiers = "w393dp-h2600dp-xhdpi")
    fun todayFastingFull() {
        setup(log = sampleLog(12))
        render("05_today_fasting_full", at(2027, 2, 20, 14, 10))
    }

    @Test
    @Config(qualifiers = "w393dp-h1300dp-xhdpi")
    fun todayOddNight() {
        setup(log = sampleLog(21))
        render("06_today_odd_night", at(2027, 2, 28, 21, 0)) // after Iftar of day 20 = night 21
    }

    @Test
    @Config(qualifiers = "w393dp-h1300dp-xhdpi")
    fun todayUrdu() {
        setup(lang = Lang.UR, log = sampleLog(12))
        render("07_today_urdu", at(2027, 2, 20, 14, 10))
    }

    @Test
    fun todayEid() {
        setup(log = sampleLog(31))
        render("08_today_eid", at(2027, 3, 11, 10))
    }

    // ------------------------------------------------------------------- tabs

    @Test
    fun timetable() {
        setup(log = sampleLog(12))
        render("09_timetable", at(2027, 2, 20, 14, 10), Tab.TIMETABLE)
    }

    @Test
    @Config(qualifiers = "w393dp-h1900dp-xhdpi")
    fun journey() {
        setup(log = sampleLog(12))
        render("10_journey", at(2027, 2, 20, 14, 10), Tab.JOURNEY)
    }

    @Test
    fun tools() {
        setup()
        render("11_tools", at(2027, 2, 20, 14, 10), Tab.TOOLS)
    }

    // ------------------------------------------------------------------ pages

    @Test
    fun tasbeeh() {
        setup(log = sampleLog(12).copy(dhikrToday = 66, dhikrDay = 12))
        render("12_tasbeeh", at(2027, 2, 20, 14, 10), pages = listOf(Page.TASBEEH))
    }

    @Test
    fun qibla() {
        setup()
        render("13_qibla", at(2027, 2, 20, 14, 10), pages = listOf(Page.QIBLA))
    }

    @Test
    @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun zakat() {
        setup()
        render("14_zakat", at(2027, 2, 20, 14, 10), pages = listOf(Page.ZAKAT))
    }

    @Test
    @Config(qualifiers = "w393dp-h1300dp-xhdpi")
    fun fitrana() {
        setup()
        render("15_fitrana", at(2027, 2, 20, 14, 10), pages = listOf(Page.FITRANA))
    }

    @Test
    @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun alarmCheck() {
        setup()
        render("16_alarm_check", at(2026, 12, 21, 20), pages = listOf(Page.ALARMS))
    }

    @Test
    @Config(qualifiers = "w393dp-h2400dp-xhdpi")
    fun settings() {
        setup()
        render("17_settings", at(2026, 12, 21, 20), pages = listOf(Page.SETTINGS))
    }

    @Test
    fun duas() {
        setup()
        render("18_duas", at(2026, 12, 21, 20), pages = listOf(Page.DUAS))
    }

    @Test
    @Config(qualifiers = "w393dp-h2400dp-xhdpi")
    fun settingsUrdu() {
        setup(lang = Lang.UR)
        render("19_settings_urdu", at(2026, 12, 21, 20), pages = listOf(Page.SETTINGS))
    }

    @Test
    @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun alarmCheckUrdu() {
        setup(lang = Lang.UR)
        render("16b_alarm_check_urdu", at(2026, 12, 21, 20), pages = listOf(Page.ALARMS))
    }

    @Test
    fun timetableUrdu() {
        setup(lang = Lang.UR, log = sampleLog(12))
        render("09b_timetable_urdu", at(2027, 2, 20, 14, 10), Tab.TIMETABLE)
    }

    @Test
    @Config(qualifiers = "w393dp-h1900dp-xhdpi")
    fun journeyUrdu() {
        setup(lang = Lang.UR, log = sampleLog(12))
        render("10b_journey_urdu", at(2027, 2, 20, 14, 10), Tab.JOURNEY)
    }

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
        save("21_share_progress", ShareCards.progress(ctx, s, Repo.log(1448), period, 11))
        save("22_share_timetable", ShareCards.timetable(ctx, s, period, false))
        val ur = s.copy(lang = Lang.UR)
        save("23_share_today_urdu", ShareCards.today(ctx, ur, period, 12, t, Content.spark(12), false))
    }
}
