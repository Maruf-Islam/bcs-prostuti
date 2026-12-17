package com.maruf.bcsprostuti.weekly

import com.maruf.bcsprostuti.data.Question
import com.maruf.bcsprostuti.exam.QuizQuestion
import java.text.Normalizer
import kotlin.random.Random

/** One memorized item of the week (a Word Smart word, an idiom or a typed entry). */
data class MemoEntry(
    /** "vocab", "idiom" or an EntryKind */
    val kind: String,
    val term: String,
    val answer: String,
    val extra: String = "",
    val day: Long = 0,
    /** What to edit: "vocab:<wordId>@<taskId>", "memo:<itemId>@<taskId>" or "entry:<entryId>" ("" = not editable). */
    val ref: String = "",
    /** Everything else known about the item (Word Smart notes, examples, dictionary …), shown when the row is tapped. */
    val details: List<Detail> = emptyList(),
    /** Labelled rows always shown under the term (Word Smart words: Meaning, বাংলা, Synonyms, Antonyms, Example). */
    val rows: List<Detail> = emptyList(),
    /** Small tag beside the term (a word's part of speech: "verb"). */
    val tag: String = "",
)

data class Detail(val label: String, val text: String)

/** How a Word Smart word is shown (pure): a short meaning for the one-line row / MCQs and the full details on tap. */
object VocabText {
    private val POS = mapOf("v" to "verb", "n" to "noun", "adj" to "adjective", "adv" to "adverb", "prep" to "preposition")

    /** The first [n] Bangla meanings ("কমানো, ঝিমান, দূর করা, …" → "কমানো, ঝিমান, দূর করা"). */
    fun short(meaning: String, n: Int = 3): String {
        val parts = meaning.split(',', '،', ';').map { it.trim() }.filter { it.isNotEmpty() }
        return if (parts.size <= n) meaning.trim() else parts.take(n).joinToString(", ")
    }

    fun posName(pos: String): String = POS[pos.trim().trimEnd('.').lowercase()] ?: pos.trim()

    /** "(v.) to subside; to reduce · Syn: a, b, c, d · Ant: x, y, z" */
    fun extra(w: com.maruf.bcsprostuti.data.VocabWord): String = listOfNotNull(
        listOfNotNull(w.pos.takeIf { it.isNotBlank() }?.let { "(${it.trimEnd('.')}.)" }, w.definition.takeIf { it.isNotBlank() })
            .joinToString(" ").takeIf { it.isNotBlank() },
        w.synonyms.takeIf { it.isNotEmpty() }?.let { "Syn: " + it.take(4).joinToString(", ") },
        w.antonyms.takeIf { it.isNotEmpty() }?.let { "Ant: " + it.take(3).joinToString(", ") },
        w.example.takeIf { it.isNotBlank() && w.examples.isEmpty() }?.let { "Ex: $it" },
    ).joinToString(" · ")

    private const val SYN_ROW = 5
    private const val ANT_ROW = 4

    private fun examplesOf(w: com.maruf.bcsprostuti.data.VocabWord): List<String> =
        w.examples.ifEmpty { listOfNotNull(w.example.takeIf { e -> e.isNotBlank() }) }

    /** The card's rows, one fact per row: English meaning, Bangla meaning, synonyms, antonyms, one example. */
    fun rows(w: com.maruf.bcsprostuti.data.VocabWord): List<Detail> = listOfNotNull(
        w.definition.takeIf { it.isNotBlank() }?.let { Detail("Meaning", it) },
        w.meaningBn.takeIf { it.isNotBlank() }?.let { Detail("বাংলা", short(it)) },
        w.synonyms.takeIf { it.isNotEmpty() }?.let { Detail("Synonyms", it.take(SYN_ROW).joinToString(", ")) },
        w.antonyms.takeIf { it.isNotEmpty() }?.let { Detail("Antonyms", it.take(ANT_ROW).joinToString(", ")) },
        examplesOf(w).firstOrNull()?.let { Detail("Example", it) },
    )

