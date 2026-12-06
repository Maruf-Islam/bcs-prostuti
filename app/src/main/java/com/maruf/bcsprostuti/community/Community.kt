package com.maruf.bcsprostuti.community

import com.maruf.bcsprostuti.content.ConfigRepository
import com.maruf.bcsprostuti.data.KvDao
import com.maruf.bcsprostuti.data.KvEntry
import com.maruf.bcsprostuti.notes.NoteMeta
import com.maruf.bcsprostuti.notes.NoteStore
import com.maruf.bcsprostuti.quotes.Quote
import com.maruf.bcsprostuti.quotes.QuoteStore
import com.maruf.bcsprostuti.settings.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant

/**
 * Notes, quotes and imported MCQs everyone adds, shared through the community library (CommunityClient):
 *  - add a note/quote → it's uploaded right away (setting "shareMine", per-note "keep private"); offline → next sync;
 *  - the same note (same content fingerprint) or quote (same words) is stored once: a second upload is refused by the
 *    server (409) and the app says "already shared"; a local duplicate is refused before anything is sent;
 *  - sync (Settings button, daily SyncWorker, opening Notes/Quotes) downloads what others added that isn't here yet.
 * Never uploaded: mistakes, typed entries, progress, settings, note quiz state.
 */
class Community(
    private val kv: KvDao,
    private val config: ConfigRepository,
    private val settings: SettingsRepository,
    private val notes: NoteStore,
    private val quotes: QuoteStore,
    private val content: com.maruf.bcsprostuti.data.ContentDao,
    private val importer: com.maruf.bcsprostuti.content.ContentImporter,
) {
    private val lock = Mutex()

    private fun client() = config.config.value.community.let { CommunityClient(it.url.trim(), it.key.trim()) }
    val configured: Boolean get() = client().configured

    fun observeLastAt(): Flow<String?> = kv.observe(KEY_LAST).map { it?.value }

    /** What happened to one upload, in words for a snackbar/line. */
    data class Outcome(val shared: Boolean, val message: String)

    /** Upload one of my notes (after import / when its title and subject are confirmed). */
    suspend fun shareNote(id: String): Outcome = withContext(Dispatchers.IO) {
        val c = client()
        val m = notes.get(id) ?: return@withContext Outcome(false, "")
        when {
            !c.configured -> Outcome(false, "")
            m.source != NoteMeta.USER || m.shareKey != null -> Outcome(m.shareKey != null, "")
            m.keepPrivate || !settings.current().shareMine -> Outcome(false, "Saved on this phone only (sharing is off).")
            else -> uploadNote(c, m)
        }
    }

    private suspend fun uploadNote(c: CommunityClient, m: NoteMeta): Outcome {
        val html = notes.readHtml(m) ?: return Outcome(false, "Note file missing")
        return when (val r = runCatching { c.addNote(m.title, m.subject, html) }.getOrElse { CommunityClient.Added.Failed(it.message ?: "offline") }) {
            is CommunityClient.Added.New -> { notes.setShared(m.id, r.sha); Outcome(true, "Shared with everyone ✓") }
            CommunityClient.Added.Exists -> {
                notes.setShared(m.id, m.key ?: CommunityKeys.noteKey(html))
                Outcome(true, "Someone already shared this same note — it wasn't uploaded again.")
            }
            is CommunityClient.Added.Failed -> Outcome(false, "Saved on this phone; it will be shared at the next sync (${r.message.take(60)}).")
        }
    }

    sealed interface QuoteCheck {
        data object Ok : QuoteCheck
        /** Already in my list. */
        data class Here(val existing: Quote) : QuoteCheck
        /** Not here, but someone shared it: it was added to my list from the library. */
        data class Shared(val existing: Quote) : QuoteCheck
    }

    /**
     * Before saving a new quote (or a changed text): is it a duplicate? Checks this phone, then the library (if online);
     * a quote found in the library is added here from there, so nobody stores a second copy.
     */
    suspend fun checkQuote(text: String, exceptId: String? = null): QuoteCheck = withContext(Dispatchers.IO) {
        quotes.duplicateOf(text, exceptId)?.let { return@withContext QuoteCheck.Here(it) }
        val c = client()
        val norm = CommunityKeys.quoteKey(text)
        if (!c.configured || norm.isEmpty()) return@withContext QuoteCheck.Ok
        val remote = runCatching { c.findQuote(norm) }.getOrNull() ?: return@withContext QuoteCheck.Ok
        val q = remote.toQuote()
        quotes.mergeCommunity(listOf(q))
        QuoteCheck.Shared(q)
    }

    /** Upload one of my quotes (after it was saved). */
    suspend fun shareQuote(q: Quote): Outcome = withContext(Dispatchers.IO) {
        val c = client()
        if (!c.configured || q.shared || q.origin == QuoteStore.ORIGIN_COMMUNITY || !settings.current().shareMine) return@withContext Outcome(q.shared, "")
        val norm = q.key
        if (norm.length < 2) return@withContext Outcome(false, "")
        when (val r = runCatching { c.addQuote(RemoteQuote(norm, q.text, q.meaning, q.author, q.topic)) }.getOrElse { CommunityClient.Added.Failed(it.message ?: "offline") }) {
            is CommunityClient.Added.New -> { quotes.setShared(listOf(q.id)); Outcome(true, "Shared with everyone ✓") }
            CommunityClient.Added.Exists -> { quotes.setShared(listOf(q.id)); Outcome(true, "This quote already exists in the shared list.") }
            is CommunityClient.Added.Failed -> Outcome(false, "Saved; it will be shared at the next sync.")
        }
    }

    // ---------------- imported MCQs ----------------

    private suspend fun sentQuestions(): MutableSet<String> =
        kv.get(KEY_Q_SENT)?.value?.split("\n")?.filter { it.isNotEmpty() }?.toHashSet() ?: HashSet()

    private suspend fun saveSent(ids: Set<String>) = kv.put(KvEntry(KEY_Q_SENT, ids.joinToString("\n")))

    /**
     * Upload the MCQs imported on this phone (ids "imp-…") that weren't sent yet. The library keeps one copy per
     * question + option set; returns (new, already there) or null when nothing was pending / sharing is off.
     */
    private suspend fun uploadQuestions(c: CommunityClient): Pair<Int, Int>? {
        if (!settings.current().shareMine) return null
        val sent = sentQuestions()
        val pending = content.importedQuestions().filter { it.id !in sent && it.options.size in 2..6 && it.answer.isNotBlank() }
        if (pending.isEmpty()) return null
        val rows = pending.map {
            RemoteQuestion(
                CommunityKeys.questionKey(it.question, it.options), it.subject, it.topic, it.question, it.options, it.answer,
                it.explanation, it.source, it.bcs, it.confidence,
            )
        }
        val fresh = c.addQuestions(rows)
        saveSent(sent + pending.map { it.id })
        return fresh.size to (rows.map { it.key }.toSet().size - fresh.size)
    }

    /** After an import on the Exams tab: share the new questions now. A line for the import message, or null. */
    suspend fun shareQuestions(): String? = withContext(Dispatchers.IO) {
        val c = client()
        if (!c.configured) return@withContext null
        runCatching { uploadQuestions(c) }.fold(
            { r -> r?.let { (new, dup) -> "Shared with everyone: $new new" + if (dup > 0) " · $dup were already shared by someone (not stored twice)" else "" } },
            { "Saved here; will be shared at the next sync (${it.message?.take(60)})" },
        )
    }

    /** MCQs others imported since the last sync → the bank (a question already here only gets its exam added). */
    private suspend fun downloadQuestions(c: CommunityClient): Int {
        // a few minutes of overlap: rows committed late with an earlier timestamp aren't missed (re-import is idempotent)
        val since = kv.get(KEY_Q_AT)?.value?.let { runCatching { Instant.parse(it).minusSeconds(600).toString() }.getOrNull() }
        val rows = c.questionsSince(since)
        if (rows.isEmpty()) return 0
        val items = rows.filter { it.options.size >= 2 && it.answer in it.options }.map {
            com.maruf.bcsprostuti.data.Question(
                id = com.maruf.bcsprostuti.content.SimpleQuestions.idFor(it.question), subject = it.subject, topic = it.topic,
                question = it.question, options = it.options, answer = it.answer, explanation = it.explanation, source = it.source,
                bcs = it.bcs, answerSource = "Shared by a BCS Prostuti user", confidence = if (it.confidence == "low") "low" else "high",
            )
        }
        val r = importer.importQuestions("community", items)
        // downloaded ones are not "mine to upload"
        saveSent(sentQuestions() + items.map { it.id })
        rows.mapNotNull { r -> r.created_at?.let(::instant) }.maxOrNull()?.let { kv.put(KvEntry(KEY_Q_AT, it.toString())) }
        return r.questions
    }

    /** PostgREST timestamps: "2026-12-07T01:30:12.123456+00:00". */
    private fun instant(s: String): Instant? = runCatching { java.time.OffsetDateTime.parse(s.replace(' ', 'T')).toInstant() }
        .recoverCatching { Instant.parse(s) }.getOrNull()

    data class SyncResult(val ok: Boolean, val summary: String)

    /** Upload what's pending, then download what others added. Safe to call often. */
    suspend fun syncNow(): SyncResult = lock.withLock {
        withContext(Dispatchers.IO) {
            val c = client()
            if (!c.configured) return@withContext SyncResult(false, "Community library not set up")
            runCatching {
                var up = 0
                if (settings.current().shareMine) {
                    for (m in notes.withKeys().filter { it.source == NoteMeta.USER && it.shareKey == null && !it.keepPrivate }) {
                        if (uploadNote(c, m).shared) up++
                    }
                    for (q in quotes.all().filter { !it.shared && it.origin != QuoteStore.ORIGIN_COMMUNITY }) {
                        if (shareQuote(q).shared) up++
                    }
                }
                val upQ = uploadQuestions(c)?.first ?: 0
                val newQ = downloadQuestions(c)
                // download: notes whose fingerprint isn't here (mine, bundled or earlier downloads, hidden included)
                val known = notes.withKeys().flatMap { listOfNotNull(it.key, it.shareKey) }.toHashSet()
                var newNotes = 0
                for (r in c.notes()) {
                    if (r.sha in known) continue
                    val html = c.noteHtml(r.sha) ?: continue
                    notes.putCommunity(r.sha, r.title, r.subject, html)
                    known += r.sha
                    newNotes++
                }
                val newQuotes = quotes.mergeCommunity(c.quotes().map { it.toQuote() })
                kv.put(KvEntry(KEY_LAST, Instant.now().toString()))
                val parts = listOfNotNull(
                    if (newNotes > 0) "$newNotes new notes" else null,
                    if (newQuotes > 0) "$newQuotes new quotes" else null,
                    if (newQ > 0) "$newQ new questions" else null,
                    if (up + upQ > 0) "${up + upQ} of yours shared" else null,
                )
                SyncResult(true, if (parts.isEmpty()) "Community: up to date" else "Community: " + parts.joinToString(", "))
            }.getOrElse { SyncResult(false, "Community sync failed: ${it.message ?: it.javaClass.simpleName}") }
        }
    }

    private fun RemoteQuote.toQuote() = Quote(
        id = CommunityKeys.quoteId(norm), text = text, meaning = meaning, author = author, topic = topic,
        addedAt = created_at.ifBlank { Instant.now().toString() }, shared = true, origin = QuoteStore.ORIGIN_COMMUNITY,
    )

    companion object {
        const val KEY_LAST = "community.lastAt"
        const val KEY_Q_SENT = "community.questions.sent"
        const val KEY_Q_AT = "community.questions.at"
    }
}
