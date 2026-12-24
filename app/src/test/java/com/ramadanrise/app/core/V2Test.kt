package com.ramadanrise.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class DayBookTest {
    private val d = LocalDate.of(2026, 12, 24)

    private fun allFive(b: DayBook, date: LocalDate, m: PrayerMark = PrayerMark.PRAYED) =
        Salah.entries.fold(b) { acc, s -> acc.withMark(date, s, m) }

    @Test
    fun marksAndHabitsRoundTrip() {
        var b = DayBook(emptyMap())
        b = b.withMark(d, Salah.ASR, PrayerMark.JAMAAT).withHabit(d, Habit.QURAN, true).withHabit(d, Habit.DUA, true)
        assertEquals(PrayerMark.JAMAAT, b.mark(d, Salah.ASR))
        assertEquals(PrayerMark.NONE, b.mark(d, Salah.FAJR))
        assertTrue(b.has(d, Habit.QURAN))
        assertTrue(b.has(d, Habit.DUA))
        assertFalse(b.has(d, Habit.MORNING))
        assertEquals(1, b.prayedOn(d))
        // Clearing everything leaves no stored month behind.
        b = b.withMark(d, Salah.ASR, PrayerMark.NONE).withHabit(d, Habit.QURAN, false).withHabit(d, Habit.DUA, false)
        assertTrue(b.months.isEmpty())
    }

    @Test
    fun streakCountsCompleteDaysAndExcusedOnes() {
        var b = DayBook(emptyMap())
        for (i in 1..5) b = allFive(b, d.minusDays(i.toLong()))
        // An excused day (e.g. menstruation) keeps the streak.
        b = allFive(b, d.minusDays(3), PrayerMark.EXCUSED)
        // Today is not finished yet: the streak runs to yesterday.
        b = b.withMark(d, Salah.FAJR, PrayerMark.PRAYED)
        assertEquals(5, b.streak(d))
        b = allFive(b, d)
        assertEquals(6, b.streak(d))
        // A missed prayer breaks it.
        b = b.withMark(d.minusDays(2), Salah.ISHA, PrayerMark.MISSED)
        assertEquals(2, b.streak(d))
        assertEquals(3, b.bestStreak())
    }

    @Test
    fun totalsCountMissedPerPrayer() {
        var b = allFive(DayBook(emptyMap()), d)
        b = b.withMark(d.minusDays(1), Salah.FAJR, PrayerMark.MISSED).withMark(d.minusDays(2), Salah.FAJR, PrayerMark.MISSED)
        b = b.withMark(d.minusDays(1), Salah.ISHA, PrayerMark.LATE)
        val t = b.totals()
        assertEquals(6, t.prayed)
        assertEquals(1, t.fajr)
        assertEquals(1, t.perfectDays)
        assertEquals(listOf(2, 0, 0, 0, 0), t.missed)
    }

    @Test
    fun monthsAcrossYearBoundary() {
        val dec = LocalDate.of(2026, 12, 31)
        val jan = LocalDate.of(2027, 1, 1)
        val b = allFive(allFive(DayBook(emptyMap()), dec), jan)
        assertEquals(setOf("2026_12", "2027_01"), b.months.keys)
        assertEquals(2, b.streak(jan.plusDays(1)))
    }
}

class QazaTest {
    @Test
    fun owedIsEstimatePlusLoggedMinusMadeUp() {
        val totals = PrayerTotals(0, 0, 0, 0, 0, listOf(3, 0, 1, 0, 0))
        var q = Qaza().withEstimate(Salah.FAJR, 10).withMadeUp(Salah.FAJR, 4)
        assertEquals(9, q.owed(Salah.FAJR, totals))
        assertEquals(1, q.owed(Salah.ASR, totals))
        assertEquals(10, q.owedTotal(totals))
        q = q.withMadeUp(Salah.ASR, 5)
        assertEquals(0, q.owed(Salah.ASR, totals))
        assertEquals(q, Qaza.decode(q.encode()))
        assertEquals(Qaza(), Qaza.decode(null))
        assertEquals(Qaza(), Qaza.decode("garbage"))
    }
}

class NotificationPlanTest {
    private val pk = ZoneId.of("Asia/Karachi")
    private val base = AppSettings(onboardingDone = true, cityId = "lahore")

