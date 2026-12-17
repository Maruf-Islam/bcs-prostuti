package com.maruf.bcsprostuti.mistakes

import com.maruf.bcsprostuti.content.ContentParser
import com.maruf.bcsprostuti.content.ParsedFile
import com.maruf.bcsprostuti.data.MistakeItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Duration
import java.time.Instant

class SrsTest {
    private val t0 = Instant.parse("2026-11-30T10:00:00Z")
    private fun item(streak: Int = 0, reviews: Int = 0, last: Instant? = null, wrong: Int = 1) = MistakeItem(
        id = "x", subject = "s", question = "q", options = listOf("a", "b"), answer = "a",
        streak = streak, reviews = reviews, wrongCount = wrong, lastReviewed = last?.toString(),
    )

    @Test
    fun intervalsFollowWebApp() {
        assertEquals(listOf(1, 1, 3, 7, 21, 21), (0..5).map { Srs.intervalDays(it) })
    }

    @Test
    fun dueAndStatus() {
        assertTrue(Srs.isDue(item(), t0))
        assertEquals(Srs.STATUS_NEW, Srs.status(item()))
        val reviewed = item(streak = 2, reviews = 2, last = t0)
        assertFalse(Srs.isDue(reviewed, t0.plus(Duration.ofDays(2))))
        assertTrue(Srs.isDue(reviewed, t0.plus(Duration.ofDays(3))))
        assertEquals(Srs.STATUS_LEARNING, Srs.status(reviewed))
        assertEquals(Srs.STATUS_MASTERED, Srs.status(item(streak = 3, reviews = 3, last = t0)))
    }

    @Test
    fun answeringUpdatesStreak() {
        val right = Srs.onAnswer(item(streak = 1, reviews = 1, last = t0.minus(Duration.ofDays(1))), true, t0)
        assertEquals(2, right.streak)
        val wrong = Srs.onAnswer(right, false, t0, "b")
        assertEquals(0, wrong.streak)
        assertEquals(2, wrong.wrongCount)
        assertEquals("b", wrong.myAnswer)
    }

    @Test
    fun correctAnswersOnTheSameDayCountOnce() {
        // 10:00Z = 16:00 Dhaka; a second and third right answer the same Dhaka day don't grow the streak
        val first = Srs.onAnswer(item(streak = 0, reviews = 1, last = t0.minus(Duration.ofDays(1))), true, t0)
        assertEquals(1, first.streak)
        val again = Srs.onAnswer(first, true, t0.plus(Duration.ofHours(2)))
        val third = Srs.onAnswer(again, true, t0.plus(Duration.ofHours(4)))
        assertEquals(1, third.streak)
        assertEquals(4, third.reviews) // reviews and lastReviewed still update
        assertEquals(t0.plus(Duration.ofHours(4)).toString(), third.lastReviewed)
        assertFalse(Srs.shouldGraduate(third))
    }

    @Test
    fun dayBoundaryFollowsTheZone() {
        // 17:30Z = 23:30 Dhaka; 18:30Z = 00:30 next day in Dhaka → a new day there, the same day in UTC
        val late = Instant.parse("2026-11-30T17:30:00Z")
        val m = item(streak = 1, reviews = 1, last = late)
        assertEquals(2, Srs.onAnswer(m, true, late.plus(Duration.ofHours(1))).streak)
        assertEquals(1, Srs.onAnswer(m, true, late.plus(Duration.ofHours(1)), zone = java.time.ZoneOffset.UTC).streak)
    }

    @Test
    fun neverReviewedCorrectAnswerCounts() {
        assertEquals(1, Srs.onAnswer(item(), true, t0).streak)
    }

    @Test
    fun threeDistinctDaysGraduate() {
        var m = item(streak = 0, reviews = 1, last = t0.minus(Duration.ofDays(1)))
        for (d in 0L..2L) {
            assertFalse(Srs.shouldGraduate(m))
            m = Srs.onAnswer(m, true, t0.plus(Duration.ofDays(d)))
        }
        assertEquals(3, m.streak)
        assertTrue(Srs.shouldGraduate(m))
        // a wrong answer in between resets it
        val reset = Srs.onAnswer(m.copy(streak = 2), false, t0.plus(Duration.ofDays(5)), "b")
        assertEquals(0, reset.streak)
        assertFalse(Srs.shouldGraduate(reset))
    }

