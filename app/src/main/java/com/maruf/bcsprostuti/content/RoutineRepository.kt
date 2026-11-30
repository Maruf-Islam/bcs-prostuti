package com.maruf.bcsprostuti.content

import com.maruf.bcsprostuti.data.KvDao

/** Routines are imported from content/routine/<id>.json into kv["routine.<id>"]; parsed once and cached. */
class RoutineRepository(private val kv: KvDao) {
    @Volatile private var cache: Pair<String, RoutinePlan>? = null

    suspend fun get(id: String): RoutinePlan? {
        if (id.isBlank()) return null
        cache?.let { (cid, plan) -> if (cid == id) return plan }
        val text = kv.get(ContentImporter.ROUTINE_PREFIX + id)?.value ?: return null
        val plan = runCatching { RoutinePlan(RoutineDoc.parse(text)) }.getOrNull() ?: return null
        cache = id to plan
        return plan
    }

    fun invalidate() {
        cache = null
    }
}
