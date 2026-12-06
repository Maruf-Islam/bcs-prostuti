package com.maruf.bcsprostuti.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteHtmlTest {
    @Test
    fun titleFromTitleTagOrH1() {
        assertEquals("সমাস — Interactive Dossier & Quiz", NoteHtml.title("<html><head><title>\n সমাস — Interactive  Dossier &amp; Quiz </title></head></html>"))
        assertEquals("Liberation War", NoteHtml.title("<body><h1 class='x'>Liberation <b>War</b></h1></body>"))
        assertNull(NoteHtml.title("<p>no title</p>"))
    }

    @Test
    fun bridgeIsInjectedFirstInHead() {
        val out = NoteHtml.withBridge("<!doctype html><html><head><meta charset='utf-8'><script>app()</script></head></html>")
        assertTrue(out.indexOf("window.notebookAppApi") < out.indexOf("app()"))
        assertTrue(out.startsWith("<!doctype html><html><head>"))
        assertTrue(NoteHtml.withBridge("<p>x</p>").startsWith("<script>"))
    }

    @Test
    fun stableIds() {
        val a = NoteHtml.idFor("<p>x</p>".toByteArray(), "u")
        assertEquals(a, NoteHtml.idFor("<p>x</p>".toByteArray(), "u"))
        assertTrue(a.startsWith("u-") && a.length == 14)
        assertEquals("s-bangla-samas-1", NoteHtml.sharedId("notes/Bangla/Samas 1.html"))
    }
}
