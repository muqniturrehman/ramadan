package com.ramadanrise.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ramadanrise.app.core.AppClock
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.DayBook
import com.ramadanrise.app.core.Deed
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.GroupScore
import com.ramadanrise.app.core.NameCheck
import com.ramadanrise.app.core.PrayerMark
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.Salah
import com.ramadanrise.app.data.GroupException
import com.ramadanrise.app.data.GroupProblem
import com.ramadanrise.app.data.Groups
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.data.SampleGroups
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Group scores, the name check, and the group flow on the made-up backend. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GroupsTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val settings = AppSettings(onboardingDone = true, cityId = "lahore", displayName = "Aisha")
    private val pk = ZoneId.of("Asia/Karachi")
    private val period = RamadanCalendar.relevant(LocalDate.of(2027, 2, 20), settings)

    @Before
    fun reset() {
        Repo.resetForTests()
        Repo.init(ctx)
        Repo.updateSettings { settings }
        Groups.resetForTests(ctx, SampleGroups())
        AppClock.offsetSeconds = AppClock.offsetFor(ZonedDateTime.of(2027, 2, 20, 14, 0, 0, 0, pk))
    }

    @After
    fun clock() {
        AppClock.offsetSeconds = 0
    }

    private fun book(vararg days: Pair<LocalDate, PrayerMark>): DayBook {
        var b = DayBook()
        for ((d, m) in days) for (s in Salah.entries) b = b.withMark(d, s, m)
        return b
    }

    // ------------------------------------------------------------------ scores

    @Test
    fun excusedScoresExactlyLikeKept() {
        val today = period.start.plusDays(9)
        var kept = RamadanLog(period.hijriYear)
        var excused = RamadanLog(period.hijriYear)
        for (d in 1..10) {
            kept = kept.withFast(d, FastMark.FASTED)
            excused = excused.withFast(d, if (d in 4..8) FastMark.EXCUSED else FastMark.FASTED)
        }
        val days = (0L..9L).map { period.start.plusDays(it) }
        val keptBook = book(*days.map { it to PrayerMark.PRAYED }.toTypedArray())
        val excusedBook = book(*days.map { it to (if (it.dayOfMonth % 2 == 0) PrayerMark.EXCUSED else PrayerMark.PRAYED) }.toTypedArray())
        // Nothing a board shows can tell the two apart.
        assertEquals(GroupScore.standing(today, keptBook, kept, period), GroupScore.standing(today, excusedBook, excused, period))
    }

    @Test
    fun pointsAddUpAndStartWithRamadan() {
        val first = period.start
        var log = RamadanLog(period.hijriYear).withFast(1, FastMark.FASTED).withDeed(Deed.TARAWEEH, 1, true).withDeed(Deed.QURAN, 1, true)
        log = log.withDeed(Deed.PRAYERS, 1, true) // counted from the prayer log instead, never twice
        val b = DayBook().withMark(first, Salah.FAJR, PrayerMark.JAMAAT).withMark(first, Salah.DHUHR, PrayerMark.PRAYED)
            .withMark(first, Salah.ASR, PrayerMark.LATE).withMark(first, Salah.MAGHRIB, PrayerMark.MISSED)
        val s = GroupScore.standing(first, b, log, period)
        assertEquals(GroupScore.FAST + GroupScore.TARAWEEH + GroupScore.QURAN + GroupScore.JAMAAT + GroupScore.PRAYER + GroupScore.LATE, s.points)
        assertEquals(1, s.fasts)

        // The day before Ramadan: prayers count for the week, nothing for Ramadan.
        val before = GroupScore.standing(first.minusDays(1), book(first.minusDays(1) to PrayerMark.PRAYED), log, period)
        assertEquals(0, before.points)
        assertEquals(0, before.fasts)
        assertTrue(before.week >= 5 * GroupScore.PRAYER)
    }

    @Test
    fun aDayNeverPassesTheServerLimit() {
        var log = RamadanLog(period.hijriYear).withFast(1, FastMark.FASTED)
        for (d in Deed.entries) log = log.withDeed(d, 1, true)
        val b = book(period.start to PrayerMark.JAMAAT)
        assertEquals(GroupScore.DAY_MAX, GroupScore.day(period.start, b, log, period))
        // firebase/firestore.rules allows 30 such days and 7 for a week.
        assertEquals(35, GroupScore.DAY_MAX)
    }

    @Test
    fun weekKeysFollowIsoWeeks() {
        assertEquals("2026-W53", GroupScore.weekKey(LocalDate.of(2026, 12, 31)))
        assertEquals("2026-W53", GroupScore.weekKey(LocalDate.of(2027, 1, 3)))
        assertEquals("2027-W01", GroupScore.weekKey(LocalDate.of(2027, 1, 4)))
        assertEquals("2027-W07", GroupScore.weekKey(LocalDate.of(2027, 2, 20)))
    }

    // -------------------------------------------------------------- name check

    @Test
    fun namesAreChecked() {
        listOf("Aisha", "Bilal Khan", "Umm Hamza", "Shital", "Bahar Amin", "Ali-Raza", "Dr. Saad", "عائشہ", "محمد علی").forEach {
            assertNull(it, NameCheck.problem(it, 24))
        }
        listOf("A", " ", "www.mysite.pk", "me@mail.com", "call 03001234567", "Fuck you", "shit", "chutiya123", "Bhen chod", "Ali <3", "x".repeat(25)).forEach {
            assertNotNull(it, NameCheck.problem(it, 24))
        }
        assertNull(NameCheck.problem("Khan family of Model Town", 40))
    }

    @Test
    fun codesAreNormalised() {
        assertEquals("KHN234", Groups.normalise(" khn-2 34 "))
        assertEquals("", Groups.normalise("OIL01"))
        assertTrue(Groups.isCode("KHN234"))
        assertFalse(Groups.isCode("KHN23"))
        assertFalse(Groups.isCode("KHNI34"))
    }

    // ------------------------------------------------------------- group flow

    @Test
    fun startJoinLeaveAndDelete() = runBlocking {
        val mine = Groups.create("Office friends")
        assertTrue(Groups.isCode(mine.code))
        assertEquals(listOf(true), Groups.mine.value.map { it.owned })

        val khan = Groups.join(Groups.SAMPLE_CODE)
        assertEquals(7, khan.members.size)
        assertEquals("Aisha", khan.members.first { it.uid == Groups.myUid() }.name)
        assertEquals(2, Groups.mine.value.size)
        assertFalse(Groups.mine.value.first { it.code == Groups.SAMPLE_CODE }.owned)

        Groups.hide(Groups.SAMPLE_CODE, "sample_2")
        assertEquals(setOf("sample_2"), Groups.hidden.value[Groups.SAMPLE_CODE])

        Groups.leave(Groups.SAMPLE_CODE)
        assertEquals(listOf(mine.code), Groups.mine.value.map { it.code })
        assertNull(Groups.hidden.value[Groups.SAMPLE_CODE])

        Groups.agree()
        Groups.deleteMyData()
        assertTrue(Groups.mine.value.isEmpty())
        assertFalse(Groups.agreed.value)
    }

    @Test
    fun syncSendsOnlyChangesAndNeverABadName() = runBlocking {
        val backend = CountingGroups()
        Groups.resetForTests(ctx, backend)
        Groups.join(Groups.SAMPLE_CODE)
        val joined = backend.pushes
        Groups.sync(force = true)
        assertEquals("nothing changed, nothing sent", joined, backend.pushes)

        Repo.setPrayer(LocalDate.of(2027, 2, 20), Salah.FAJR, PrayerMark.JAMAAT)
        Groups.sync(force = true)
        assertEquals(joined + 1, backend.pushes)

        Repo.updateSettings { it.copy(displayName = "www.spam.com") }
        Repo.setPrayer(LocalDate.of(2027, 2, 20), Salah.DHUHR, PrayerMark.PRAYED)
        Groups.sync(force = true)
        assertEquals(joined + 1, backend.pushes)
    }

    @Test
    fun noBackendMeansNoGroups() = runBlocking {
        Groups.resetForTests(ctx, null)
        assertFalse(Groups.available)
        try {
            Groups.create("Fam")
            fail("created a group without a backend")
        } catch (e: GroupException) {
            assertEquals(GroupProblem.NOT_SET_UP, e.problem)
        }
        Groups.sync(force = true) // quietly nothing
    }

    /** The made-up backend, counting what it is sent. */
    private class CountingGroups(private val inner: SampleGroups = SampleGroups()) : com.ramadanrise.app.data.GroupBackend by inner {
        var pushes = 0
        override suspend fun push(code: String, entry: com.ramadanrise.app.data.Entry) {
            pushes++
            inner.push(code, entry)
        }
    }
}
