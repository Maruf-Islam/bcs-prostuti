package com.maruf.bcsprostuti.notes

import com.maruf.bcsprostuti.data.KvDao
import com.maruf.bcsprostuti.data.KvEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubjectNoteStoreTest {

    private class FakeKvDao : KvDao {
        private val state = MutableStateFlow<Map<String, KvEntry>>(emptyMap())

        override suspend fun get(key: String): KvEntry? = state.value[key]
        override fun observe(key: String): Flow<KvEntry?> = state.map { it[key] }
        override suspend fun put(entry: KvEntry) { state.value = state.value + (entry.key to entry) }
        override suspend fun putAll(entries: List<KvEntry>) { state.value = state.value + entries.associateBy { it.key } }
        override suspend fun remove(key: String) { state.value = state.value - key }
        override suspend fun removePrefix(prefix: String) { state.value = state.value.filterKeys { !it.startsWith(prefix) } }
        override suspend fun all(): List<KvEntry> = state.value.values.toList()
        override suspend fun clear() { state.value = emptyMap() }
    }

    @Test
    fun saveUpdateFilterAndDelete() = runBlocking {
        var tick = 100L
        val store = SubjectNoteStore(FakeKvDao()) { tick++ }

        val n1 = store.save(
            SubjectNote(
                subjectId = "bangla",
                stream = "bn-grammar",
                chapter = "ধ্বনি ও বর্ণ",
                title = "স্বরধ্বনি",
                body = "মৌলিক স্বরধ্বনি ৭টি।",
                day = 20000L,
            ),
        )
        val n2 = store.save(
            SubjectNote(
                subjectId = "math",
                stream = "math",
                chapter = "শতকরা",
                body = "মূল্যবৃদ্ধি রোধ সূত্র মনে রাখতে হবে।",
                day = 20001L,
            ),
        )

        val all = store.all()
        assertEquals(2, all.size)
        // newest updatedAt first
        assertEquals(n2.id, all[0].id)
        assertEquals(n1.id, all[1].id)

        val bangla = store.observeSubject("bangla").first()
        assertEquals(1, bangla.size)
        assertEquals("স্বরধ্বনি", bangla[0].title)

        // Update existing note
        store.save(n1.copy(body = "মৌলিক স্বরধ্বনি ৭টি (অ, আ, ই, উ, এ, ও, অ্যা)।"))
        val updated = store.forSubject("bangla").single()
        assertTrue(updated.body.contains("অ্যা"))
        assertEquals(updated.id, store.all().first().id)

        // Delete note
        store.delete(n2.id)
        assertTrue(store.forSubject("math").isEmpty())
        assertEquals(1, store.all().size)
    }
}
