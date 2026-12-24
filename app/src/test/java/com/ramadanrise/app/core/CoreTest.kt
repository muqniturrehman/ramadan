package com.ramadanrise.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Reference data: Dawn's daily "Iftar, Sehri timings for Ramazan" tables, 2026.
 * Pakistan's first fast was Thursday 19 Feb 2026, so Ramazan N = 18 Feb + N days.
 */
class TimesEngineTest {
    private fun cfg(id: String, fiqh: Fiqh = Fiqh.HANAFI): TimeConfig {
        val c = Cities.byId(id)!!
        return TimeConfig(c, fiqh, c.method)
    }

    private fun hm(t: ZonedDateTime) = "%02d:%02d".format(t.hour, t.minute)
    private fun day(m: Int, d: Int) = LocalDate.of(2026, m, d)

    @Test
    fun islamabadHanafiMatchesDawn() {
        assertEquals("18:10", hm(TimesEngine.dayTimes(cfg("islamabad"), day(3, 7)).iftar)) // Ramazan 17
        assertEquals("05:04", hm(TimesEngine.dayTimes(cfg("islamabad"), day(3, 8)).sehriEnd)) // Ramazan 18
        assertEquals("18:15", hm(TimesEngine.dayTimes(cfg("islamabad"), day(3, 13)).iftar)) // Ramazan 23
        assertEquals("04:56", hm(TimesEngine.dayTimes(cfg("islamabad"), day(3, 14)).sehriEnd)) // Ramazan 24
    }

    @Test
    fun islamabadJafariaMatchesDawn() {
        assertEquals("18:20", hm(TimesEngine.dayTimes(cfg("islamabad", Fiqh.JAFARIA), day(3, 7)).iftar))
        assertEquals("04:54", hm(TimesEngine.dayTimes(cfg("islamabad", Fiqh.JAFARIA), day(3, 8)).sehriEnd))
    }

    @Test
    fun karachiAndQuettaMatchDawn() {
        assertEquals("18:39", hm(TimesEngine.dayTimes(cfg("karachi"), day(3, 9)).iftar)) // Ramazan 19
        assertEquals("18:52", hm(TimesEngine.dayTimes(cfg("karachi", Fiqh.JAFARIA), day(3, 9)).iftar))
        assertEquals("18:34", hm(TimesEngine.dayTimes(cfg("quetta"), day(3, 4)).iftar)) // Ramazan 14
        assertEquals("18:52", hm(TimesEngine.dayTimes(cfg("quetta", Fiqh.JAFARIA), day(3, 4)).iftar))
    }

    @Test
    fun lahoreIsWithinTwoMinutesOnTheSafeSide() {
        val zone = ZoneId.of("Asia/Karachi")
        val iftar = TimesEngine.dayTimes(cfg("lahore"), day(3, 1)).iftar // Ramazan 11, Dawn 6:00pm
        val dawnIftar = ZonedDateTime.of(LocalDateTime.of(2026, 3, 1, 18, 0), zone)
        val late = Duration.between(dawnIftar, iftar).toMinutes()
        assertTrue("iftar should not be earlier than published: $late", late in 0..2)

        val sehri = TimesEngine.dayTimes(cfg("lahore"), day(3, 2)).sehriEnd // Ramazan 12, Dawn 5:09am
        val dawnSehri = ZonedDateTime.of(LocalDateTime.of(2026, 3, 2, 5, 9), zone)
        val early = Duration.between(sehri, dawnSehri).toMinutes()
        assertTrue("sehri should not be later than published: $early", early in 0..2)
    }

    @Test
    fun userAdjustmentsApply() {
        val base = TimesEngine.dayTimes(cfg("lahore"), day(3, 1))
        val adj = TimesEngine.dayTimes(cfg("lahore").copy(sehriAdjust = -3, iftarAdjust = 2), day(3, 1))
        assertEquals(-3, Duration.between(base.sehriEnd, adj.sehriEnd).toMinutes())
        assertEquals(2, Duration.between(base.iftar, adj.iftar).toMinutes())
    }

