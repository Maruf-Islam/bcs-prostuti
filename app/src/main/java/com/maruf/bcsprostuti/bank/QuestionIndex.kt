package com.maruf.bcsprostuti.bank

import com.maruf.bcsprostuti.content.AppConfig
import com.maruf.bcsprostuti.data.ContentDao
import com.maruf.bcsprostuti.data.QuestionMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * In-memory index of the question bank's metadata (~9k rows): loaded once on Dispatchers.IO, each row with the exam
 * bodies its `source` belongs to precomputed, so the পরীক্ষা tab, প্রশ্নব্যাংক and the custom exam never re-scan the
 * table or re-match sources. [invalidate] after anything that changes `question` rows: content imports, corrections,
 * mistake graduation, backup restore. [version] lets screens recompute when that happens.
 */
class QuestionIndex(private val content: ContentDao, private val config: () -> AppConfig) {
    /** A question's metadata + the exam bodies (ids, "bcs" included when it has a BCS number) it appeared in. */
    data class Entry(val meta: QuestionMeta, val bodies: Set<String>) {
        fun matches(exam: String): Boolean = when (exam) {
            ExamFilter.ALL -> true
            ExamFilter.FIX -> meta.confidence == "low"
            else -> exam in bodies
        }
    }

    private val lock = Mutex()
    @Volatile private var cache: List<Entry>? = null
    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version

    suspend fun entries(): List<Entry> {
        cache?.let { return it }
        return lock.withLock {
            cache ?: run {
                val gen = _version.value
                val built = withContext(Dispatchers.IO) { build(content.questionMeta(), config()) }
                if (_version.value == gen) cache = built // an invalidate() during the load means this copy is stale
                built
            }
        }
    }

    suspend fun metas(exam: String = ExamFilter.ALL): List<QuestionMeta> = entries().filter { it.matches(exam) }.map { it.meta }

    fun invalidate() {
        cache = null
        _version.value = _version.value + 1
    }

    companion object {
        fun bodiesOf(m: QuestionMeta, cfg: AppConfig): Set<String> {
            val out = HashSet<String>()
            if (m.bcs != null) out += "bcs"
            for (part in Sources.parts(m.source)) cfg.examBodyOf(part)?.let { out += it.id }
            return out
        }

        fun build(metas: List<QuestionMeta>, cfg: AppConfig): List<Entry> {
            val memo = HashMap<String, Set<String>>() // many questions share a source string
            return metas.map { m -> Entry(m, memo.getOrPut("${m.bcs != null}|${m.source}") { bodiesOf(m, cfg) }) }
        }

        /** Question counts for several exam filters in ONE pass. */
        fun counts(entries: List<Entry>, exams: List<String>): Map<String, Int> {
            val n = IntArray(exams.size)
            for (e in entries) exams.forEachIndexed { i, x -> if (e.matches(x)) n[i]++ }
            return exams.withIndex().associate { (i, x) -> x to n[i] }
        }
    }
}