    /** What a tap adds below the rows (only what the rows don't already show). */
    fun more(w: com.maruf.bcsprostuti.data.VocabWord): List<Detail> = listOfNotNull(
        w.pronunciation.takeIf { it.isNotBlank() }?.let { Detail("Pronunciation", it) },
        w.meaningBn.takeIf { it.isNotBlank() && short(it) != it.trim() }?.let { Detail("সব বাংলা অর্থ", it) },
        w.synonyms.takeIf { it.size > SYN_ROW }?.let { Detail("All synonyms", it.joinToString(", ")) },
        w.antonyms.takeIf { it.size > ANT_ROW }?.let { Detail("All antonyms", it.joinToString(", ")) },
        w.notes.takeIf { it.isNotEmpty() }?.let { Detail("Word Smart notes", it.joinToString("\n")) },
        examplesOf(w).drop(1).takeIf { it.isNotEmpty() }?.let { Detail("More examples", it.joinToString("\n") { e -> "• $e" }) },
        w.detail.takeIf { it.isNotEmpty() }?.let { Detail("অভিধান", it.joinToString("\n")) },
        w.source.takeIf { it.isNotBlank() }?.let { Detail("Source", it) },
    )

    fun details(w: com.maruf.bcsprostuti.data.VocabWord): List<Detail> = listOfNotNull(
        w.pronunciation.takeIf { it.isNotBlank() }?.let { Detail("Pronunciation", it) },
        w.definition.takeIf { it.isNotBlank() }?.let { Detail("Meaning" + (w.pos.takeIf { p -> p.isNotBlank() }?.let { p -> " (${posName(p)})" } ?: ""), it) },
        Detail("বাংলা অর্থ", w.meaningBn),
        w.synonyms.takeIf { it.isNotEmpty() }?.let { Detail("Synonyms", it.joinToString(", ")) },
        w.antonyms.takeIf { it.isNotEmpty() }?.let { Detail("Antonyms", it.joinToString(", ")) },
        w.notes.takeIf { it.isNotEmpty() }?.let { Detail("Word Smart notes", it.joinToString("\n")) },
        (w.examples.ifEmpty { listOfNotNull(w.example.takeIf { e -> e.isNotBlank() }) }).takeIf { it.isNotEmpty() }
            ?.let { Detail("Examples", it.joinToString("\n") { e -> "• $e" }) },
        w.detail.takeIf { it.isNotEmpty() }?.let { Detail("অভিধান", it.joinToString("\n")) },
        w.source.takeIf { it.isNotBlank() }?.let { Detail("Source", it) },
    )
}

/**
 * An idiom as card rows (pure). Stored as answer = "বাংলা অর্থ। (note)" and extra = "English meaning · Ex: example";
 * becomes Meaning / বাংলা / Note / Example rows. A Bangla-only extra (no "Ex:") is a note, not an English meaning.
 */
object IdiomText {
    private val TRAILING_NOTE = Regex("""^(.*?)\s*\(([^()]*)\)\s*$""")
    private val BANGLA = Regex("[\u0980-\u09FF]")

    fun rows(answer: String, extra: String): List<Detail> {
        val m = TRAILING_NOTE.find(answer.trim())?.takeIf { it.groupValues[1].isNotBlank() }
        val bn = m?.groupValues?.get(1) ?: answer.trim()
        val note = m?.groupValues?.get(2)?.trim().orEmpty()
        val ex = extra.indexOf("Ex:")
        val head = (if (ex >= 0) extra.substring(0, ex) else extra).trim().trimEnd('·').trim()
        val example = if (ex >= 0) extra.substring(ex + 3).trim() else ""
        val headIsNote = head.isNotEmpty() && ex < 0 && BANGLA.containsMatchIn(head)
        return listOfNotNull(
            head.takeIf { it.isNotEmpty() && !headIsNote }?.let { Detail("Meaning", it) },
            bn.takeIf { it.isNotEmpty() }?.let { Detail("বাংলা", it) },
            listOf(note, if (headIsNote) head else "").filter { it.isNotEmpty() }.joinToString("\n").takeIf { it.isNotEmpty() }?.let { Detail("Note", it) },
            example.takeIf { it.isNotEmpty() }?.let { Detail("Example", it) },
        )
    }
}

/**
 * MCQs for memorized items (pure). Each item gets exactly one question: a real exam question from the bank that contains
 * the item (BCS / Petrobangla / BCIC … patterns) when there is one in a matching topic, otherwise a generated one whose
 * distractors come from the same kind of items.
 */
