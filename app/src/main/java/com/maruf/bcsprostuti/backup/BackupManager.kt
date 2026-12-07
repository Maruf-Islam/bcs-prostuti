package com.maruf.bcsprostuti.backup

import android.content.Context
import androidx.room.withTransaction
import com.maruf.bcsprostuti.BuildConfig
import com.maruf.bcsprostuti.data.AppDatabase
import com.maruf.bcsprostuti.data.Chapter
import com.maruf.bcsprostuti.data.DayPlan
import com.maruf.bcsprostuti.data.ExamAttempt
import com.maruf.bcsprostuti.data.EntryItem
import com.maruf.bcsprostuti.data.KvEntry
import com.maruf.bcsprostuti.data.MemoItem
import com.maruf.bcsprostuti.data.MistakeItem
import com.maruf.bcsprostuti.data.Question
import com.maruf.bcsprostuti.data.Subject
import com.maruf.bcsprostuti.data.TaskEntity
import com.maruf.bcsprostuti.data.TrackState
import com.maruf.bcsprostuti.data.VocabProgress
import com.maruf.bcsprostuti.data.VocabWord
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant

/** Full JSON dump of the database (progress + content). Format "bcs-backup/1", documented in CLAUDE.md. */
@Serializable
data class BackupFile(
    val schema: String = "bcs-backup/1",
    val exportedAt: String = "",
    val appVersion: String = "",
    val dbVersion: Int = 0,
    val tasks: List<TaskEntity> = emptyList(),
    val dayPlans: List<DayPlan> = emptyList(),
    val tracks: List<TrackState> = emptyList(),
    val vocabProgress: List<VocabProgress> = emptyList(),
    val exams: List<ExamAttempt> = emptyList(),
    val mistakes: List<MistakeItem> = emptyList(),
    val kv: List<KvEntry> = emptyList(),
    /** Typed memorizing entries (DB v2). */
    val entries: List<EntryItem> = emptyList(),
    val subjects: List<Subject> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val memoItems: List<MemoItem> = emptyList(),
    val vocab: List<VocabWord> = emptyList(),
    val questions: List<Question> = emptyList(),
    /** Written by the web version (WEB_PLAN.md): progress only, no content rows. */
    val progressOnly: Boolean = false,
) {
    /**
     * A backup without content (the web's) must not wipe this phone's questions/vocab/notes on restore. A web backup's
     * [questions] are only the user's own rows (mastered mistakes "grad-…", own imports "imp-…"): upserted, never cleared.
     */
    val keepsContent: Boolean
        get() = progressOnly || (questions.isEmpty() && vocab.isEmpty() && memoItems.isEmpty() && chapters.isEmpty())

    companion object {
        /**
         * kv after restoring a progress-only backup: the backup's keys win, keys only this phone has (notes index, sync
         * and update state, content stamp …) are kept. A full phone backup still replaces kv entirely.
         */
        fun mergeKv(phone: List<KvEntry>, backup: List<KvEntry>): List<KvEntry> {
            val merged = phone.associateBy { it.key } + backup.associateBy { it.key }
            // days the app was opened (heatmap): both devices' days are kept
            val opened = com.maruf.bcsprostuti.core.Activity.KEY
            val days = com.maruf.bcsprostuti.core.Activity.union(phone.firstOrNull { it.key == opened }?.value, backup.firstOrNull { it.key == opened }?.value)
            return (merged + if (merged.containsKey(opened)) mapOf(opened to KvEntry(opened, days)) else emptyMap()).values.toList()
        }
    }
}

class BackupManager(private val context: Context, private val db: AppDatabase, private val onRestored: () -> Unit = {}) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = false }

    suspend fun export(): String {
        val c = db.content()
        val file = db.withTransaction {
            BackupFile(
                exportedAt = Instant.now().toString(),
                appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                dbVersion = AppDatabase.VERSION,
                tasks = db.tasks().all(),
                dayPlans = db.dayPlans().all(),
                tracks = db.tracks().all(),
                vocabProgress = db.vocabProgress().all(),
                exams = db.exams().all(),
                mistakes = db.mistakes().all(),
                kv = db.kv().all(),
                entries = db.entries().all(),
                subjects = c.allSubjects(),
                chapters = c.allChapters(),
                memoItems = c.allMemo(),
                vocab = c.allVocab(),
                questions = c.allQuestions(),
            )
        }
        return json.encodeToString(BackupFile.serializer(), file)
    }

    /**
     * Replaces everything with the backup's contents. Throws if the file is not a valid backup. A web backup
     * ([BackupFile.keepsContent]) replaces progress only: content tables stay, phone-only kv keys are kept.
     * The current data is saved first (filesDir/backups, last 10) so a wrong restore can be undone by adb/scripts.
     */
    suspend fun restore(text: String): BackupFile {
        val b = json.decodeFromString(BackupFile.serializer(), text)
        require(b.schema.startsWith("bcs-backup")) { "Not a backup file" }
        require(b.dbVersion <= AppDatabase.VERSION) { "This backup is from a newer app version — update the app first" }
        runCatching { writeInternal() }
        val c = db.content()
        db.withTransaction {
            val phoneKv = db.kv().all()
            val kv = if (b.keepsContent) BackupFile.mergeKv(phoneKv, b.kv)
            else BackupFile.mergeKv(phoneKv.filter { it.key == com.maruf.bcsprostuti.core.Activity.KEY }, b.kv) // opened days are never lost
            db.tasks().clear(); db.dayPlans().clear(); db.tracks().clear(); db.vocabProgress().clear()
            db.exams().clear(); db.mistakes().clear(); db.kv().clear(); db.entries().clear()
            if (!b.keepsContent) {
                c.clearSubjects(); c.clearChapters(); c.clearMemo(); c.clearVocab(); c.clearQuestions()
                c.upsertSubjects(b.subjects); c.upsertChapters(b.chapters); c.upsertMemo(b.memoItems)
                c.upsertVocab(b.vocab); c.upsertQuestions(b.questions)
            } else if (b.questions.isNotEmpty()) {
                c.upsertQuestions(b.questions.filter { it.id.startsWith("grad-") || it.id.startsWith("imp-") })
            }
            db.tasks().insertAll(b.tasks); db.dayPlans().upsertAll(b.dayPlans); db.tracks().upsertAll(b.tracks)
            db.vocabProgress().upsertAll(b.vocabProgress); db.exams().insertAll(b.exams)
            db.mistakes().upsertAll(b.mistakes); db.kv().putAll(kv); db.entries().upsertAll(b.entries)
        }
        onRestored()
        return b
    }

    /** Internal copy used by scripts/install.sh (pulled with `adb exec-out run-as`). Keeps the last 10. */
    suspend fun writeInternal(): File {
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val text = export()
        val stamped = File(dir, "backup-${System.currentTimeMillis()}.json")
        stamped.writeText(text)
        File(dir, "latest.json").writeText(text)
        dir.listFiles { f -> f.name.startsWith("backup-") }?.sortedByDescending { it.name }?.drop(10)?.forEach { it.delete() }
        return stamped
    }
}