    @Test
    fun worldCitiesComputeInLocalZone() {
        val london = TimesEngine.dayTimes(cfg("london"), LocalDate.of(2027, 2, 20))
        assertEquals(ZoneId.of("Europe/London"), london.iftar.zone)
        assertTrue(london.iftar.hour in 17..18)
        val sydney = TimesEngine.dayTimes(cfg("sydney"), LocalDate.of(2027, 2, 20))
        assertTrue(sydney.iftar.hour in 19..20)
    }

    @Test
    fun nextPrayerRollsOverToTomorrow() {
        val c = cfg("lahore")
        val late = ZonedDateTime.of(LocalDateTime.of(2027, 2, 15, 23, 30), ZoneId.of("Asia/Karachi"))
        val next = TimesEngine.nextPrayer(c, late)
        assertEquals(PrayerKey.FAJR, next.key)
        assertEquals(16, next.time.dayOfMonth)
    }
}

class RamadanCalendarTest {
    private val lahore = AppSettings(cityId = "lahore")
    private val riyadh = AppSettings(cityId = "riyadh")

    @Test
    fun pakistan2027StartsNinthFebruary() {
        val p = RamadanCalendar.relevant(LocalDate.of(2026, 12, 21), lahore)
        assertEquals(1448, p.hijriYear)
        assertEquals(LocalDate.of(2027, 2, 9), p.start)
        assertEquals(30, p.length)
    }

    @Test
    fun saudi2027StartsEighthFebruaryWithEidNinthMarch() {
        val p = RamadanCalendar.relevant(LocalDate.of(2026, 12, 21), riyadh)
        assertEquals(LocalDate.of(2027, 2, 8), p.start)
        assertEquals(LocalDate.of(2027, 3, 9), p.eid)
    }

    @Test
    fun pakistan2026MatchesTheRealStart() {
        assertEquals(LocalDate.of(2026, 2, 19), RamadanCalendar.relevant(LocalDate.of(2026, 1, 1), lahore).start)
    }

    @Test
    fun moonSightingOverridesApplyOnlyToTheirYear() {
        val s = lahore.copy(overrideHijriYear = 1448, startShift = 1, lengthOverride = 29)
        val p = RamadanCalendar.relevant(LocalDate.of(2027, 1, 1), s)
        assertEquals(LocalDate.of(2027, 2, 10), p.start)
        assertEquals(29, p.length)
        val next = RamadanCalendar.next(p, s)
        assertEquals(LocalDate.of(2028, 1, 29), next.start)
    }

    @Test
    fun eidWeekThenNextRamadan() {
        assertEquals(1448, RamadanCalendar.relevant(LocalDate.of(2027, 3, 12), lahore).hijriYear)
        assertEquals(1449, RamadanCalendar.relevant(LocalDate.of(2027, 3, 25), lahore).hijriYear)
    }

    @Test
    fun daysAshrasAndOddNights() {
        val p = RamadanCalendar.period(1448, Region.SOUTH_ASIA)
        assertEquals(1, p.dayOf(LocalDate.of(2027, 2, 9)))
        assertEquals(30, p.dayOf(LocalDate.of(2027, 3, 10)))
        assertNull(p.dayOf(LocalDate.of(2027, 2, 8)))
        assertEquals(1, p.ashraOf(10))
        assertEquals(2, p.ashraOf(11))
        assertEquals(3, p.ashraOf(30))
        // The evening of 28 Feb (after fast 20) is night 21.
        assertEquals(21, p.nightAfter(p.dayOf(LocalDate.of(2027, 2, 28))!!))
        assertTrue(p.isOddLastTenNight(27))
        assertFalse(p.isOddLastTenNight(26))
        assertFalse(p.isOddLastTenNight(19))
    }

    @Test
    fun beyondTableStillWorks() {
        val p = RamadanCalendar.period(1470, Region.SOUTH_ASIA)
        assertTrue(p.start.year in 2047..2048)
    }
}