object MemoQuiz {
    const val ENGLISH = "English Language & Literature"
    const val BANGLA = "বাংলা ভাষা ও সাহিত্য"
    private val PREPOSITIONS = listOf(
        "at", "by", "for", "from", "in", "into", "of", "on", "to", "with", "about", "against", "upon", "over", "among", "off", "up",
        "after", "between", "through", "towards", "under", "without", "within", "across", "along", "behind", "beside", "below",
        "above", "during", "except", "out", "down", "around", "onto", "beyond",
    )

    /** The preposition a typed phrase ends with ("Abide by" → "by"), or null. */
    fun prepositionOf(term: String): String? =
        term.trim().split(Regex("\\s+")).lastOrNull()?.lowercase()?.trim('.', ',', ';')?.takeIf { it in PREPOSITIONS && term.trim().contains(' ') }

    /**
     * Appropriate Preposition MCQ: blank the preposition in the example sentence ("We must abide ___ the rules.") or in
     * the phrase itself ("Abide ___"); the options are prepositions. Entries typed before v1.17's fields (answer = a
     * bare preposition) still work.
     */
    fun prepositionQuestion(item: MemoEntry): Pair<String, String>? {
        val old = item.answer.trim().lowercase().takeIf { it in PREPOSITIONS }
        if (old != null) return "Choose the appropriate preposition: ${item.term.trim()} ___" to old
        val prep = prepositionOf(item.term) ?: return null
        val head = item.term.trim().split(Regex("\\s+")).dropLast(1).joinToString(" ")
        val stemWord = head.split(' ').last().take(4)
        val blanked = Regex("(?i)\\b(${Regex.escape(stemWord)}\\w*)\\s+${Regex.escape(prep)}\\b").find(item.extra)
            ?.let { m -> item.extra.replaceRange(m.range, m.groupValues[1] + " ___") }
        return if (blanked != null) "Fill in the blank with the appropriate preposition: $blanked" to prep
        else "Choose the appropriate preposition: $head ___" to prep
    }
    private val VOCAB_TOPICS = setOf("Vocabulary", "Synonym", "Antonym")
    private val IDIOM_TOPICS = setOf("Idioms & Phrases")

    fun subjectOf(kind: String): String = when (kind) {
        "vocab", "idiom", EntryKind.PREP, EntryKind.OWS, EntryKind.ANALOGY, EntryKind.LITERARY -> ENGLISH
        else -> BANGLA
    }

    fun topicOf(kind: String): String = when (kind) {
        "vocab" -> "Vocabulary"
        "idiom" -> "Idioms & Phrases"
        else -> EntryKind.def(kind).bankTopics.firstOrNull() ?: EntryKind.def(kind).name
    }

    /** Group label used in the Thursday revision hub. */
    fun groupOf(kind: String): String = when (kind) {
        "vocab" -> "English Vocabulary"
        "idiom" -> "Idioms & Phrases"
        else -> EntryKind.def(kind).name
    }

    private fun bankTopics(kind: String): Set<String> = when (kind) {
        "vocab" -> VOCAB_TOPICS
        "idiom" -> IDIOM_TOPICS
        else -> EntryKind.def(kind).bankTopics.toSet()
    }

    fun norm(s: String): String =
        Normalizer.normalize(s.replace(Regex("</?u>"), ""), Normalizer.Form.NFC).lowercase()
            .replace(Regex("[\\s\\p{Punct}‘’“”।—–]+"), " ").trim()

    /** A bank question in a matching topic whose text or options contain the term (as a whole word/phrase). */
    fun match(item: MemoEntry, bank: List<Question>, used: Set<String> = emptySet()): Question? {
        val t = norm(item.term)
        if (t.length < 3) return null
        val topics = bankTopics(item.kind)
        val subject = subjectOf(item.kind)
        val needle = " $t "
        return bank.firstOrNull { q ->
            q.id !in used && (q.subject == subject || item.kind == EntryKind.ANALOGY) && q.topic in topics && q.options.size >= 2 &&
                (" ${norm(q.question)} ".contains(needle) || q.options.any { " ${norm(it)} ".contains(needle) })
        }
    }

    fun stem(item: MemoEntry): String = when (item.kind) {
        "vocab" -> "What does '${item.term}' mean?"
        "idiom" -> "'${item.term}' — meaning?"
        else -> EntryKind.def(item.kind).ask.format(item.term)
    }

