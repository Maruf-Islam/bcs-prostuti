package com.maruf.bcsprostuti.exam

import com.maruf.bcsprostuti.data.MistakeItem
import com.maruf.bcsprostuti.data.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizTest {
    private fun q(i: Int, subject: String) = Question("q$i", subject, "t", null, "প্রশ্ন $i ($subject)", listOf("a", "b", "c", "d"), "a")
    private fun m(i: Int, subject: String) = MistakeItem("m$i", subject, "t", "ভুল $i ($subject)", listOf("a", "b", "c", "d"), "a", wrongCount = i)

    @Test
    fun weeklyMixesBankAndMistakesForThisWeeksSubjects() {
        val bank = (1..50).map { q(it, "বিজ্ঞান") } + (51..80).map { q(it, "অন্য") }
        val mist = (1..20).map { m(it, "বিজ্ঞান") } + (21..30).map { m(it, "অন্য") }
        val quiz = QuizBuilder.weekly(bank, mist, setOf("বিজ্ঞান"), 20, Random(1))
        assertEquals(20, quiz.size)
        assertTrue(quiz.all { it.subject == "বিজ্ঞান" })
        assertEquals(14, quiz.count { it.mistakeId == null })
        assertEquals(6, quiz.count { it.mistakeId != null })
        assertEquals(20, quiz.map { it.question }.toSet().size)
    }

    @Test
    fun weeklyFillsFromOtherSubjectsWhenShort() {
        val quiz = QuizBuilder.weekly(listOf(q(1, "বিজ্ঞান")), (1..10).map { m(it, "অন্য") }, setOf("বিজ্ঞান"), 5, Random(2))
        assertEquals(5, quiz.size)
    }

    @Test
    fun negativeMarking() {
        val qs = (1..10).map { QuizBuilder.fromQuestion(q(it, "s")) }
        val chosen = qs.mapIndexed { i, x -> x.key to (if (i < 6) "a" else if (i < 8) "b" else null) }.toMap()
        val s = QuizBuilder.score(qs, chosen)
        assertEquals(6, s.correct)
        assertEquals(2, s.wrong)
        assertEquals(2, s.skipped)
        assertEquals(5.0, s.net, 0.001)
        assertEquals(50, s.percent)
    }

    @Test
    fun allocationFollowsMarksAndRedistributesShortfall() {
        // 50 questions, বাংলা 30 : English 30 -> 25 / 25
        assertEquals(mapOf("bn" to 25, "en" to 25), QuizBuilder.allocate(50, mapOf("bn" to 30, "en" to 30), mapOf("bn" to 100, "en" to 100)))
        // 200 over the full BCS marks keeps the paper's proportions
        val marks = mapOf("a" to 30, "b" to 30, "c" to 25, "d" to 25, "e" to 20, "f" to 15, "g" to 15, "h" to 15, "i" to 15, "j" to 10)
        assertEquals(marks, QuizBuilder.allocate(200, marks, marks.mapValues { 999 }))
        // a subject with only 5 questions gives its unused share to the other one
        assertEquals(mapOf("bn" to 5, "en" to 45), QuizBuilder.allocate(50, mapOf("bn" to 30, "en" to 30), mapOf("bn" to 5, "en" to 100)))
    }
}
