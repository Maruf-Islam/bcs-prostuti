package com.maruf.bcsprostuti.weekly

import com.maruf.bcsprostuti.content.ContentParser
import com.maruf.bcsprostuti.content.ParsedFile
import com.maruf.bcsprostuti.data.VocabWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VocabReplaceTest {
    private val newList = listOf("ws-abate", "ws-abdicate", "ws-aberration", "ws-abhor", "ws-abject", "ws-abortive", "ws-abridge")

    @Test
    fun noRemapWhenNoTaskUsesARemovedWord() {
        val tasks = listOf(1L to listOf("ws-abate", "ws-abdicate"))
        assertNull(VocabReplace.remap(tasks, newList, removed = setOf("ws-abase")))
    }

    @Test
    fun stackedDaysGetTheNewListInOrderAndTheCursorFollows() {
        // Day 1 (old Abase…) and Day 2 (old Abet…) → new words 1–3 and 4–6; the next task starts at word 7
        val tasks = listOf(53L to listOf("ws-abase", "ws-abash", "ws-abate"), 64L to listOf("ws-abet", "ws-abeyance", "ws-abhor"))
        val r = VocabReplace.remap(tasks, newList, removed = setOf("ws-abase", "ws-abash", "ws-abet", "ws-abeyance"))!!
        assertEquals(listOf("ws-abate", "ws-abdicate", "ws-aberration"), r.items[53L])
        assertEquals(listOf("ws-abhor", "ws-abject", "ws-abortive"), r.items[64L])
        assertEquals(6, r.cursor)
    }

    @Test
    fun wrapsWhenTheNewListIsShorter() {
        val r = VocabReplace.remap(listOf(1L to List(5) { "old-$it" }), listOf("a", "b", "c"), removed = List(5) { "old-$it" }.toSet())!!
        assertEquals(listOf("a", "b", "c", "a", "b"), r.items[1L])
    }

    @Test
    fun bundledWordSmartPackReplacesTheList() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "content/config.json").exists() }
        val r = ContentParser.parse("wordsmart.json", File(root, "content/vocab/wordsmart.json").readText()) as ParsedFile.Content
        assertEquals("wordsmart", r.replaceVocabList)
        assertEquals(833, r.vocab.size)
        val first = r.vocab.first()
        assertEquals("Abate", first.word)
        assertEquals("v", first.pos)
        assertTrue(first.notes.isNotEmpty() && first.examples.isNotEmpty() && first.synonyms.size > 5)
        assertEquals(r.vocab.size, r.vocab.map { it.id }.toSet().size)
    }

    @Test
    fun vocabTextKeepsTheRowShortAndTheDetailsComplete() {
        val w = VocabWord(
            "ws-abate", "wordsmart", 1, "Abate", "কমানো, ঝিমান, দূর করা, ক্ষীণ করা, বাতিল করা",
            synonyms = listOf("subside", "lessen", "ease", "decrease", "diminish"), antonyms = listOf("increase", "grow", "rise", "soar"),
            definition = "to subside; to reduce", pos = "v", notes = listOf("George spilled coffee…"), examples = listOf("The storm abated."),
        )
        assertEquals("কমানো, ঝিমান, দূর করা", VocabText.short(w.meaningBn))
        assertEquals("কমানো", VocabText.short("কমানো"))
        assertEquals("(v.) to subside; to reduce · Syn: subside, lessen, ease, decrease · Ant: increase, grow, rise", VocabText.extra(w))
        val d = VocabText.details(w).associate { it.label to it.text }
        assertEquals(w.meaningBn, d["বাংলা অর্থ"])
        assertEquals("subside, lessen, ease, decrease, diminish", d["Synonyms"])
        assertEquals("• The storm abated.", d["Examples"])
        assertTrue(d.containsKey("Word Smart notes") && d.containsKey("Meaning (verb)"))
    }

    @Test
    fun vocabCardHasOneRowPerFactAndTheTapAddsOnlyTheRest() {
        val w = VocabWord(
            "ws-abate", "wordsmart", 1, "Abate", "কমানো, ঝিমান, দূর করা, ক্ষীণ করা, বাতিল করা",
            synonyms = listOf("subside", "lessen", "ease", "decrease", "diminish", "wane"), antonyms = listOf("increase", "grow"),
            definition = "to subside; to reduce", pos = "v", notes = listOf("George spilled coffee…"),
            examples = listOf("The storm abated.", "Her anger abated."),
        )
        val rows = VocabText.rows(w)
        assertEquals(listOf("Meaning", "বাংলা", "Synonyms", "Antonyms", "Example"), rows.map { it.label })
        val r = rows.associate { it.label to it.text }
        assertEquals("to subside; to reduce", r["Meaning"])
        assertEquals("কমানো, ঝিমান, দূর করা", r["বাংলা"])
        assertEquals("subside, lessen, ease, decrease, diminish", r["Synonyms"])
        assertEquals("increase, grow", r["Antonyms"])
        assertEquals("The storm abated.", r["Example"])
        val more = VocabText.more(w).associate { it.label to it.text }
        assertEquals(w.meaningBn, more["সব বাংলা অর্থ"])
        assertTrue("All synonyms" in more && "All antonyms" !in more)
        assertEquals("• Her anger abated.", more["More examples"])
        assertTrue("Word Smart notes" in more && "Meaning" !in more)
        // a bare word (no definition / lists) still gets its Bangla row and nothing to expand
        val bare = VocabWord("v-x", "l", 1, "Xenial", "অতিথিপরায়ণ")
        assertEquals(listOf("বাংলা"), VocabText.rows(bare).map { it.label })
        assertTrue(VocabText.more(bare).isEmpty())
    }

    @Test
    fun idiomCardSplitsMeaningBanglaNoteAndExample() {
        val r = IdiomText.rows(
            "খুঁজে পাওয়া কঠিন এমন কিছু। (Needle – সুঁই, Haystack – খড়ের গাদা)",
            "Extremely difficult to find out · Ex: Finding a perfect life partner is like looking for a needle in a haystack.",
        )
        assertEquals(listOf("Meaning", "বাংলা", "Note", "Example"), r.map { it.label })
        assertEquals("Extremely difficult to find out", r[0].text)
        assertEquals("খুঁজে পাওয়া কঠিন এমন কিছু।", r[1].text)
        assertEquals("Needle – সুঁই, Haystack – খড়ের গাদা", r[2].text)
        assertEquals("Finding a perfect life partner is like looking for a needle in a haystack.", r[3].text)
        // no example, no note
        assertEquals(listOf("Meaning", "বাংলা"), IdiomText.rows("কন্টকময় জীবন।", "A life full of hardships").map { it.label })
        // a Bangla-only extra is a note, not an English meaning
        val z = IdiomText.rows("সর্বনিম্ন বা সবচেয়ে কম তাপমাত্রা।", "-273.15 °C বা -459.67 °F (শূন্য দিলে কিন্তু ভুল হবে)")
        assertEquals(listOf("বাংলা", "Note"), z.map { it.label })
        // a bracket that is the whole answer stays the meaning
        assertEquals("(আনাড়ী)", IdiomText.rows("(আনাড়ী)", "").single().text)
    }
}