class PhaseEngineTest {
    private val s = AppSettings(cityId = "lahore")
    private val pk = ZoneId.of("Asia/Karachi")
    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0) = ZonedDateTime.of(LocalDateTime.of(y, m, d, h, min), pk)

    @Test
    fun beforeRamadan() {
        val p = PhaseEngine.phase(at(2027, 1, 1, 12), s)
        assertEquals(PhaseKind.BEFORE_RAMADAN, p.kind)
        assertEquals(TargetType.RAMADAN_START, p.targetType)
        assertEquals(LocalDate.of(2027, 2, 9), p.target!!.toLocalDate())
    }

    @Test
    fun firstNightStartsAtMaghribOnTheEve() {
        val p = PhaseEngine.phase(at(2027, 2, 8, 20), s)
        assertEquals(PhaseKind.NIGHT, p.kind)
        assertEquals(1, p.day)
        assertEquals(TargetType.SEHRI_END, p.targetType)
        assertEquals(LocalDate.of(2027, 2, 9), p.target!!.toLocalDate())
    }

    @Test
    fun fastingDayThenNight() {
        val noon = PhaseEngine.phase(at(2027, 2, 9, 12), s)
        assertEquals(PhaseKind.FASTING, noon.kind)
        assertEquals(1, noon.day)
        assertEquals(TargetType.IFTAR, noon.targetType)

        val night = PhaseEngine.phase(at(2027, 2, 9, 22), s)
        assertEquals(PhaseKind.NIGHT, night.kind)
        assertEquals(2, night.day)

        val preDawn = PhaseEngine.phase(at(2027, 2, 10, 3), s)
        assertEquals(PhaseKind.NIGHT, preDawn.kind)
        assertEquals(2, preDawn.day)
    }

    @Test
    fun chandRaatAndAfter() {
        assertEquals(PhaseKind.CHAND_RAAT, PhaseEngine.phase(at(2027, 3, 10, 20), s).kind)
        assertEquals(PhaseKind.AFTER_RAMADAN, PhaseEngine.phase(at(2027, 3, 12, 10), s).kind)
    }

    @Test
    fun fastProgressIsClamped() {
        val p = PhaseEngine.phase(at(2027, 2, 9, 12), s)
        val f = PhaseEngine.fastProgress(at(2027, 2, 9, 12), p.today)
        assertTrue(f in 0.3f..0.7f)
        assertEquals(1f, PhaseEngine.fastProgress(at(2027, 2, 9, 23), p.today))
    }
}

class TrackerTest {
    @Test
    fun encodeDecodeRoundTrip() {
        val log = RamadanLog(1448)
            .withFast(1, FastMark.FASTED).withFast(2, FastMark.EXCUSED).withFast(3, FastMark.MISSED)
            .withDeed(Deed.QURAN, 1, true).withDeed(Deed.TARAWEEH, 27, true)
            .copy(quranJuz = 12, dhikrTotal = 1234, dhikrToday = 33, dhikrDay = 3, qazaMadeUp = 1)
        val back = RamadanLog.decode(log.encode())
        assertEquals(log, back)
    }

    @Test
    fun badDataDecodesToNull() {
        assertNull(RamadanLog.decode("garbage"))
        assertNull(RamadanLog.decode(""))
    }

    @Test
    fun forgivingStreak() {
        var log = RamadanLog(1448)
        for (d in 1..5) log = log.withFast(d, FastMark.FASTED)
        log = log.withFast(6, FastMark.EXCUSED).withFast(7, FastMark.FASTED)
        assertEquals(7, log.streak(7))
        assertEquals(7, log.streak(8)) // today not marked yet: count from yesterday
        log = log.withFast(8, FastMark.MISSED)
        assertEquals(0, log.streak(8))
        assertEquals(7, log.bestStreak())
    }

    @Test
    fun owedFastsAndCheckIns() {
        val log = RamadanLog(1448).withFast(1, FastMark.EXCUSED).withFast(2, FastMark.MISSED)
            .withFast(3, FastMark.FASTED).withDeed(Deed.CHARITY, 3, true).copy(qazaMadeUp = 1)
        assertEquals(1, log.owedFasts)
        assertEquals(2, log.checkInsOn(3))
    }
}