    @Test
    fun onlyRealMcqsGraduateAndBecomeBankQuestions() {
        assertFalse(Srs.shouldGraduate(item(streak = 3).copy(options = emptyList())))
        assertFalse(Srs.shouldGraduate(item(streak = 3).copy(answer = "z")))
        val m = item(streak = 3).copy(
            id = "m-abc123", subject = "বাংলাদেশ বিষয়াবলি", topic = "", explanation = "ব্যাখ্যা",
            source = "প্রশ্নব্যাংক · ৬ ডিসেম্বর ২০২৬ (৪৪তম বিসিএস)", answerSource = "বই, পৃ. ৫",
        )
        val q = Srs.toQuestion(m)
        assertEquals("grad-abc123", q.id)
        assertEquals("অন্যান্য", q.topic)
        assertEquals("৪৪তম বিসিএস", q.source)
        assertEquals("high", q.confidence)
        assertEquals(m.options, q.options)
        assertEquals("ব্যাখ্যা", q.explanation)
        assertEquals("মডেল টেস্ট ৩", Srs.originalSource("মডেল টেস্ট ৩"))
    }

    @Test
    fun mergeKeepsMaxWrongAndLatestReviewAndIsIdempotent() {
        val old = item(streak = 3, reviews = 3, last = t0, wrong = 2)
        val stale = item(streak = 0, reviews = 0, last = null, wrong = 1)
        val m1 = Srs.merge(old, stale)
        assertEquals(3, m1.streak)
        assertEquals(2, m1.wrongCount)
        assertEquals(m1, Srs.merge(m1, stale))
        val newer = item(streak = 1, reviews = 4, last = t0.plusSeconds(60), wrong = 1)
        val m2 = Srs.merge(old, newer)
        assertEquals(1, m2.streak)
        assertEquals(2, m2.wrongCount)
    }

    @Test
    fun todayReviewRemainingNeverStacksAbovePerDay() {
        val today = t0.atZone(Srs.DHAKA).toLocalDate().toEpochDay()
        val many = (1..100).map { i -> item().copy(id = "m-$i") }
        // 100 due mistakes, perDay = 5 -> capped at 5, never stacks to 100
        assertEquals(5, Srs.todayReviewRemaining(many, perDay = 5, today = today, now = t0))
        // 2 already reviewed today -> 3 left
        val twoDone = many.mapIndexed { idx, m -> if (idx < 2) m.copy(lastReviewed = t0.toString(), reviews = 1, streak = 1) else m }
        assertEquals(3, Srs.todayReviewRemaining(twoDone, perDay = 5, today = today, now = t0))
        // completed batch today -> 0 left even if 95 due items remain in the bank
        assertEquals(0, Srs.todayReviewRemaining(many, perDay = 5, today = today, now = t0, completedBatchToday = true))
        // perDay = 0 -> 0
        assertEquals(0, Srs.todayReviewRemaining(many, perDay = 0, today = today, now = t0))
    }

    @Test
    fun normKeyIgnoresSpacesAndPunctuation() {
        assertEquals(Srs.normKey("কোনটি অব্যয়ীভাব সমাস?"), Srs.normKey("  কোনটি  অব্যয়ীভাব সমাস ।"))
    }

    @Test
    fun importsWebExportSkippingPlaceholders() {
        val root = File(System.getProperty("user.dir")!!).let { if (File(it, "content").exists()) it else it.parentFile!! }
        val f = File(root, "content/mistakes").listFiles()!!.first { it.extension == "json" }
        val r = ContentParser.parse(f.name, f.readText()) as ParsedFile.Mistakes
        assertEquals(2, r.skipped)
        assertEquals(119, r.items.size)
        assertTrue(r.items.all { it.options.isEmpty() || it.answer in it.options })
        assertEquals(5, r.items.count { it.options.isEmpty() }) // written questions: kept, but not used in MCQ quizzes
        assertEquals(r.items.size, r.items.map { it.id }.toSet().size)
    }
}
