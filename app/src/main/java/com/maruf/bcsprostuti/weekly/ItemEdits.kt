package com.maruf.bcsprostuti.weekly

import com.maruf.bcsprostuti.data.ContentDao
import com.maruf.bcsprostuti.data.KvDao
import com.maruf.bcsprostuti.data.KvEntry
import com.maruf.bcsprostuti.data.MemoItem
import com.maruf.bcsprostuti.data.VocabWord
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

@Serializable
data class VocabEdit(val word: String, val meaningBn: String, val synonyms: List<String> = emptyList(), val antonyms: List<String> = emptyList())

@Serializable
data class MemoEdit(val item: String, val answer: String, val extra: String = "")

/** An idiom the user typed in by hand; it becomes a memo_item row of the idioms topic (after the built-in ones). */
@Serializable
data class AddedIdiom(val id: String, val item: String, val answer: String, val extra: String = "")

/**
 * The user's edits of content items shown in daily tasks (Word Smart words, idioms). Stored in kv["edits.vocab"] /
 * kv["edits.memo"] (id → fields; user data, so it is backed up) and written into the content row. Content imports
 * overwrite content rows, so [ContentImporter] calls [applyVocab] / [applyMemo] afterwards (like bank/Corrections).
 * Typed entries (`entry` table) are user data already and are edited in place.
 */
class UserEdits(private val kv: KvDao, private val content: ContentDao) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val vocabSer = MapSerializer(String.serializer(), VocabEdit.serializer())
    private val memoSer = MapSerializer(String.serializer(), MemoEdit.serializer())
    private val addedSer = ListSerializer(AddedIdiom.serializer())

    suspend fun vocab(): Map<String, VocabEdit> =
        kv.get(KEY_VOCAB)?.value?.let { runCatching { json.decodeFromString(vocabSer, it) }.getOrNull() } ?: emptyMap()

    suspend fun memo(): Map<String, MemoEdit> =
        kv.get(KEY_MEMO)?.value?.let { runCatching { json.decodeFromString(memoSer, it) }.getOrNull() } ?: emptyMap()

    suspend fun addedIdioms(): List<AddedIdiom> =
        kv.get(KEY_IDIOMS_ADDED)?.value?.let { runCatching { json.decodeFromString(addedSer, it) }.getOrNull() } ?: emptyList()

    /** Remember [items] (kv, so they are backed up) and put them into the memo table. */
    suspend fun addIdioms(items: List<AddedIdiom>, topicId: String) {
        kv.put(KvEntry(KEY_IDIOMS_ADDED, json.encodeToString(addedSer, addedIdioms() + items)))
        applyAddedIdioms(topicId)
    }

    /** Idempotent: (re)creates the typed-in idioms as memo rows, then puts the user's later edits of them back. Call before planning. */
    suspend fun applyAddedIdioms(topicId: String) {
        val added = addedIdioms()
        if (added.isEmpty()) return
        content.upsertMemo(added.mapIndexed { i, a ->
            MemoItem(id = a.id, topicId = topicId, sortOrder = ADDED_ORDER_BASE + i, item = a.item, answer = a.answer,
                extra = a.extra.ifBlank { null }, sourcePage = "Added by me", confidence = "high", sample = false)
        })
        applyMemo(added.map { it.id })
    }

    suspend fun editVocab(id: String, e: VocabEdit) {
        kv.put(KvEntry(KEY_VOCAB, json.encodeToString(vocabSer, vocab() + (id to e))))
        applyVocab(listOf(id))
    }

    suspend fun editMemo(id: String, e: MemoEdit) {
        kv.put(KvEntry(KEY_MEMO, json.encodeToString(memoSer, memo() + (id to e))))
        applyMemo(listOf(id))
    }

    /** After a content import (or an edit): put the user's text back into the rows. */
    suspend fun applyVocab(ids: Collection<String>) {
        val edits = vocab().filterKeys { it in ids }
        if (edits.isEmpty()) return
        content.upsertVocab(content.vocabWords(edits.keys.toList()).map { w -> fixed(w, edits.getValue(w.id)) })
    }

    suspend fun applyMemo(ids: Collection<String>) {
        val edits = memo().filterKeys { it in ids }
        if (edits.isEmpty()) return
        content.upsertMemo(content.memoItems(edits.keys.toList()).map { m -> fixed(m, edits.getValue(m.id)) })
    }

    companion object {
        const val KEY_VOCAB = "edits.vocab"
        const val KEY_MEMO = "edits.memo"
        const val KEY_IDIOMS_ADDED = "edits.idioms.added"
        /** Typed-in idioms sort after every built-in one, in the order they were added. */
        const val ADDED_ORDER_BASE = 100_000

        fun fixed(w: VocabWord, e: VocabEdit) = w.copy(
            word = e.word.ifBlank { w.word }, meaningBn = e.meaningBn.ifBlank { w.meaningBn }, synonyms = e.synonyms, antonyms = e.antonyms,
        )

        fun fixed(m: MemoItem, e: MemoEdit) = m.copy(item = e.item.ifBlank { m.item }, answer = e.answer.ifBlank { m.answer }, extra = e.extra.ifBlank { null })

        /** "a; b, c" → [a, b, c] */
        fun list(text: String): List<String> = text.split(';', ',', '|', '\n').map { it.trim() }.filter { it.isNotEmpty() }
    }
}

/** One field of the edit dialog. */
data class EditField(val key: String, val label: String, val value: String, val required: Boolean = false, val hint: String = "")

/** What the edit dialog is editing: [ref] as in [MemoEntry.ref]. */
data class EditTarget(val ref: String, val title: String, val fields: List<EditField>, val deleteLabel: String)