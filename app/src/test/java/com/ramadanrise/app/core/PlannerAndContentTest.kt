package com.ramadanrise.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmPlannerTest {
    private val lahore = ZoneId.of("Asia/Karachi")
    private val base = AppSettings(onboardingDone = true, cityId = "lahore")

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0) = ZonedDateTime.of(y, m, d, h, min, 0, 0, lahore)

    private fun plan(now: ZonedDateTime, s: AppSettings = base) = AlarmPlanner.plan(now, s).associateBy { it.event }

    @Test
    fun beforeRamadanOnlyCountdownAndTick() {
        val p = plan(at(2026, 12, 21, 10))
        assertNull(p[AlarmEvent.SEHRI_WAKE])
        assertNull(p[AlarmEvent.IFTAR])
        // Pakistan expects 1 Ramadan 1448 on 9 Feb 2027; the 30-days-to-go note is on 10 Jan.
        val c = p.getValue(AlarmEvent.COUNTDOWN)
        assertEquals(LocalDate.of(2027, 1, 10), c.at.toLocalDate())
        assertEquals("30", c.extra)
        assertNotNull(p[AlarmEvent.TICK])
    }

    @Test
    fun eveOfRamadanSchedulesFirstSehriAndMoonPrompt() {
        val p = plan(at(2027, 2, 8, 12))
        val wake = p.getValue(AlarmEvent.SEHRI_WAKE)
        assertEquals(LocalDate.of(2027, 2, 9), wake.at.toLocalDate())
        assertEquals(1, wake.day)
        assertEquals(1448, wake.hijriYear)
        val sehri = TimesEngine.dayTimes(base.timeConfig(), LocalDate.of(2027, 2, 9)).sehriEnd
        assertEquals(sehri.minusMinutes(45), wake.at)
        val moon = p.getValue(AlarmEvent.MOON_START)
        assertEquals(LocalDate.of(2027, 2, 8), moon.at.toLocalDate())
    }

    @Test
    fun duringFastPlansIftarAndNextSehri() {
        val p = plan(at(2027, 2, 15, 13)) // Ramadan day 7, after Sehri
        val iftar = p.getValue(AlarmEvent.IFTAR)
        assertEquals(LocalDate.of(2027, 2, 15), iftar.at.toLocalDate())
        assertEquals(7, iftar.day)
        assertEquals(8, p.getValue(AlarmEvent.SEHRI_WAKE).day)
        assertEquals(7, p.getValue(AlarmEvent.CHECK_IN).day)
        assertEquals(8, p.getValue(AlarmEvent.SPARK).day) // today's 12:30 Spark already went out
        val countdown = p.getValue(AlarmEvent.IFTAR_COUNTDOWN)
        assertEquals(iftar.at.minusMinutes(AlarmPlanner.IFTAR_COUNTDOWN_MIN), countdown.at)
    }

    @Test
    fun disabledRemindersAreNotPlanned() {
        val s = base.copy(alarms = AlarmPrefs(sehriWake = false, iftarAlert = false, motivation = false, moonPrompts = false))
        val p = plan(at(2027, 2, 15, 13), s)
        assertNull(p[AlarmEvent.SEHRI_WAKE])
        assertNull(p[AlarmEvent.IFTAR])
        assertNull(p[AlarmEvent.SPARK])
        assertNull(p[AlarmEvent.MOON_EID])
        assertNotNull(p[AlarmEvent.SEHRI_LAST_CALL])
    }

    @Test
    fun everyDayRingsOutsideRamadan() {
        val s = base.copy(alarms = AlarmPrefs(everyDay = true))
        val p = plan(at(2026, 12, 21, 10), s)
        assertEquals(LocalDate.of(2026, 12, 22), p.getValue(AlarmEvent.SEHRI_WAKE).at.toLocalDate())
        assertEquals(0, p.getValue(AlarmEvent.SEHRI_WAKE).day)
        assertNull(p[AlarmEvent.SPARK]) // Sparks are Ramadan content
    }

    @Test
    fun eidMoonPromptOnDay29UnlessLengthKnown() {
        val p = plan(at(2027, 3, 9, 10)) // day 29 = 9 March 2027
        val eid = p.getValue(AlarmEvent.MOON_EID)
        assertEquals(LocalDate.of(2027, 3, 9), eid.at.toLocalDate())
        val known = base.copy(overrideHijriYear = 1448, lengthOverride = 29)
        val next = plan(at(2027, 3, 9, 10), known)[AlarmEvent.MOON_EID]
        assertTrue(next == null || next.hijriYear != 1448)
    }

    @Test
    fun prayerReminderIsNextPrayer() {
        val s = base.copy(alarms = AlarmPrefs(prayerReminders = true))
        val p = plan(at(2027, 2, 15, 13), s).getValue(AlarmEvent.PRAYER)
        assertEquals(PrayerKey.ASR.name, p.extra)
    }

    @Test
    fun timesAreStable() {
        val d = LocalDate.of(2027, 2, 9)
        assertEquals(TimesEngine.dayTimes(base.timeConfig(), d), TimesEngine.dayTimes(base.timeConfig(), d))
    }

    @Test
    fun everyPlannedAlarmIsInTheFuture() {
        val now = at(2027, 2, 20, 4, 30)
        for (a in AlarmPlanner.plan(now, base)) assertTrue(a.event.name, a.at.isAfter(now))
        for (a in AlarmPlanner.plan(now, base)) assertTrue(a.event.planned)
    }
}

class ContentTest {
    @Test
    fun thirtyDaysOfContent() {
        assertEquals(30, Content.sparks.size)
        assertEquals(30, Content.challenges.size)
        assertEquals(Content.sparks.last(), Content.spark(31))
        assertEquals(Content.sparks.first(), Content.spark(0))
    }

    @Test
    fun everyTextHasBothLanguages() {
        val all = Content.sparks.flatMap { listOfNotNull(it.text, it.ref) } + Content.challenges +
            Content.duas.flatMap { listOf(it.title, it.meaning, it.source) } + Content.ashraTitles
        for (t in all) {
            assertTrue(t.en, t.en.isNotBlank())
            assertTrue(t.en, t.ur.isNotBlank())
            assertFalse("Urdu text looks untranslated: ${t.ur}", t.ur == t.en)
        }
    }

    @Test
    fun ashraDuasExist() {
        for (a in 1..3) assertNotNull(Content.dua(Content.ashraDuaId(a)))
    }

    @Test
    fun celebrationsMentionProgress() {
        assertTrue(Content.fastCelebration(1, 30).en.contains("first"))
        assertTrue(Content.fastCelebration(30, 30).en.contains("goal"))
        assertTrue(Content.fastCelebration(12, 30).en.contains("#12"))
    }
}
