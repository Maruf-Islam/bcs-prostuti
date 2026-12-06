package com.maruf.bcsprostuti.weekly

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EntryParserTest {
    @Test
    fun parsesPipeAndDashLinesKeepingAllThreeFields() {
        val r = EntryParser.parse(
            """
            1. Abide by | মেনে চলা | We must abide by the rules.
            Accused of - অভিযুক্ত - He was accused of theft - and lying.
            ২) Absorbed in | মগ্ন
            just one part
            """.trimIndent(),
        )
        assertEquals(3, r.items.size)
        assertEquals(EntryParser.Line("Abide by", "মেনে চলা", "We must abide by the rules."), r.items[0])
        assertEquals(EntryParser.Line("Accused of", "অভিযুক্ত", "He was accused of theft - and lying."), r.items[1])
        assertEquals(EntryParser.Line("Absorbed in", "মগ্ন", ""), r.items[2])
        assertEquals(listOf("just one part"), r.bad)
    }

    @Test
    fun hyphenatedWordsAreNotSeparators() {
        val r = EntryParser.parse("well-known | সুপরিচিত")
        assertEquals("well-known", r.items.single().term)
    }

    @Test
    fun prepositionQuestionBlanksTheExampleSentence() {
        val item = MemoEntry(EntryKind.PREP, "Abide by", "মেনে চলা", "We must abide by the rules.")
        assertEquals("Fill in the blank with the appropriate preposition: We must abide ___ the rules." to "by", MemoQuiz.prepositionQuestion(item))
        assertEquals("Choose the appropriate preposition: Accused ___" to "of", MemoQuiz.prepositionQuestion(MemoEntry(EntryKind.PREP, "Accused of", "অভিযুক্ত")))
        // entries typed with the old fields (answer = the preposition) still work
        assertEquals("Choose the appropriate preposition: Fond ___" to "of", MemoQuiz.prepositionQuestion(MemoEntry(EntryKind.PREP, "Fond", "of")))
        val q = MemoQuiz.generated(item, emptyList(), Random(1))
        assertNotNull(q)
        assertEquals("by", q!!.answer)
        assertEquals(4, q.options.size)
        assertTrue(q.explanation.contains("মেনে চলা"))
    }
}
