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
        val right = Srs.onAnswer(item(streak = 1, reviews = 1, last = t0), true, t0)
        assertEquals(2, right.streak)
        val wrong = Srs.onAnswer(right, false, t0, "b")
        assertEquals(0, wrong.streak)
        assertEquals(2, wrong.wrongCount)
        assertEquals("b", wrong.myAnswer)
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
