package com.maruf.bcsprostuti.plan

import com.maruf.bcsprostuti.content.AppConfig
import com.maruf.bcsprostuti.content.RoutineDoc
import com.maruf.bcsprostuti.content.RoutinePlan
import com.maruf.bcsprostuti.data.TrackState
import com.maruf.bcsprostuti.settings.Knobs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate

class RoutineEngineTest {
    private val root = File(System.getProperty("user.dir")!!).let { if (File(it, "content").exists()) it else it.parentFile!! }
    private val plan = RoutinePlan(RoutineDoc.parse(File(root, "content/routine/batch-precision-v4.json").readText()))
    private val cfg = AppConfig.parse(File(root, "content/config.json").readText())

    /** 2026-12-01 is a Tuesday (Day 1 of the restart). */
    private val start = LocalDate.of(2026, 12, 1).toEpochDay()

    private inner class Sim(val knobs: Knobs = Knobs(weeklyExam = true, weeklyExamDay = 5), val due: Int = 0) {
        val tasks = mutableListOf<Pair<PlannedTask, Boolean>>()
        val tracks = HashMap<String, TrackState>()
        fun day(today: Long): List<PlannedTask> {
            val open = tasks.filter { !it.second }.map { it.first.trackKey }.toSet()
            val out = PlanEngine.plan(PlanInput(today, knobs, cfg, open, tracks.toMap(), routine = plan, dueMistakes = due))
            out.trackUpdates.forEach { tracks[it.trackKey] = it }
            out.tasks.forEach { tasks += it to false }
            return out.tasks
        }
        fun tick(pred: (PlannedTask) -> Boolean = { true }) {
            for (i in tasks.indices) {
                val (t, done) = tasks[i]
                if (done || !pred(t)) continue
                tasks[i] = t to true
                val cv = t.cursorValue ?: continue
                val cur = tracks[t.trackKey] ?: TrackState(t.trackKey)
                PlanEngine.cursorAfterStatusChange(cur, cv, true)?.let { tracks[it.trackKey] = it }
            }
        }
    }

    @Test
    fun routineHas112DaysAndExpectedFirstDay() {
        assertEquals(112, plan.size)
        val (w, d) = plan.days[0]
        assertEquals(1, w.week)
        assertEquals(listOf("ABASE", "ABATE", "ABDICATE", "ABERRANT", "ABEYANCE"), d.vocab!!.words)
        assertEquals("৪১৩–৪২১", d.main!!.pages)
        assertEquals(413..421, RoutinePlan.pageRange(d.main!!.pages))
    }

    @Test
    fun dayOneIsFiveRoutineSlotsAndNoRotationTasks() {
        val t = Sim().day(start)
        assertEquals(5, t.count { it.type == TaskType.ROUTINE })
        assertEquals(4, t.count { it.mandatory })
        assertTrue(t.none { it.type in TaskType.ROTATION_TYPES })
        assertTrue(t.first { it.trackKey == Tracks.routine("vocab") }.title.contains("ABASE"))
        assertTrue(t.all { it.ref.endsWith(":1") })
    }

    @Test
    fun eachSlotAdvancesOnlyWhenTicked() {
        val sim = Sim()
        sim.day(start)
        sim.tick { it.trackKey != Tracks.routine("main") } // main left unfinished
        val d2 = sim.day(start + 1)
        assertTrue(d2.none { it.trackKey == Tracks.routine("main") })
        assertEquals("math:2", d2.first { it.trackKey == Tracks.routine("math") }.ref)
        sim.tick()
        val d3 = sim.day(start + 2)
        assertEquals("main:2", d3.first { it.trackKey == Tracks.routine("main") }.ref)
    }

    @Test
    fun emptyExtraOnDaySevenKeepsSlotsAligned() {
        val sim = Sim()
        for (i in 0L until 6) { sim.day(start + i); sim.tick() }
        val d7 = sim.day(start + 6)
        assertTrue("Day 7 has no Extra", d7.none { it.trackKey == Tracks.routine("extra") })
        sim.tick()
        val d8 = sim.day(start + 7)
        assertEquals("extra:8", d8.first { it.trackKey == Tracks.routine("extra") }.ref)
        assertEquals("main:8", d8.first { it.trackKey == Tracks.routine("main") }.ref)
    }

    @Test
    fun weeklyExamOnFridayOnly() {
        val sim = Sim()
        for (i in 0L until 7) {
            val day = start + i
            val tasks = sim.day(day)
            val isFriday = LocalDate.ofEpochDay(day).dayOfWeek == DayOfWeek.FRIDAY
            assertEquals("day $i", isFriday, tasks.any { it.type == TaskType.EXAM })
            sim.tick()
        }
    }

    @Test
    fun mistakeReviewTaskWhenSomethingIsDue() {
        assertTrue(Sim(due = 3).day(start).any { it.type == TaskType.REVIEW && it.title.contains("৩") })
        assertFalse(Sim(due = 0).day(start).any { it.type == TaskType.REVIEW })
    }

    @Test
    fun routineContinuesAfterLastDay() {
        val sim = Sim(knobs = Knobs(weeklyExam = false))
        for (i in 0L until 112) { sim.day(start + i); sim.tick() }
        val next = sim.day(start + 112)
        assertEquals("main:1", next.first { it.trackKey == Tracks.routine("main") }.ref)
        assertTrue(next.first { it.trackKey == Tracks.routine("main") }.subtitle.contains("রাউন্ড ২"))
    }

    @Test
    fun waitingForRoutineStartMeansNoStudyTasks() {
        val out = PlanEngine.plan(PlanInput(start, Knobs(weeklyExam = false), cfg, emptySet(), emptyMap(), routine = null, rotation = false, dueMistakes = 4))
        assertTrue(out.tasks.none { it.type == TaskType.ROUTINE || it.type in TaskType.ROTATION_TYPES })
        assertEquals(listOf(TaskType.REVIEW), out.tasks.map { it.type })
    }
}
