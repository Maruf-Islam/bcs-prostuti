package com.maruf.bcsprostuti.plan

import com.maruf.bcsprostuti.content.AppConfig
import com.maruf.bcsprostuti.content.LiteratureDef
import com.maruf.bcsprostuti.content.SubjectDef
import com.maruf.bcsprostuti.content.TopicDef
import com.maruf.bcsprostuti.data.TrackState
import com.maruf.bcsprostuti.settings.Knobs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanEngineTest {

    private val flex = listOf("a", "b", "c", "d", "e", "f", "g")

    private fun config() = AppConfig(
        subjects = (listOf("bangladesh") + flex).map { SubjectDef(it, it, it, 10, "flexible") },
        bangladeshSubject = "bangladesh",
        flexibleSubjects = flex,
        memoTopics = (1..13).map { TopicDef("m$it", "Memo $it") },
        grammarTopics = (1..5).map { TopicDef("g$it", "G$it") },
        literature = LiteratureDef(
            alternate = true,
            bangla = (1..3).map { TopicDef("b$it", "B$it") },
            english = (1..3).map { TopicDef("e$it", "E$it") },
        ),
    )

    private data class SimTask(val p: PlannedTask, val day: Long, var done: Boolean = false)

    /** In-memory stand-in for PlanRepository: same open-track and cursor-on-tick rules. */
    private inner class Sim(
        val knobs: Knobs = Knobs(weeklyExam = false),
        val vocab: List<String> = (1..20).map { "w$it" },
        val memo: Map<String, MemoPool> = (1..13).associate { "m$it" to MemoPool((1..10).map { i -> "m$it-$i" }, emptyList()) },
        val chapters: Map<String, List<ChapterRef>> = emptyMap(),
        val scores: Map<String, Double> = emptyMap(),
    ) {
        val tasks = mutableListOf<SimTask>()
        val tracks = HashMap<String, TrackState>()

        fun day(today: Long, catchUp: Boolean = false): List<PlannedTask> {
            val open = tasks.filter { !it.done }.map { it.p.trackKey }.toSet()
            val out = PlanEngine.plan(
                PlanInput(
                    today = today, knobs = knobs, config = config(), openTrackKeys = open, tracks = tracks.toMap(),
                    vocabRealIds = vocab, vocabWords = vocab.associateWith { it }, vocabReviewOrder = vocab,
                    memoItems = memo, chapters = chapters, topicScores = scores, catchUp = catchUp,
                ),
            )
            out.trackUpdates.forEach { tracks[it.trackKey] = it }
            out.tasks.forEach { tasks += SimTask(it, today) }
            return out.tasks
        }

        fun tick(pred: (PlannedTask) -> Boolean = { true }) {
            tasks.filter { !it.done && pred(it.p) }.forEach { t ->
                t.done = true
                val cv = t.p.cursorValue
                if (cv != null && t.p.type in TaskType.CURSOR_ON_TICK) {
                    val cur = tracks[t.p.trackKey] ?: TrackState(t.p.trackKey)
                    PlanEngine.cursorAfterStatusChange(cur, cv, true)?.let { tracks[it.trackKey] = it }
                }
            }
        }
    }

    @Test
    fun firstDayHasEveryTrack() {
        val tasks = Sim().day(0)
        assertEquals(1, tasks.count { it.type == TaskType.VOCAB })
        assertEquals(3, tasks.count { it.type == TaskType.MEMO })
        assertEquals(1, tasks.count { it.type == TaskType.GRAMMAR })
        assertEquals(1, tasks.count { it.type == TaskType.LITERATURE })
        assertEquals(1 + flex.size, tasks.count { it.type == TaskType.CHAPTER })
        assertEquals(6, tasks.count { it.mandatory })
        assertTrue(tasks.filter { it.type == TaskType.CHAPTER }.none { it.mandatory })
    }

    @Test
    fun memoTopicsRoundRobinThroughWholePoolBeforeRepeating() {
        val sim = Sim()
        val days = (0L until 5).map { d ->
            sim.day(d).filter { it.type == TaskType.MEMO }.map { it.ref }.also { sim.tick() }
        }
        // 13 topics, 3 a day: days 0-3 cover 12 different topics, day 4 brings the 13th.
        assertEquals(12, days.take(4).flatten().toSet().size)
        assertTrue("m13" in days[4])
        assertEquals(13, days.flatten().toSet().size)
    }

    @Test
    fun weakTopicComesBackSooner() {
        val sim = Sim(scores = mapOf("m13" to 0.2))
        for (d in 0L until 6) { sim.day(d); sim.tick() }
        val m13Days = sim.tasks.filter { it.p.ref == "m13" }.map { it.day }
        val m1Days = sim.tasks.filter { it.p.ref == "m1" }.map { it.day }
        assertTrue("weak topic should appear more often", m13Days.size > m1Days.size)
    }

    @Test
    fun untickedTasksCarryOverAndDoNotPileUp() {
        val sim = Sim()
        sim.day(0)
        val day1 = sim.day(1)
        assertTrue("nothing new while every track has an open task", day1.isEmpty())
        assertEquals(14, sim.tasks.count { !it.done })
    }

    @Test
    fun chapterCursorAdvancesOnlyWhenTicked() {
        val ch = mapOf("a" to (1..3).map { ChapterRef("a$it", "A$it", null, null) })
        val sim = Sim(chapters = ch)
        assertEquals("a1", sim.day(0).first { it.trackKey == Tracks.subject("a") }.ref)
        assertTrue(sim.day(1).none { it.trackKey == Tracks.subject("a") })
        sim.tick { it.trackKey == Tracks.subject("a") }
        assertEquals("a2", sim.day(2).first { it.trackKey == Tracks.subject("a") }.ref)
    }

    @Test
    fun grammarAdvancesOnTickOnly() {
        val sim = Sim()
        assertEquals("g1", sim.day(0).first { it.type == TaskType.GRAMMAR }.ref)
        sim.tick()
        assertEquals("g2", sim.day(1).first { it.type == TaskType.GRAMMAR }.ref)
        assertTrue(sim.day(2).none { it.type == TaskType.GRAMMAR })
        sim.tick { it.type == TaskType.GRAMMAR }
        assertEquals("g3", sim.day(3).first { it.type == TaskType.GRAMMAR }.ref)
    }

    @Test
    fun literatureAlternatesBanglaAndEnglish() {
        val sim = Sim()
        val refs = (0L until 4).map { d -> sim.day(d).first { it.type == TaskType.LITERATURE }.ref.also { sim.tick() } }
        assertEquals(listOf("b1", "e1", "b2", "e2"), refs)
    }

    @Test
    fun catchUpDayPausesFlexibleTasksOnly() {
        val sim = Sim()
        sim.day(0); sim.tick()
        val day1 = sim.day(1, catchUp = true)
        assertTrue(day1.none { it.type == TaskType.CHAPTER })
        assertEquals(6, day1.count { it.mandatory })
        val day2 = sim.day(2)
        assertEquals(1 + flex.size, day2.count { it.type == TaskType.CHAPTER })
    }

    @Test
    fun subjectsPerDayRotates() {
        val sim = Sim(knobs = Knobs(subjectsPerDay = 3, weeklyExam = false))
        val days = (0L until 3).map { d ->
            sim.day(d).filter { it.type == TaskType.CHAPTER && it.trackKey != Tracks.subject("bangladesh") }
                .map { it.trackKey.removePrefix("subject:") }.also { sim.tick() }
        }
        assertEquals(listOf("a", "b", "c"), days[0])
        assertEquals(listOf("d", "e", "f"), days[1])
        assertEquals(listOf("g", "a", "b"), days[2])
    }

    @Test
    fun openFlexibleTasksCountTowardDailyLimit() {
        val sim = Sim(knobs = Knobs(subjectsPerDay = 3, weeklyExam = false))
        sim.day(0)
        sim.tick { it.trackKey == Tracks.subject("a") }
        val newFlex = sim.day(1).filter { it.type == TaskType.CHAPTER && it.trackKey != Tracks.subject("bangladesh") }
        assertEquals(listOf(Tracks.subject("d")), newFlex.map { it.trackKey })
    }

    @Test
    fun vocabNeverRepeatsUntilExhaustedThenReviews() {
        val sim = Sim(vocab = (1..12).map { "w$it" })
        val d0 = sim.day(0).first { it.type == TaskType.VOCAB }; sim.tick()
        val d1 = sim.day(1).first { it.type == TaskType.VOCAB }; sim.tick()
        val d2 = sim.day(2).first { it.type == TaskType.VOCAB }
        assertEquals((1..5).map { "w$it" }, d0.items)
        assertEquals((6..10).map { "w$it" }, d1.items)
        assertEquals(listOf("w11", "w12"), d2.items.take(2))
        assertEquals(5, d2.items.size)
        assertTrue(d2.title.contains("review"))
        assertEquals(12, (d0.items + d1.items + d2.items.take(2)).toSet().size)
    }

    @Test
    fun memoItemsNeverRepeatUntilPoolExhausted() {
        val ids = (0 until 10).map { "i$it" }
        val (a, c1) = PlanEngine.takeWrapping(ids, 0, 7)
        assertEquals(ids.take(7), a)
        val (b, c2) = PlanEngine.takeWrapping(ids, c1, 7)
        assertEquals(listOf("i7", "i8", "i9", "i0", "i1", "i2", "i3"), b)
        assertEquals(4, c2)
    }

    @Test
    fun sampleItemsOnlyWhileNoRealItems() {
        val sampleOnly = Sim(memo = (1..13).associate { "m$it" to MemoPool(emptyList(), listOf("s$it")) })
        val t = sampleOnly.day(0).first { it.type == TaskType.MEMO }
        assertTrue(t.items.all { it.startsWith("s") })
        assertTrue(sampleOnly.tracks.keys.any { it.endsWith(":sample") })

        val mixed = Sim(memo = (1..13).associate { "m$it" to MemoPool(listOf("r$it"), listOf("s$it")) })
        assertTrue(mixed.day(0).filter { it.type == TaskType.MEMO }.all { m -> m.items.all { it.startsWith("r") } })
    }

    @Test
    fun longChapterIsSplitIntoPageSteps() {
        val ch = mapOf("bangladesh" to listOf(ChapterRef("bd1", "সংবিধান", 101, 140)))
        val t = Sim(chapters = ch).day(0).first { it.trackKey == Tracks.subject("bangladesh") }
        assertEquals(4, t.subtasks.size)
        assertEquals("pages:131-140", t.subtasks.last().ref)
    }

    @Test
    fun untickRevertsCursorOnlyIfNothingMovedPast() {
        val s = TrackState("grammar", cursor = 3)
        assertEquals(2, PlanEngine.cursorAfterStatusChange(s, 2, done = false)?.cursor)
        assertEquals(null, PlanEngine.cursorAfterStatusChange(s, 1, done = false))
        assertEquals(null, PlanEngine.cursorAfterStatusChange(s, 1, done = true))
        assertEquals(4, PlanEngine.cursorAfterStatusChange(s, 3, done = true)?.cursor)
    }

    @Test
    fun emptyContentStillGivesARoutine() {
        val t = Sim(vocab = emptyList(), memo = emptyMap()).day(0)
        assertFalse(t.any { it.type == TaskType.VOCAB })
        assertEquals(3, t.count { it.type == TaskType.MEMO })
        assertTrue(t.first { it.type == TaskType.MEMO }.subtitle.contains("from the book"))
    }
}
