package com.maruf.bcsprostuti.content

import com.maruf.bcsprostuti.data.Chapter
import com.maruf.bcsprostuti.data.MemoItem
import com.maruf.bcsprostuti.data.Question
import com.maruf.bcsprostuti.data.VocabWord
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.text.Normalizer

// ---- On-disk JSON shapes (documented in CLAUDE.md) ----

@Serializable
data class ContentJson(
    val schema: String = "",
    val pack: String? = null,
    val chapters: List<ChapterJson> = emptyList(),
    val memoItems: List<MemoJson> = emptyList(),
    val vocab: List<VocabJson> = emptyList(),
    val questions: List<QuestionJson> = emptyList(),
)

@Serializable
data class ChapterJson(
    val id: String,
    /** Subject id ("bangladesh") or exact subject name. */
    val subject: String,
    val order: Int = 0,
    val title: String,
    val notes: String = "",
    val sourceBook: String? = null,
    val pageStart: Int? = null,
    val pageEnd: Int? = null,
    val topicId: String? = null,
)

@Serializable
data class MemoJson(
    val id: String,
    val topic: String,
    val order: Int = 0,
    val item: String,
    val answer: String,
    val extra: String? = null,
    val sourcePage: String? = null,
    val confidence: String = "high",
    val sample: Boolean = false,
)

@Serializable
data class VocabJson(
    val id: String? = null,
    val word: String,
    @SerialName("meaning_bn") val meaningBn: String = "",
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList(),
    val order: Int? = null,
    val sample: Boolean = false,
)

@Serializable
data class QuestionJson(
    val id: String,
    val subject: String,
    val topic: String = "",
    val chapterId: String? = null,
    val question: String,
    val options: List<String> = emptyList(),
    val answer: String,
    val explanation: String = "",
    val source: String = "",
    val bcs: Int? = null,
    val answerSource: String = "",
    val confidence: String = "high",
)

sealed interface ParsedFile {
    data class Content(
        val chapters: List<Chapter> = emptyList(),
        val memo: List<MemoItem> = emptyList(),
        val vocab: List<VocabWord> = emptyList(),
        val questions: List<Question> = emptyList(),
        val problems: List<String> = emptyList(),
    ) : ParsedFile

    data class Config(val text: String) : ParsedFile
    data class Unsupported(val reason: String) : ParsedFile
}

/**
 * Pure parser: text in, entities out. Accepts
 *  - {"schema":"bcs-config/1", ...}          -> config
 *  - {"schema":"bcs-content/1", sections...} -> content (chapters, memoItems, vocab, questions)
 *  - a bare JSON array of vocab objects ({word, meaning_bn, ...})
 *  - vocab CSV with header: word,meaning_bn,synonyms,antonyms (lists separated by ; or |)
 * All text is NFC-normalised and trimmed. Invalid entries are skipped and reported.
 */
object ContentParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

    fun nfc(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFC).trim()
    private fun nfcOrNull(s: String?): String? = s?.let(::nfc)?.takeIf { it.isNotEmpty() }

    fun slug(s: String): String =
        nfc(s).lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), "-").trim('-')

    fun listIdFor(fileName: String): String = fileName.substringAfterLast('/').substringBeforeLast('.')

    fun parse(fileName: String, text: String, subjectIdByName: Map<String, String> = emptyMap()): ParsedFile {
        if (fileName.endsWith(".csv", ignoreCase = true)) return parseVocabCsv(listIdFor(fileName), text)
        val root: JsonElement = try {
            json.parseToJsonElement(text)
        } catch (e: Exception) {
            return ParsedFile.Unsupported("JSON পড়া যায়নি: ${e.message?.take(120)}")
        }
        if (root is JsonArray) {
            val first = root.firstOrNull() as? JsonObject
            return when {
                first == null -> ParsedFile.Content()
                "myAnswer" in first || "wrongCount" in first ->
                    ParsedFile.Unsupported("ভুল প্রশ্ন ব্যাংকের ইমপোর্ট ফেজ ৪-এ আসবে")
                "word" in first -> vocabFromJson(listIdFor(fileName), root.map { json.decodeFromJsonElement(VocabJson.serializer(), it) })
                else -> ParsedFile.Unsupported("অজানা ফরম্যাট (array)")
            }
        }
        val obj = root.jsonObject
        val schema = (obj["schema"] as? JsonPrimitive)?.content.orEmpty()
        return when {
            schema.startsWith("bcs-config") -> ParsedFile.Config(text)
            schema.startsWith("bcs-content") -> parseContent(listIdFor(fileName), json.decodeFromJsonElement(ContentJson.serializer(), obj), subjectIdByName)
            schema.startsWith("bcs-backup") -> ParsedFile.Unsupported("এটি ব্যাকআপ ফাইল — সেটিংস → রিস্টোর ব্যবহার করুন")
            "mistakes" in obj || "items" in obj -> ParsedFile.Unsupported("ভুল প্রশ্ন ব্যাংকের ইমপোর্ট ফেজ ৪-এ আসবে")
            else -> ParsedFile.Unsupported("\"schema\" ফিল্ড নেই বা অজানা: '$schema'")
        }
    }

    private fun parseContent(listId: String, c: ContentJson, subjectIdByName: Map<String, String>): ParsedFile.Content {
        val problems = mutableListOf<String>()
        val seen = HashSet<String>()
        fun dup(kind: String, id: String): Boolean {
            if (!seen.add("$kind:$id")) { problems += "$kind '$id' দুবার আছে"; return true }
            return false
        }

        val chapters = c.chapters.mapNotNull { ch ->
            val id = nfc(ch.id)
            if (id.isEmpty() || nfc(ch.title).isEmpty()) { problems += "chapter: id/title ফাঁকা"; return@mapNotNull null }
            if (dup("chapter", id)) return@mapNotNull null
            val subj = nfc(ch.subject).let { subjectIdByName[it] ?: it }
            Chapter(
                id = id, subjectId = subj, sortOrder = ch.order, title = nfc(ch.title), notes = ch.notes.trim().let(::nfc),
                sourceBook = nfcOrNull(ch.sourceBook), pageStart = ch.pageStart, pageEnd = ch.pageEnd, topicId = nfcOrNull(ch.topicId),
            )
        }

        val memo = c.memoItems.mapIndexedNotNull { i, m ->
            val id = nfc(m.id)
            if (id.isEmpty() || nfc(m.item).isEmpty() || nfc(m.answer).isEmpty()) { problems += "memo #$i: id/item/answer ফাঁকা"; return@mapIndexedNotNull null }
            if (dup("memo", id)) return@mapIndexedNotNull null
            if (m.confidence !in CONFIDENCE) problems += "memo '$id': confidence '${m.confidence}' (high/low হওয়া উচিত)"
            MemoItem(
                id = id, topicId = nfc(m.topic), sortOrder = if (m.order != 0) m.order else i, item = nfc(m.item), answer = nfc(m.answer),
                extra = nfcOrNull(m.extra), sourcePage = nfcOrNull(m.sourcePage), confidence = m.confidence.takeIf { it in CONFIDENCE } ?: "low", sample = m.sample,
            )
        }

        val questions = c.questions.mapNotNull { q ->
            val id = nfc(q.id)
            val options = q.options.map(::nfc)
            val answer = nfc(q.answer)
            when {
                id.isEmpty() || nfc(q.question).isEmpty() || answer.isEmpty() -> { problems += "question: id/question/answer ফাঁকা"; return@mapNotNull null }
                options.isNotEmpty() && answer !in options -> { problems += "question '$id': answer অপশনের সাথে মেলে না"; return@mapNotNull null }
                dup("question", id) -> return@mapNotNull null
            }
            Question(
                id = id, subject = nfc(q.subject), topic = nfc(q.topic), chapterId = nfcOrNull(q.chapterId), question = nfc(q.question),
                options = options, answer = answer, explanation = nfc(q.explanation), source = nfc(q.source), bcs = q.bcs,
                answerSource = nfc(q.answerSource), confidence = q.confidence.takeIf { it in CONFIDENCE } ?: "low",
            )
        }

        val vocab = vocabFromJson(listId, c.vocab)
        return ParsedFile.Content(chapters, memo, vocab.vocab, questions, problems + vocab.problems)
    }

    private fun vocabFromJson(listId: String, items: List<VocabJson>): ParsedFile.Content {
        val problems = mutableListOf<String>()
        val seen = HashSet<String>()
        val words = items.mapIndexedNotNull { i, v ->
            val word = nfc(v.word)
            if (word.isEmpty() || nfc(v.meaningBn).isEmpty()) { problems += "vocab #${i + 1}: word/meaning_bn ফাঁকা"; return@mapIndexedNotNull null }
            val id = nfcOrNull(v.id) ?: "v-${slug(word)}"
            if (!seen.add(id)) { problems += "vocab '$word' দুবার আছে"; return@mapIndexedNotNull null }
            VocabWord(
                id = id, listId = listId, sortOrder = v.order ?: i, word = word, meaningBn = nfc(v.meaningBn),
                synonyms = v.synonyms.map(::nfc).filter { it.isNotEmpty() }, antonyms = v.antonyms.map(::nfc).filter { it.isNotEmpty() },
                sample = v.sample,
            )
        }
        return ParsedFile.Content(vocab = words, problems = problems)
    }

    fun parseVocabCsv(listId: String, text: String): ParsedFile {
        val rows = parseCsv(text.removePrefix("﻿"))
        if (rows.isEmpty()) return ParsedFile.Content()
        val header = rows.first().map { it.trim().lowercase() }
        val iWord = header.indexOf("word")
        val iMeaning = header.indexOfFirst { it == "meaning_bn" || it == "meaning" }
        if (iWord < 0 || iMeaning < 0) return ParsedFile.Unsupported("CSV হেডার লাগবে: word,meaning_bn,synonyms,antonyms")
        val iSyn = header.indexOf("synonyms")
        val iAnt = header.indexOf("antonyms")
        fun list(row: List<String>, i: Int) =
            if (i < 0 || i >= row.size) emptyList() else row[i].split(';', '|').map(::nfc).filter { it.isNotEmpty() }
        val items = rows.drop(1).filter { r -> r.any { it.isNotBlank() } }.map { r ->
            VocabJson(word = r.getOrElse(iWord) { "" }, meaningBn = r.getOrElse(iMeaning) { "" }, synonyms = list(r, iSyn), antonyms = list(r, iAnt))
        }
        return vocabFromJson(listId, items)
    }

    /** RFC-4180-ish CSV: commas, double quotes, "" escapes, CRLF/LF. */
    fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') { cell.append('"'); i++ } else inQuotes = false
                } else cell.append(ch)
            } else when (ch) {
                '"' -> inQuotes = true
                ',' -> { row.add(cell.toString()); cell.clear() }
                '\r' -> {}
                '\n' -> { row.add(cell.toString()); cell.clear(); rows.add(row); row = mutableListOf() }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) { row.add(cell.toString()); rows.add(row) }
        return rows
    }

    private val CONFIDENCE = setOf("high", "low")
}
