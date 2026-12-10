package com.maruf.bcsprostuti.weekly

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeeklyPdfExporterTest {

    @Test
    fun buildSectionsFormatsTypedAndVocabEntriesAndFileName() {
        val sat = LocalDate.of(2026, 12, 5).toEpochDay()
        val groups = mapOf(
            MemoQuiz.ENGLISH to mapOf(
                "Appropriate Prepositions" to listOf(
                    MemoEntry(EntryKind.PREP, "Accused of", "অভিযুক্ত", "", sat + 1),
                    MemoEntry(EntryKind.PREP, "Abide by", "মেনে চলা", "We must abide by the rules.", sat),
                ),
                "Vocabulary (Word Smart)" to listOf(
                    MemoEntry(
                        kind = "vocab",
                        term = "Abate",
                        answer = "কমানো",
                        day = sat,
                        tag = "verb",
                        rows = listOf(
                            Detail("Meaning", "to subside; to reduce"),
                            Detail("বাংলা", "কমানো"),
                        ),
                    ),
                ),
            ),
            MemoQuiz.BANGLA to mapOf(
                "সমার্থক শব্দ" to listOf(
                    MemoEntry(EntryKind.BN_SYNONYM, "অগ্নি", "অনল, পাবক", "", sat + 2),
                ),
            ),
        )

        val sections = WeeklyPdfExporter.buildSections(groups)
        assertEquals(2, sections.size)
        assertEquals("English Language & Literature", sections[0].subjectTitle)
        assertEquals("Bangla Language & Literature", sections[1].subjectTitle)

        val prepTopic = sections[0].topics[0]
        assertTrue(prepTopic.topicTitle.startsWith("Appropriate Prepositions"))
        // Sorted by day ascending
        assertEquals("1. Abide by — মেনে চলা", prepTopic.items[0].primaryLine)
        assertEquals(listOf("Ex: We must abide by the rules."), prepTopic.items[0].secondaryLines)
        assertEquals("2. Accused of — অভিযুক্ত", prepTopic.items[1].primaryLine)
        assertTrue(prepTopic.items[1].secondaryLines.isEmpty())

        val vocabTopic = sections[0].topics[1]
        assertEquals("1. Abate (verb)", vocabTopic.items[0].primaryLine)
        assertEquals(listOf("Meaning: to subside; to reduce", "বাংলা: কমানো"), vocabTopic.items[0].secondaryLines)

        assertEquals("BCS-inputs-2026-12-05.pdf", WeeklyPdfExporter.defaultFileName(sat, includeAll = false))
        assertEquals("BCS-memorizing-2026-12-05.pdf", WeeklyPdfExporter.defaultFileName(sat, includeAll = true))
    }
}