    /** Every reminder switched on, to test the limit. */
    private val everything = base.copy(
        alarms = base.alarms.copy(prayerReminders = true, adhkar = true, bedtime = true, iftarCountdown = true, motivation = true),
    )

    @Test
    fun ramadanDayStaysWithinTheLimitAndKeepsEssentials() {
        val day = LocalDate.of(2027, 2, 20) // 12 Ramadan in Pakistan
        val all = AlarmPlanner.dayPlan(day, everything.copy(alarms = everything.alarms.copy(dailyLimit = 0)))
        assertTrue("uncapped ${all.count}", all.count > 15)
        for (limit in listOf(10, 15, 20)) {
            val p = AlarmPlanner.dayPlan(day, everything.copy(alarms = everything.alarms.copy(dailyLimit = limit)))
            assertTrue("limit $limit gave ${p.count}", p.count <= limit)
            val events = p.kept.map { it.event }
            assertTrue(AlarmEvent.SEHRI_WAKE in events)
            assertTrue(AlarmEvent.IFTAR in events)
            // Prayer check-ins come first among the optional ones.
            assertEquals(5, events.count { it == AlarmEvent.PRAYER_CHECK })
            assertEquals(all.count, p.count + p.dropped.size)
        }
        val tight = AlarmPlanner.dayPlan(day, everything.copy(alarms = everything.alarms.copy(dailyLimit = 10)))
        assertTrue(tight.dropped.any { it.event == AlarmEvent.SPARK || it.event == AlarmEvent.BEDTIME })
    }

    @Test
    fun defaultsAreGentleOutsideRamadan() {
        val p = AlarmPlanner.dayPlan(LocalDate.of(2026, 12, 23), base) // a Wednesday
        val events = p.kept.map { it.event }
        assertEquals(5, events.count { it == AlarmEvent.PRAYER_CHECK })
        assertTrue(AlarmEvent.DUA_DAY in events)
        assertTrue(AlarmEvent.QURAN_DAY in events)
        assertFalse(AlarmEvent.SEHRI_WAKE in events)
        assertFalse(AlarmEvent.ADHKAR_AM in events) // off unless turned on
        assertTrue("default day ${p.count}", p.count in 5..10)
    }

    @Test
    fun checkInsComeAfterEachPrayerStarts() {
        val day = LocalDate.of(2026, 12, 23)
        val t = TimesEngine.dayTimes(base.timeConfig(), day)
        val checks = AlarmPlanner.dayPlan(day, base).kept.filter { it.event == AlarmEvent.PRAYER_CHECK }
        assertEquals(Salah.entries.map { it.name }, checks.map { it.extra })
        for (c in checks) {
            val s = Salah.named(c.extra)!!
            val start = t.prayers.first { it.key == s.key }.time
            assertEquals(start.plusMinutes(AlarmPlanner.checkInDelay(s)), c.at)
            assertTrue(c.at.isBefore(AlarmPlanner.prayerEnds(s, t)))
        }
    }

    @Test
    fun loggedThingsAreNotAskedAbout() {
        val day = LocalDate.of(2026, 12, 23)
        val state = object : PlanState {
            override fun prayerLogged(date: LocalDate, salah: Salah) = salah == Salah.DHUHR
            override fun habitDone(date: LocalDate, habit: Habit) = habit == Habit.DUA
        }
        val p = AlarmPlanner.dayPlan(day, base, state)
        assertEquals(4, p.kept.count { it.event == AlarmEvent.PRAYER_CHECK })
        assertNull(p.kept.firstOrNull { it.event == AlarmEvent.PRAYER_CHECK && it.extra == "DHUHR" })
        assertNull(p.kept.firstOrNull { it.event == AlarmEvent.DUA_DAY })
        // The booked plan follows the same state: the next check after noon skips Dhuhr.
        val next = AlarmPlanner.plan(ZonedDateTime.of(2026, 12, 23, 12, 0, 0, 0, pk), base, state).first { it.event == AlarmEvent.PRAYER_CHECK }
        assertEquals("ASR", next.extra)
    }

