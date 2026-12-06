package com.maruf.bcsprostuti.content

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.room.withTransaction
import com.maruf.bcsprostuti.data.AppDatabase
import com.maruf.bcsprostuti.data.KvEntry
import com.maruf.bcsprostuti.data.Subject

/**
 * Imports content idempotently (upsert by id). Never deletes anything and never touches progress tables.
 * Bundled content (assets/content) is re-imported once after every install/update of the APK.
 */
class ContentImporter(
    private val context: Context,
    private val db: AppDatabase,
    private val configRepo: ConfigRepository,
    private val routines: RoutineRepository,
    private val quotes: com.maruf.bcsprostuti.quotes.QuoteStore,
    /** Called after anything that changes `question` rows or exam bodies (QuestionIndex.invalidate). */
    private val onContentChanged: () -> Unit = {},
    private val notes: com.maruf.bcsprostuti.notes.NoteStore? = null,
) {
    data class Report(
        val files: Int = 0,
        val chapters: Int = 0,
        val memo: Int = 0,
        val vocab: Int = 0,
        val questions: Int = 0,
        /** Imported questions that were already in the bank (their exam was added to `source`). */
        val repeated: Int = 0,
        val mistakes: Int = 0,
        val quotes: Int = 0,
        val routine: Boolean = false,
        val config: Boolean = false,
        val problems: List<String> = emptyList(),
    ) {
        operator fun plus(o: Report) = Report(
            files + o.files, chapters + o.chapters, memo + o.memo, vocab + o.vocab, questions + o.questions, repeated + o.repeated,
            mistakes + o.mistakes, quotes + o.quotes, routine || o.routine, config || o.config, problems + o.problems,
        )

        val summary: String
            get() = buildList {
                if (config) add("config")
                if (routine) add("routine")
                if (mistakes > 0) add("mistakes $mistakes")
                if (quotes > 0) add("quotes $quotes")
                if (chapters > 0) add("chapters $chapters")
                if (memo > 0) add("memo items $memo")
                if (vocab > 0) add("words $vocab")
                if (questions > 0) add("new questions $questions")
                if (repeated > 0) add("already in the bank $repeated (exam name added)")
            }.joinToString(", ").ifEmpty { "nothing new" }
    }

    /** Upserts subjects from config.json so names/marks stay in sync. */
    suspend fun syncSubjects() {
        val cfg = configRepo.config.value
        db.content().upsertSubjects(cfg.subjects.mapIndexed { i, s -> Subject(s.id, s.name, s.short, s.marks, i, s.kind) })
    }

    suspend fun importBundledIfNeeded(): Report? {
        val stamp = apkStamp()
        if (db.kv().get(KEY_BUNDLED)?.value == stamp) return null
        val report = importBundled()
        db.kv().put(KvEntry(KEY_BUNDLED, stamp))
        return report
    }

    suspend fun importBundled(): Report {
        val files = listAssets("content").sortedWith(compareBy({ !it.endsWith("config.json") }, { it }))
        var report = Report()
        for (path in files) {
            if (path.endsWith(".html")) {
                // shared HTML notes (content/notes/**) → filesDir/notes/shared + notes.index
                notes?.putShared(path.removePrefix("content/"), context.assets.open(path).use { it.readBytes() })
                report += Report(files = 1)
                continue
            }
            val text = context.assets.open(path).bufferedReader().use { it.readText() }
            report += importText(path.removePrefix("content/"), text)
        }
        syncSubjects()
        return report
    }

    suspend fun importText(fileName: String, text: String): Report {
        val subjectIds = configRepo.config.value.subjects.associate { it.name to it.id }
        return when (val parsed = ContentParser.parse(fileName, text, subjectIds)) {
            is ParsedFile.Config -> {
                configRepo.importConfig(parsed.text)
                syncSubjects()
                onContentChanged()
                Report(files = 1, config = true)
            }
            is ParsedFile.Unsupported -> Report(files = 1, problems = listOf("$fileName: ${parsed.reason}"))
            is ParsedFile.Questions -> importOwnQuestions(fileName, parsed)
            is ParsedFile.Quotes -> Report(files = 1, quotes = quotes.merge(parsed.items))
            is ParsedFile.Routine -> {
                db.kv().put(KvEntry(ROUTINE_PREFIX + parsed.doc.id, parsed.text))
                routines.invalidate()
                Report(files = 1, routine = true)
            }
            is ParsedFile.Mistakes -> {
                var added = 0
                db.withTransaction {
                    val dao = db.mistakes()
                    // mistakes that already graduated to the question bank don't come back from an old export
                    val graduated = com.maruf.bcsprostuti.mistakes.Graduation(db).keys()
                    val items = parsed.items.filter { it.normKey !in graduated }
                    val existing = dao.byNormKeys(items.map { it.normKey }).associateBy { it.normKey }
                    dao.upsertAll(items.map { com.maruf.bcsprostuti.mistakes.Srs.merge(existing[it.normKey], it) })
                    added = items.size
                }
                Report(files = 1, mistakes = added, problems = parsed.problems.map { "$fileName: $it" })
            }
            is ParsedFile.Content -> {
                db.withTransaction {
                    val c = db.content()
                    if (parsed.chapters.isNotEmpty()) c.upsertChapters(parsed.chapters)
                    val edits = com.maruf.bcsprostuti.weekly.UserEdits(db.kv(), c)
                    if (parsed.memo.isNotEmpty()) { c.upsertMemo(parsed.memo); edits.applyMemo(parsed.memo.map { it.id }) }
                    if (parsed.vocab.isNotEmpty()) { c.upsertVocab(parsed.vocab); edits.applyVocab(parsed.vocab.map { it.id }) }
                    // "replace": true → the file is the whole list: drop words that left it, re-point stacked vocab tasks
                    parsed.replaceVocabList?.let { com.maruf.bcsprostuti.weekly.VocabReplace.apply(db, it, parsed.vocab.map { w -> w.id }) }
                    if (parsed.questions.isNotEmpty()) {
                        c.upsertQuestions(parsed.questions)
                        com.maruf.bcsprostuti.mistakes.Graduation(db).dedupeAgainst(parsed.questions)
                        // the user's corrections of doubtful questions survive content updates
                        com.maruf.bcsprostuti.bank.Corrections(db.kv(), c).applyTo(parsed.questions.map { it.id })
                    }
                    if (parsed.merged.isNotEmpty()) {
                        // repeated questions now live once (with every exam in `source`): drop the copies,
                        // and a fix the user made on a copy moves to the question it was merged into
                        val corrections = com.maruf.bcsprostuti.bank.Corrections(db.kv(), c)
                        corrections.moveAll(parsed.merged)
                        parsed.merged.keys.chunked(500).forEach { c.deleteQuestions(it) }
                        corrections.applyTo(parsed.merged.values.toSet())
                    }
                }
                if (parsed.questions.isNotEmpty() || parsed.merged.isNotEmpty()) onContentChanged()
                Report(
                    files = 1, chapters = parsed.chapters.size, memo = parsed.memo.size, vocab = parsed.vocab.size,
                    questions = parsed.questions.size, problems = parsed.problems.map { "$fileName: $it" },
                )
            }
        }
    }

    /**
     * The user's own MCQ file: a question the bank already has (same normalised text) is not added again — its exam is
     * appended to `source` (repeated questions are stored once); the rest are inserted under their sorted subject/topic.
     */
    /** Questions from the community library: same rules as the user's own file (repeats only add their exam). */
    suspend fun importQuestions(name: String, items: List<com.maruf.bcsprostuti.data.Question>): Report =
        importOwnQuestions(name, ParsedFile.Questions(items))

    private suspend fun importOwnQuestions(fileName: String, parsed: ParsedFile.Questions): Report {
        var added = 0
        var repeated = 0
        db.withTransaction {
            val c = db.content()
            val existingByKey = HashMap<String, String>()
            for (row in c.questionTexts("")) existingByKey.putIfAbsent(com.maruf.bcsprostuti.mistakes.Srs.normKey(row.key), row.id)
            val upserts = ArrayList<com.maruf.bcsprostuti.data.Question>()
            for (q in parsed.items) {
                val oldId = existingByKey[com.maruf.bcsprostuti.mistakes.Srs.normKey(q.question)]
                val old = oldId?.let { c.questionsByIds(listOf(it)).firstOrNull() }
                if (old != null) {
                    repeated++
                    upserts += SimpleQuestions.mergeInto(old, q)
                } else {
                    added++
                    upserts += q
                }
            }
            upserts.chunked(500).forEach { c.upsertQuestions(it) }
            com.maruf.bcsprostuti.bank.Corrections(db.kv(), c).applyTo(upserts.map { it.id })
            com.maruf.bcsprostuti.mistakes.Graduation(db).dedupeAgainst(upserts)
        }
        onContentChanged()
        return Report(files = 1, questions = added, repeated = repeated, problems = parsed.problems.map { "$fileName: $it" })
    }

    private fun listAssets(dir: String): List<String> {
        val names = context.assets.list(dir) ?: return emptyList()
        return names.flatMap { name ->
            val path = "$dir/$name"
            if (name.endsWith(".json") || name.endsWith(".csv") || name.endsWith(".html")) listOf(path) else listAssets(path)
        }
    }

    private fun apkStamp(): String {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION") pm.getPackageInfo(context.packageName, 0)
        }
        return "${info.lastUpdateTime}"
    }

    companion object {
        const val KEY_BUNDLED = "content.bundledStamp"
        const val ROUTINE_PREFIX = "routine."
    }
}
