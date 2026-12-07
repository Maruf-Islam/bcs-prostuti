package com.maruf.bcsprostuti.backup

import com.maruf.bcsprostuti.data.KvEntry
import com.maruf.bcsprostuti.data.Question
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupFileTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun webBackupKeepsThePhonesContent() {
        // what web/src/data/backup.ts writes
        val web = json.decodeFromString(BackupFile.serializer(),
            """{"schema":"bcs-backup/1","exportedAt":"x","appVersion":"web 1.26","dbVersion":3,"progressOnly":true,
               "tasks":[],"dayPlans":[],"tracks":[],"vocabProgress":[],"exams":[],"mistakes":[],"kv":[],"entries":[],
               "subjects":[],"chapters":[],"memoItems":[],"vocab":[],"questions":[]}""")
        assertTrue(web.keepsContent)
        // an older full phone backup still replaces content
        val phone = BackupFile(questions = listOf(Question("q", "s", "t", null, "?", listOf("a", "b"), "a")))
        assertFalse(phone.keepsContent)
    }

    @Test
    fun progressOnlyRestoreKeepsPhoneOnlyKvKeys() {
        val phone = listOf(KvEntry("notes.index", "[1]"), KvEntry("corrections", "old"), KvEntry("sync.hashes", "{}"))
        val backup = listOf(KvEntry("corrections", "new"), KvEntry("edits.vocab", "{}"))
        val merged = BackupFile.mergeKv(phone, backup).associate { it.key to it.value }
        assertEquals(mapOf("notes.index" to "[1]", "corrections" to "new", "sync.hashes" to "{}", "edits.vocab" to "{}"), merged)
    }
}