    @Test
    fun fridayAndLastTenNights() {
        var fri = LocalDate.of(2026, 12, 25)
        assertEquals(DayOfWeek.FRIDAY, fri.dayOfWeek)
        assertTrue(AlarmPlanner.dayPlan(fri, base).kept.any { it.event == AlarmEvent.FRIDAY })
        fri = fri.plusDays(1)
        assertFalse(AlarmPlanner.dayPlan(fri, base).kept.any { it.event == AlarmEvent.FRIDAY })
        // 1448 starts 9 Feb 2027 in Pakistan, so 1 Mar is day 21: the evening before (28 Feb) is night 21.
        val eve = AlarmPlanner.dayPlan(LocalDate.of(2027, 2, 28), base).kept
        val lastTen = eve.firstOrNull { it.event == AlarmEvent.LAST_TEN }
        assertNotNull(lastTen)
        assertEquals(21, lastTen!!.day)
        assertEquals(21, eve.first { it.event == AlarmEvent.TARAWEEH_CHECK }.day)
        assertNull(AlarmPlanner.dayPlan(LocalDate.of(2027, 3, 1), base).kept.firstOrNull { it.event == AlarmEvent.LAST_TEN })
    }

    @Test
    fun nudgesStopBeforeThePrayerTimeEnds() {
        val t = TimesEngine.dayTimes(base.timeConfig(), LocalDate.of(2026, 12, 23))
        assertEquals(t.sunrise, AlarmPlanner.prayerEnds(Salah.FAJR, t))
        assertEquals(t.asr, AlarmPlanner.prayerEnds(Salah.DHUHR, t))
        assertEquals(t.maghrib, AlarmPlanner.prayerEnds(Salah.ASR, t))
        assertEquals(t.isha, AlarmPlanner.prayerEnds(Salah.MAGHRIB, t))
        assertTrue(AlarmPlanner.prayerEnds(Salah.ISHA, t).isAfter(t.isha))
    }
}

class DuaLibraryTest {
    @Test
    fun everyDuaIsComplete() {
        assertTrue(Duas.all.size >= 35)
        assertEquals(Duas.all.size, Duas.all.map { it.id }.toSet().size)
        for (d in Duas.all) {
            assertTrue(d.id, d.arabic.any { it in '\u0600'..'\u06FF' })
            assertTrue(d.id, d.transliteration.isNotBlank())
            assertTrue(d.id, d.meaning.en.isNotBlank() && d.meaning.ur.isNotBlank())
            assertTrue(d.id, d.source.en.isNotBlank() && d.source.ur.isNotBlank())
            d.link?.let { assertTrue(d.id, it.startsWith("https://sunnah.com/") || it.startsWith("https://quran.com/")) }
            assertTrue(d.id, d.count >= 1)
        }
        for (c in DuaCat.entries) assertTrue(c.name, Duas.inCat(c).isNotEmpty())
    }

    @Test
    fun duaOfTheDay() {
        val fri = LocalDate.of(2026, 12, 25)
        assertEquals("durood", Duas.ofTheDay(fri).id)
        val days = (0L..6L).map { Duas.ofTheDay(LocalDate.of(2026, 12, 19).plusDays(it)).id }
        assertTrue("rotates: $days", days.toSet().size >= 6)
        // Every dua of the day has a virtue to show.
        for (i in 0L..60L) assertNotNull(Duas.ofTheDay(fri.plusDays(i)).virtue)
    }

    @Test
    fun weakReportsCarryANote() {
        for (id in listOf("iftar_popular", "ashra1", "ashra2", "ashra3")) assertNotNull(id, Duas.get(id).note)
    }
}

class HijriTest {
    @Test
    fun ramadanDaysUseTheAppsOwnCalendar() {
        val s = AppSettings(onboardingDone = true, cityId = "lahore")
        assertEquals(Triple(12, 9, 1448), Hijri.of(LocalDate.of(2027, 2, 20), s))
        val dec = Hijri.of(LocalDate.of(2026, 12, 24), s)!!
        assertEquals(1448, dec.third)
        assertEquals(7, dec.second) // 14 Rajab (Umm al-Qura 15 Rajab, one day earlier in Pakistan)
        assertTrue(Hijri.format(LocalDate.of(2026, 12, 24), s).endsWith("AH"))
    }
}
