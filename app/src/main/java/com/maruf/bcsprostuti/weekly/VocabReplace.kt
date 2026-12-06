package com.maruf.bcsprostuti.weekly

import com.maruf.bcsprostuti.data.AppDatabase
import com.maruf.bcsprostuti.data.KvEntry
import com.maruf.bcsprostuti.data.TaskEntity
import com.maruf.bcsprostuti.data.TaskStatus
import com.maruf.bcsprostuti.data.TrackState
import com.maruf.bcsprostuti.plan.PlanRepository
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * A vocab pack with "replace": true is the whole list (e.g. content/vocab/wordsmart.json → the Word Smart hub):
 * words of that list that are not in the pack are deleted, and if a daily vocab task still points at a deleted word,
 * every vocab task of the weekly routine gets the same number of words again from the start of the new list, in day
 * order (so this week's stack shows the new words and nothing is skipped); the `w:vocab` cursor follows.
 * Idempotent: a second import finds nothing to delete and changes nothing.
 */
object VocabReplace {
    /** taskId → new word ids, and where the track cursor continues. */
    data class Remap(val items: Map<Long, List<String>>, val cursor: Int)

    /**
     * [tasks] in day order with their word ids; [newIds] the list in order. null = no task uses a removed word.
     * Each task keeps its word count; ids are handed out from the start of [newIds] (wrapping if the list is shorter).
     */
    fun remap(tasks: List<Pair<Long, List<String>>>, newIds: List<String>, removed: Set<String>): Remap? {
        if (newIds.isEmpty() || tasks.none { (_, ids) -> ids.any { it in removed } }) return null
        var next = 0
        val out = LinkedHashMap<Long, List<String>>()
        for ((id, ids) in tasks) {
            out[id] = List(ids.size) { newIds[(next + it) % newIds.size] }
            next += ids.size
        }
        return Remap(out, next)
    }

    /** Runs inside the importer's transaction, after the new words were upserted. Returns how many words were removed. */
    suspend fun apply(db: AppDatabase, listId: String, keep: List<String>): Int {
        val c = db.content()
        val keepSet = keep.toSet()
        val removed = c.vocabIdsOfList(listId).filter { it !in keepSet }.toSet()
        if (removed.isEmpty()) return 0
        if (listId == PlanRepository.WEEKLY_VOCAB_LIST) {
            val ordered = c.vocabList(listId).filter { !it.sample && it.id in keepSet }.map { it.id }
            val tasks = db.tasks().parentsOfTypeBetween(WType.VOCAB, 0, Long.MAX_VALUE)
                .filter { it.status != TaskStatus.ARCHIVED }
                .sortedWith(compareBy<TaskEntity>({ it.createdDay }, { it.id }))
            remap(tasks.map { it.id to it.items }, ordered, removed)?.let { r ->
                val words = c.vocabWords(r.items.values.flatten().distinct()).associate { it.id to it.word }
                for (t in tasks) {
                    val ids = r.items[t.id] ?: continue
                    db.tasks().update(t.copy(items = ids, subtitle = ids.mapNotNull { words[it] }.joinToString(", ")))
                }
                val st = db.tracks().get(WTracks.VOCAB)
                db.tracks().upsert((st ?: TrackState(WTracks.VOCAB)).copy(cursor = r.cursor))
            }
        }
        c.deleteVocab(removed.toList())
        db.vocabProgress().delete(removed.toList())
        // the user's edits of words that no longer exist
        db.kv().get(UserEdits.KEY_VOCAB)?.value?.let { raw ->
            runCatching {
                val obj = Json.parseToJsonElement(raw) as JsonObject
                val left = JsonObject(obj.filterKeys { it !in removed })
                if (left.size != obj.size) db.kv().put(KvEntry(UserEdits.KEY_VOCAB, left.toString()))
            }
        }
        return removed.size
    }
}
