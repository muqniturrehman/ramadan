package com.ramadanrise.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TasbeehTest {
    /** Counts [n] times from [s] and returns the final state and every event, in order. */
    private fun run(s: TasbeehState, n: Int, goal: Int = 33): Pair<TasbeehState, List<TasbeehEvent>> {
        var cur = s
        val events = mutableListOf<TasbeehEvent>()
        repeat(n) {
            val (next, ev) = Tasbeeh.tap(cur, goal)
            cur = next
            events += ev
        }
        return cur to events
    }

    private fun indexesOf(events: List<TasbeehEvent>, e: TasbeehEvent) = events.withIndex().filter { it.value == e }.map { it.index + 1 }

    @Test
    fun tasbihFatimahIs33_33_34AndMovesOnByItself() {
        val (end, ev) = run(TasbeehState("tasbih_fatimah"), 100)
        assertEquals(listOf(33, 66), indexesOf(ev, TasbeehEvent.STEP))
        // The 33rd Allahu Akbar fills the ring; the 34th is the imam bead and finishes the set.
        assertEquals(listOf(99), indexesOf(ev, TasbeehEvent.ROUND))
        assertEquals(listOf(100), indexesOf(ev, TasbeehEvent.DONE))
        assertEquals(TasbeehState("tasbih_fatimah", 2, 34), end)
        assertTrue(Tasbeeh.finished(end, 33))
        assertEquals(100 to 100, Tasbeeh.setProgress(end))
        // A finished set ignores further counts until it is started again.
        assertEquals(end to TasbeehEvent.NONE, Tasbeeh.tap(end, 33))
    }

    @Test
    fun afterPrayerIs33_33_33ThenOneTahlil() {
        val (end, ev) = run(TasbeehState("after_prayer"), 100)
        assertEquals(listOf(33, 66, 99), indexesOf(ev, TasbeehEvent.STEP))
        assertEquals(listOf(100), indexesOf(ev, TasbeehEvent.DONE))
        assertEquals(3, end.step)
        assertEquals("33 · 33 · 33 + 1", Tasbeeh.byId("after_prayer").pattern)
        assertEquals(100, Tasbeeh.byId("after_prayer").total)
        // Waiting for the tahlil: the ring is full and the imam bead is due.
        assertEquals(BeadView(33, ImamBead.DUE, 1), Tasbeeh.beads(0, 1))
        assertEquals(ImamBead.LIT, Tasbeeh.beads(1, 1).imam)
    }

    @Test
    fun hundredIsThreeRoundsAndTheImamBead() {
        val (end, ev) = run(TasbeehState("subhanallahi_wa_bihamdihi"), 140)
        assertEquals(listOf(33, 66, 99, 133), indexesOf(ev, TasbeehEvent.ROUND))
        assertEquals(listOf(100), indexesOf(ev, TasbeehEvent.TARGET))
        assertTrue(TasbeehEvent.DONE !in ev && TasbeehEvent.NONE !in ev)
        // A single phrase can go on past its target.
        assertEquals(140, end.count)
        assertFalse(Tasbeeh.finished(end, 33))
        assertEquals(BeadView(33, ImamBead.DUE, 3), Tasbeeh.beads(99, 100))
        assertEquals(BeadView(33, ImamBead.LIT, 4), Tasbeeh.beads(100, 100))
        assertEquals(1, Tasbeeh.beads(101, 100).lit)
        assertEquals(ImamBead.LIT, Tasbeeh.beads(101, 100).imam)
    }

    @Test
    fun ownGoalAndNoLimit() {
        val (_, ev33) = run(TasbeehState("subhanallah"), 40, goal = 33)
        assertEquals(listOf(33), indexesOf(ev33, TasbeehEvent.TARGET))
        assertEquals(BeadView(33, ImamBead.LIT, 1), Tasbeeh.beads(33, 33))
        val (_, ev99) = run(TasbeehState("subhanallah"), 99, goal = 99)
        assertEquals(listOf(33, 66), indexesOf(ev99, TasbeehEvent.ROUND))
        assertEquals(listOf(99), indexesOf(ev99, TasbeehEvent.TARGET))
        // No limit: the ring just goes round.
        val (end, evFree) = run(TasbeehState(Tasbeeh.FREE), 70, goal = 0)
        assertEquals(listOf(33, 66), indexesOf(evFree, TasbeehEvent.ROUND))
        assertNull(Tasbeeh.target(Tasbeeh.byId(Tasbeeh.FREE), 0, 0))
        assertEquals(BeadView(4, ImamBead.DIM, 3), Tasbeeh.beads(end.count, null))
        assertEquals(BeadView(0, ImamBead.DIM, 1), Tasbeeh.beads(0, null))
        // A goal of 1000 ends part way round the ring.
        assertEquals(BeadView(10, ImamBead.LIT, 31), Tasbeeh.beads(1000, 1000))
    }

    @Test
    fun stateAndPrefsSurviveSaving() {
        val s = TasbeehState("tasbih_fatimah", 1, 12)
        assertEquals(s, TasbeehState.decode(s.encode()))
        assertNull(TasbeehState.decode("nope;0;1"))
        assertNull(TasbeehState.decode("tasbih_fatimah;7;1"))
        assertNull(TasbeehState.decode("tasbih_fatimah;0;-3"))
        assertNull(TasbeehState.decode(null))
        val p = TasbeehPrefs(goal = 0, vibrate = false, volumeKeys = true)
        assertEquals(p, TasbeehPrefs.decode(p.encode()))
        assertEquals(TasbeehPrefs(), TasbeehPrefs.decode("77;x"))
    }

    @Test
    fun theShelfKeepsOnlyStartedCounts() {
        val m = mapOf(
            "istighfar_100" to TasbeehState("istighfar_100", 0, 40),
            "tasbih_fatimah" to TasbeehState("tasbih_fatimah", 1, 5),
            "subhanallah" to TasbeehState("subhanallah", 0, 0),
        )
        val back = TasbeehState.decodeShelf(TasbeehState.encodeShelf(m))
        assertEquals(m - "subhanallah", back)
        assertTrue(TasbeehState.decodeShelf("junk,istighfar_100;0;3,,nope;1;1").keys == setOf("istighfar_100"))
        assertTrue(TasbeehState.decodeShelf(null).isEmpty())
    }

    @Test
    fun everyPresetIsComplete() {
        assertNotNull(Tasbeeh.find(Tasbeeh.DEFAULT))
        assertEquals(Tasbeeh.presets.size, Tasbeeh.presets.map { it.id }.toSet().size)
        Tasbeeh.presets.forEach { p ->
            assertTrue(p.id, p.steps.isNotEmpty())
            assertTrue(p.id, p.title.en.isNotBlank() && p.title.ur.isNotBlank())
            if (p.id != Tasbeeh.FREE) {
                assertTrue(p.id, p.steps.all { it.arabic.isNotBlank() && it.translit.isNotBlank() })
                assertNotNull(p.id, p.virtue)
                assertNotNull(p.id, p.source)
            }
            if (p.guided) assertEquals(p.id, 100, p.total)
            if (p.group == TasbeehGroup.ANY) assertNull(p.id, p.steps[0].target)
            if (p.group == TasbeehGroup.HUNDRED) assertEquals(p.id, 100, p.steps[0].target)
        }
    }
}
