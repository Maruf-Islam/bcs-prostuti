package com.maruf.bcsprostuti.weekly

import org.junit.Assert.assertEquals
import org.junit.Test

class IdiomPoolTest {
    private fun line(t: String) = EntryParser.Line(t, "অর্থ")

    @Test
    fun sameIdiomWithOtherCaseSpacingPunctuationOrArticleIsTheSameKey() {
        val k = IdiomPool.key("A bed of roses")
        assertEquals(k, IdiomPool.key("bed  of roses"))
        assertEquals(k, IdiomPool.key("The Bed of Roses."))
        assertEquals(IdiomPool.key("A baker's dozen"), IdiomPool.key("baker’s dozen"))
    }

    @Test
    fun splitSkipsExistingAndRepeatsInsideThePaste() {
        val existing = setOf(IdiomPool.key("A bad egg"), IdiomPool.key("ABC"))
        val r = IdiomPool.split(existing, listOf(line("Bad egg"), line("Break the ice"), line("break the ice!"), line("abc"), line("Hit the sack")))
        assertEquals(listOf("Break the ice", "Hit the sack"), r.fresh.map { it.term })
        assertEquals(listOf("Bad egg", "break the ice!", "abc"), r.duplicates.map { it.term })
    }
}
