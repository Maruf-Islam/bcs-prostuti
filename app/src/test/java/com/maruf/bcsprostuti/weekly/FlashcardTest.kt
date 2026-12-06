package com.maruf.bcsprostuti.weekly

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FlashcardTest {
    @Test
    fun againRequeuesThreeCardsLaterHardOnceEasyRetires() {
        val s = FlashcardSession(listOf("a", "b", "c", "d", "e"))
        s.rate(Rating.AGAIN) // a → after b, c, d
        assertEquals(listOf("b", "c", "d", "a", "e"), generateSequence { s.current?.also { s.rate(Rating.EASY) } }.take(5).toList())
        assertNull(s.current)
        assertEquals(5, s.done)
        assertEquals(1, s.again)
    }

    @Test
    fun hardComesBackOnceAtTheEnd() {
        val s = FlashcardSession(listOf("x", "y"))
        s.rate(Rating.HARD) // x to the end
        assertEquals("y", s.current); s.rate(Rating.EASY)
        assertEquals("x", s.current); s.rate(Rating.HARD) // second HARD retires it
        assertNull(s.current)
        assertEquals(2, s.done)
    }
}
