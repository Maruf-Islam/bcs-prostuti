package com.maruf.bcsprostuti.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncPlanTest {
    @Test
    fun onlySharedContentIsEverDownloaded() {
        assertTrue(SyncPlan.isShareable("config.json"))
        assertTrue(SyncPlan.isShareable("questions/bcs/bcs44.json"))
        assertTrue(SyncPlan.isShareable("questions/merged.json"))
        assertTrue(SyncPlan.isShareable("routine/batch-precision-v4.json"))
        assertTrue(SyncPlan.isShareable("notes/bangla/samas.html"))
        assertTrue(SyncPlan.isShareable("vocab/wordsmart.json"))
        assertFalse(SyncPlan.isShareable("mistakes/wrongmcq-2026-11-30.json")) // personal
        assertFalse(SyncPlan.isShareable("_work/gemini/x.json"))
        assertFalse(SyncPlan.isShareable("questions/_draft/x.json"))
        assertFalse(SyncPlan.isShareable("../secrets.json"))
        assertFalse(SyncPlan.isShareable("/etc/passwd.json"))
        assertFalse(SyncPlan.isShareable("questions/bcs/run.sh"))
        assertFalse(SyncPlan.isShareable("random.json")) // top-level files other than config.json
    }

    @Test
    fun onlyNewOrChangedFilesConfigFirstNotesLast() {
        val m = SyncPlan.parse(
            """{"schema":"bcs-manifest/1","updatedAt":"2026-12-07","files":[
              {"path":"notes/bangla/samas.html","sha256":"AA","size":1,"title":"সমাস"},
              {"path":"questions/bcs/bcs44.json","sha256":"bb","size":1},
              {"path":"questions/bcs/bcs45.json","sha256":"cc","size":1},
              {"path":"mistakes/m.json","sha256":"dd","size":1},
              {"path":"config.json","sha256":"ee","size":1}],"extra":1}""",
        )
        val known = mapOf("questions/bcs/bcs44.json" to "bb", "notes/bangla/samas.html" to "old")
        assertEquals(listOf("config.json", "questions/bcs/bcs45.json", "notes/bangla/samas.html"), SyncPlan.changed(m, known).map { it.path })
        assertEquals(emptyList<ManifestFile>(), SyncPlan.changed(m, m.files.associate { it.path to it.sha256.lowercase() }))
    }

    @Test
    fun checksumAndVersions() {
        assertEquals("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824", SyncPlan.sha256("hello".toByteArray()))
        assertTrue(SyncPlan.isNewer("v1.20", "1.19"))
        assertTrue(SyncPlan.isNewer("v2.0", "1.99"))
        assertFalse(SyncPlan.isNewer("v1.19", "1.19"))
        assertFalse(SyncPlan.isNewer("v1.9", "1.19"))
        assertFalse(SyncPlan.isNewer("latest", "1.19"))
    }
}