class BadgesTest {
    @Test
    fun tiersFollowThresholds() {
        var log = RamadanLog(1448).withFast(1, FastMark.FASTED)
        val fasts = Badges.byId("fasts")!!
        val one = BadgeStats.of(log, DayBook(emptyMap()), emptyMap())
        assertEquals(1, fasts.level(one))
        assertEquals(Tier.BRONZE, fasts.tier(one))
        assertEquals(Tier.SILVER, fasts.nextTier(one))
        assertEquals(10, fasts.nextTarget(one))
        for (d in 2..10) log = log.withFast(d, FastMark.FASTED)
        val ten = BadgeStats.of(log, DayBook(emptyMap()), emptyMap())
        assertEquals(Tier.SILVER, fasts.tier(ten))
        val earned = Badges.newlyEarned(one, ten)
        assertTrue(earned.any { it.badge.id == "fasts" && it.tier == Tier.SILVER })
        assertTrue(earned.any { it.badge.id == "streak" })
        assertNotNull(Badges.nextUp(ten))
    }

    @Test
    fun excusedDaysCountForTheRamadanCertificate() {
        var log = RamadanLog(1448)
        for (d in 1..24) log = log.withFast(d, FastMark.FASTED)
        for (d in 25..29) log = log.withFast(d, FastMark.EXCUSED)
        val stats = BadgeStats.of(log, DayBook(emptyMap()), emptyMap())
        assertTrue(Certificate.RAMADAN.unlocked(stats, 29))
        assertFalse(Certificate.RAMADAN.unlocked(stats, 30))
        assertFalse(Certificate.KHATAM.unlocked(stats, 29))
    }

    @Test
    fun oddNightsAreTheTaraweehOfNights21To29() {
        var log = RamadanLog(1448)
        for (n in listOf(21, 23, 25, 27, 29)) log = log.withDeed(Deed.TARAWEEH, n, true)
        log = log.withDeed(Deed.TARAWEEH, 22, true)
        val stats = BadgeStats.of(log, DayBook(emptyMap()), emptyMap())
        assertEquals(5, stats.oddNights)
        assertTrue(Certificate.QADR.unlocked(stats, 30))
        assertEquals(Tier.DIAMOND, Badges.byId("qadr")!!.tier(stats))
    }

    @Test
    fun everyBadgeHasFourRisingTiers() {
        for (b in Badges.all) {
            assertEquals(b.id, 4, b.tiers.size)
            assertEquals(b.id, b.tiers.sorted(), b.tiers)
            assertEquals(b.id, b.tiers.size, b.tiers.toSet().size)
        }
        assertEquals(Badges.all.size, Badges.all.map { it.id }.toSet().size)
    }
}

class CalculatorsTest {
    @Test
    fun zakatOnSilverNisab() {
        val r = Zakat.calculate(
            ZakatInput(goldTola = 2.0, goldRatePerTola = 400_000.0, silverRatePerTola = 4_700.0, cashAndBank = 100_000.0),
        )
        assertEquals(52.5 * 4_700.0, r.nisab, 0.01)
        assertTrue(r.isDue)
        assertEquals((800_000.0 + 100_000.0) * 0.025, r.zakat, 0.01)
    }

    @Test
    fun noZakatBelowNisab() {
        val r = Zakat.calculate(ZakatInput(silverRatePerTola = 4_700.0, cashAndBank = 100_000.0, debtsDue = 10_000.0))
        assertFalse(r.isDue)
        assertEquals(0.0, r.zakat, 0.0)
    }

    @Test
    fun fitranaAndFidya() {
        assertEquals(1_500L, Fitrana.fitrana(5, 300))
        assertEquals(9_000L, Fitrana.fidya(30, 300))
    }

    @Test
    fun qiblaBearings() {
        val karachi = QiblaCalc.bearing(24.8607, 67.0011)
        assertTrue("Karachi $karachi", karachi in 265.0..270.0)
        val london = QiblaCalc.bearing(51.5074, -0.1278)
        assertTrue("London $london", london in 117.0..121.0)
    }

    @Test
    fun customLocationBorrowsNearestCity() {
        val c = Cities.custom(31.55, 74.34, "Asia/Karachi")
        assertEquals(Cities.GPS_ID, c.id)
        assertEquals(CalcMethod.KARACHI, c.method)
        assertEquals(Region.SOUTH_ASIA, c.region)
        assertTrue(c.name.en.contains("Lahore"))
    }
}
