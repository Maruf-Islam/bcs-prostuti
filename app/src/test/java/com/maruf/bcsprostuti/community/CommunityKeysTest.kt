package com.maruf.bcsprostuti.community

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityKeysTest {
    @Test
    fun noteFingerprintIgnoresWhitespaceAndMatchesTheServerFormula() {
        val a = "<html>\n  <head><title>T</title></head>\r\n\t<body> হ্যালো  world </body></html>"
        val b = "<html><head><title>T</title></head><body>হ্যালোworld</body></html>"
        // Python: sha256(re.sub(r'[ \t\n\r\f\v]+', '', a).encode()) — the same as the SQL trigger in supabase.sql
        assertEquals("f48735887a4c915ddca1515f187b6647f89fd035a6f638eebab8a03222ce2d24", CommunityKeys.noteKey(a))
        assertEquals(CommunityKeys.noteKey(a), CommunityKeys.noteKey(b))
        assertEquals(CommunityKeys.noteKey(a), CommunityKeys.noteKey(a.toByteArray()))
        assertNotEquals(CommunityKeys.noteKey(a), CommunityKeys.noteKey(b.replace("world", "word")))
    }

    @Test
    fun quoteKeyIgnoresCaseSpacesQuotesAndPunctuation() {
        assertEquals(CommunityKeys.quoteKey("“Knowledge is power.”"), CommunityKeys.quoteKey("knowledge  is Power"))
        assertEquals(CommunityKeys.quoteKey("শিক্ষাই জাতির মেরুদণ্ড।"), CommunityKeys.quoteKey("\"শিক্ষাই জাতির মেরুদণ্ড\""))
        // Bangla vowel signs are letters, not punctuation: different words stay different
        assertNotEquals(CommunityKeys.quoteKey("কাল"), CommunityKeys.quoteKey("কল"))
        assertTrue(CommunityKeys.quoteKey(" … — ").isEmpty())
    }

    @Test
    fun idsAreStable() {
        val sha = "f48735887a4c915ddca1515f187b6647f89fd035a6f638eebab8a03222ce2d24"
        assertEquals("c-f48735887a4c", CommunityKeys.noteId(sha))
        assertEquals(CommunityKeys.quoteId("abc"), CommunityKeys.quoteId("abc"))
        assertTrue(CommunityKeys.quoteId("abc").startsWith("cq-"))
    }

    @Test
    fun questionKeyIgnoresOptionOrderAndFormattingButNotOptions() {
        val a = CommunityKeys.questionKey("Which one is correct?", listOf("Abide by", "Abide with", "Abide in", "Abide on"))
        val b = CommunityKeys.questionKey("which one is <u>correct</u>", listOf("Abide on", "abide in", "Abide with", "Abide by."))
        val c = CommunityKeys.questionKey("Which one is correct?", listOf("Comply with", "Comply to", "Comply by", "Comply on"))
        assertEquals(a, b)
        assertNotEquals(a, c)
        assertTrue(Regex("^[0-9a-f]{64}$").matches(a))
    }
}
