package com.maruf.bcsprostuti.notes

import com.maruf.bcsprostuti.data.KvDao
import com.maruf.bcsprostuti.data.KvEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.util.UUID

/** A user-written study note for a reading subject ("what I learnt or important information"). */
@Serializable
data class SubjectNote(
    val id: String = "",
    val subjectId: String,
    val stream: String = "",
    val chapter: String = "",
    val title: String = "",
    val body: String,
    val day: Long = 0L,
    val updatedAt: Long = 0L,
)

/**
 * Subject reading notes live in `kv["reading.notes"]` as JSON (backed up and restored automatically with `kv`).
 */
class SubjectNoteStore(
    private val kv: KvDao,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val ser = ListSerializer(SubjectNote.serializer())

    private fun decode(raw: String?): List<SubjectNote> =
        raw?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() }.orEmpty()

    private fun sortNotes(list: List<SubjectNote>): List<SubjectNote> =
        list.sortedWith(compareByDescending<SubjectNote> { it.updatedAt }.thenByDescending { it.day })

    fun observeAll(): Flow<List<SubjectNote>> =
        kv.observe(KEY).map { entry -> sortNotes(decode(entry?.value)) }

    fun observeSubject(subjectId: String): Flow<List<SubjectNote>> =
        observeAll().map { list -> list.filter { it.subjectId == subjectId } }

    suspend fun all(): List<SubjectNote> = sortNotes(decode(kv.get(KEY)?.value))

    suspend fun forSubject(subjectId: String): List<SubjectNote> = all().filter { it.subjectId == subjectId }

    private suspend fun saveAll(list: List<SubjectNote>) {
        kv.put(KvEntry(KEY, json.encodeToString(ser, list)))
    }

    suspend fun save(note: SubjectNote): SubjectNote {
        val cleanBody = note.body.trim()
        require(cleanBody.isNotEmpty()) { "Note body cannot be empty" }
        val existing = all()
        val id = note.id.ifBlank { UUID.randomUUID().toString() }
        val saved = note.copy(
            id = id,
            stream = note.stream.trim(),
            chapter = note.chapter.trim(),
            title = note.title.trim(),
            body = cleanBody,
            updatedAt = nowMillis(),
        )
        saveAll(existing.filter { it.id != id } + saved)
        return saved
    }

    suspend fun delete(id: String) {
        saveAll(all().filter { it.id != id })
    }

    companion object {
        const val KEY = "reading.notes"
    }
}