    /** Bangla spelling look-alikes (ি/ী, ু/ূ, ন/ণ, শ/ষ/স, জ/য …) for বানান শুদ্ধি distractors. */
    fun spellingVariants(word: String): List<String> {
        val swaps = listOf("ি" to "ী", "ী" to "ি", "ু" to "ূ", "ূ" to "ু", "ন" to "ণ", "ণ" to "ন", "শ" to "ষ", "ষ" to "শ", "স" to "শ", "জ" to "য", "য" to "জ", "ত্ত" to "ত্ব", "ত্ব" to "ত্ত")
        val out = LinkedHashSet<String>()
        for ((a, b) in swaps) {
            var i = word.indexOf(a)
            while (i >= 0) {
                out += word.substring(0, i) + b + word.substring(i + a.length)
                i = word.indexOf(a, i + 1)
            }
        }
        out.remove(word)
        return out.toList()
    }

    /** "কলম, কিতাব; দুনিয়া" → [কলম, কিতাব, দুনিয়া] */
    fun wordsOf(text: String): List<String> = text.split(',', '،', ';', '|', '\n').map { it.trim() }.filter { it.isNotEmpty() }

    /** A generated question, or null if there aren't enough distinct distractors. */
    fun generated(item: MemoEntry, pool: List<String>, rnd: Random): QuizQuestion? {
        val prepQ = if (item.kind == EntryKind.PREP) prepositionQuestion(item) else null
        // শব্দের উৎস: "আরবি → কলম, কিতাব": the right option is one of the origin's words, the wrong ones are other origins' words
        val originWords = if (item.kind == EntryKind.BN_ORIGIN) wordsOf(item.answer) else emptyList()
        val right = prepQ?.second ?: originWords.randomOrNull(rnd) ?: item.answer.trim()
        if (right.isBlank()) return null
        val candidates: List<String> = when {
            prepQ != null -> PREPOSITIONS.shuffled(rnd)
            originWords.isNotEmpty() -> pool.flatMap { wordsOf(it) }.filter { it !in originWords }.shuffled(rnd)
            item.kind == EntryKind.PREP -> pool.shuffled(rnd)
            item.kind == EntryKind.BN_SHUDDHI -> {
                val one = spellingVariants(right).shuffled(rnd)
                listOf(item.term) + one + one.flatMap { spellingVariants(it) }.shuffled(rnd) + pool.shuffled(rnd)
            }
            else -> pool.shuffled(rnd)
        }
        val wrong = candidates.map { it.trim() }.filter { it.isNotBlank() && norm(it) != norm(right) }.distinctBy { norm(it) }.take(3)
        if (wrong.size < 3) return null
        val explanation = listOf("${item.term} → ${item.answer}", item.extra).filter { it.isNotBlank() }.joinToString(" · ")
        return QuizQuestion(
            key = "g:${item.kind}:${norm(item.term).hashCode()}", subject = subjectOf(item.kind), topic = topicOf(item.kind),
            question = prepQ?.first ?: stem(item), options = (wrong + right).shuffled(rnd), answer = right, explanation = explanation,
            source = "My memorized items (${groupOf(item.kind)})",
        )
    }

    fun fromBank(q: Question, rnd: Random) = QuizQuestion(
        "q:${q.id}", q.subject, q.topic, q.question, q.options.shuffled(rnd), q.answer, q.explanation, q.source, q.answerSource,
    )

    /**
     * One MCQ per item (the memorizing exam: count = number of memorized items; items without enough distractors still get
     * a bank question or are skipped). [pools]: kind → answers of all items of that kind (distractors).
     */
    fun build(items: List<MemoEntry>, bank: List<Question>, pools: Map<String, List<String>>, rnd: Random, preferBank: Boolean = true): List<QuizQuestion> {
        val used = HashSet<String>()
        val out = ArrayList<QuizQuestion>(items.size)
        for (item in items) {
            val b = if (preferBank) match(item, bank, used) else null
            if (b != null) {
                used += b.id
                out += fromBank(b, rnd)
                continue
            }
            val sameSubject = pools.filterKeys { subjectOf(it) == subjectOf(item.kind) && it != item.kind }.values.flatten()
            val pool = (pools[item.kind].orEmpty() + if ((pools[item.kind]?.size ?: 0) < 6) sameSubject else emptyList())
            generated(item, pool, rnd)?.let { out += it }
        }
        return out.distinctBy { it.key }
    }
}