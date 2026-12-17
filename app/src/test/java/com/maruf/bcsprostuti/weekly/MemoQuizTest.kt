package com.maruf.bcsprostuti.weekly

import com.maruf.bcsprostuti.data.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MemoQuizTest {
    private fun q(id: String, subject: String, topic: String, text: String, opts: List<String>, ans: String) =
        Question(id = id, subject = subject, topic = topic, chapterId = null, question = text, options = opts, answer = ans,
            explanation = "", source = "৪৪তম বিসিএস", bcs = 44, answerSource = "", confidence = "high")

    private val bank = listOf(
        q("b1", MemoQuiz.ENGLISH, "Synonym", "Synonym of ABATE is –", listOf("reduce", "rise", "grow", "fly"), "reduce"),
        q("b2", MemoQuiz.ENGLISH, "Computer", "Abate mode in ICT?", listOf("a", "b", "c", "d"), "a"),
        q("b3", MemoQuiz.BANGLA, "বিপরীতার্থক শব্দ", "'সৌম্য' শব্দের বিপরীত শব্দ কোনটি?", listOf("উগ্র", "শান্ত", "ধীর", "স্থির"), "উগ্র"),
    )

    @Test
    fun matchesBankQuestionInTheRightTopicOnly() {
        assertEquals("b1", MemoQuiz.match(MemoEntry("vocab", "Abate", "কমানো"), bank)?.id)
        assertEquals("b3", MemoQuiz.match(MemoEntry(EntryKind.BN_ANTONYM, "সৌম্য", "উগ্র"), bank)?.id)
        assertNull(MemoQuiz.match(MemoEntry("vocab", "Abet", "সহায়তা"), bank))
    }

    @Test
    fun oneQuestionPerItem() {
        val items = listOf(MemoEntry("vocab", "Abate", "কমানো"), MemoEntry("vocab", "Abet", "সহায়তা করা"), MemoEntry(EntryKind.PREP, "Abide", "by"))
        val pools = mapOf("vocab" to listOf("কমানো", "সহায়তা করা", "লজ্জিত", "বাতিল", "ত্যাগ"))
        val out = MemoQuiz.build(items, bank, pools, Random(1))
        assertEquals(3, out.size)
        assertTrue(out.first().key == "q:b1")
        out.forEach { assertTrue(it.answer in it.options); assertEquals(4, it.options.toSet().size) }
    }

    @Test
    fun wordOriginQuestionAsksForAWordOfThatOrigin() {
        val item = MemoEntry(EntryKind.BN_ORIGIN, "আরবি", "কলম, কিতাব")
        val pool = listOf("খুন, বাগান", "চাকর, বিবি", "চশমা, দারোগা")
        val g = MemoQuiz.generated(item, pool, Random(3))
        assertNotNull(g)
        assertTrue(g!!.answer in listOf("কলম", "কিতাব"))
        assertEquals(4, g.options.toSet().size)
        assertTrue(g.question.contains("আরবি"))
        assertEquals(MemoQuiz.ENGLISH, MemoQuiz.subjectOf(EntryKind.LITERARY))
    }

    @Test
    fun spellingDistractors() {
        val g = MemoQuiz.generated(MemoEntry(EntryKind.BN_SHUDDHI, "মুহুর্ত", "মুহূর্ত"), emptyList(), Random(2))
        assertNotNull(g)
        assertTrue("মুহুর্ত" in g!!.options)
        assertEquals("মুহূর্ত", g.answer)
        assertTrue(MemoQuiz.spellingVariants("দীপ").contains("দিপ"))
    }
}