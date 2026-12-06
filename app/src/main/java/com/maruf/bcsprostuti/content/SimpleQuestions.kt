package com.maruf.bcsprostuti.content

import com.maruf.bcsprostuti.data.Question
import com.maruf.bcsprostuti.mistakes.Srs
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import java.security.MessageDigest
import java.text.Normalizer

/**
 * The user's own question files (পরীক্ষা → প্রশ্ন ইমপোর্ট, or Settings → ইমপোর্ট), pure. Accepts a bare array of MCQs or
 * `{"questions": [...]}` (also "mcqs" / "items" / "data") — no schema, no ids needed. Per question (field aliases):
 *  - question | q | text | stem
 *  - options | choices: ["…", …] or {"A": "…", "B": "…"} / {"ক": …} or [{"text": "…"}]
 *  - answer | correct | correct_answer | correctAnswer | ans: option text, a letter (A–E / a–e / ক–ঙ), "B) text", or a number
 *    (1 = first option); answer_index / correct_index = 0-based
 *  - exam | exam_name | source, + year | exam_year → `source` ("44th BCS" → "৪৪তম বিসিএস"; bcs parsed)
 *  - explanation | explain | solution | ব্যাখ্যা (optional), subject (optional, aliases + keyword guess), topic (optional)
 * Same question twice in a file → kept once with both exams in source. Answer not found → imported LOW (to fix in the app).
 */
object SimpleQuestions {
    data class Result(val questions: List<Question>, val problems: List<String>)

    private val Q_KEYS = listOf("question", "q", "text", "stem", "prompt", "প্রশ্ন")
    private val OPT_KEYS = listOf("options", "choices", "option", "opts", "অপশন")
    private val ANS_KEYS = listOf("answer", "correct", "correct_answer", "correctAnswer", "ans", "right", "উত্তর")
    private val IDX_KEYS = listOf("answer_index", "answerIndex", "correct_index", "correctIndex")
    private val EXP_KEYS = listOf("explanation", "explain", "solution", "ব্যাখ্যা", "note")
    private val EXAM_KEYS = listOf("exam", "exam_name", "examName", "exam_title", "source", "পরীক্ষা")
    private val YEAR_KEYS = listOf("year", "exam_year", "examYear", "সাল")
    private val LETTERS = listOf("aকA১1", "bখB২2", "cগC৩3", "dঘD৪4", "eঙE৫5")
    private val BN = "০১২৩৪৫৬৭৮৯"

    /** Does this array look like the user's MCQ list? */
    fun looksLike(arr: JsonArray?): Boolean {
        val first = arr?.firstOrNull() as? JsonObject ?: return false
        // the mistake bank's export has the same shape + myAnswer/wrongCount: that one stays a mistake import
        return Q_KEYS.any { it in first } && OPT_KEYS.any { it in first } && "myAnswer" !in first && "wrongCount" !in first
    }

    fun listIn(obj: JsonObject): JsonArray? =
        listOf("questions", "mcqs", "mcq", "items", "data").firstNotNullOfOrNull { k -> (obj[k] as? JsonArray)?.takeIf(::looksLike) }

    private fun str(e: JsonElement?): String = when (e) {
        null, JsonNull -> ""
        is JsonPrimitive -> e.content
        else -> e.toString()
    }.let { Normalizer.normalize(it, Normalizer.Form.NFC).trim() }

    private fun field(o: JsonObject, keys: List<String>): JsonElement? = keys.firstNotNullOfOrNull { k -> o[k]?.takeIf { it != JsonNull } }

    private fun options(e: JsonElement?): List<String> = when (e) {
        is JsonArray -> e.map { el -> if (el is JsonObject) str(field(el, listOf("text", "option", "label", "value"))) else str(el) }
        is JsonObject -> e.entries.sortedBy { it.key }.map { str(it.value) }
        else -> emptyList()
    }.map { it.replace(Regex("^\\s*(?:\\(?[A-Ea-eক-ঙ]\\)|[A-Ea-eক-ঙ][.):])\\s+"), "").trim() }.filter { it.isNotEmpty() }

    private fun letterIndex(s: String): Int? = LETTERS.indexOfFirst { s.length == 1 && s[0] in it }.takeIf { it >= 0 }

    /** The answer as one of [opts] exactly, or null. */
    fun resolveAnswer(raw: JsonElement?, idx: JsonElement?, opts: List<String>): String? {
        (idx as? JsonPrimitive)?.intOrNull?.let { return opts.getOrNull(it) }
        val p = raw as? JsonPrimitive ?: return null
        if (!p.isString) p.intOrNull?.let { return opts.getOrNull(if (it == 0) 0 else it - 1) }
        val s = str(p)
        if (s.isEmpty()) return null
        opts.firstOrNull { it == s }?.let { return it }
        letterIndex(s.trim('(', ')', '.', ' ', ':'))?.let { return opts.getOrNull(it) }
        // "B) text" / "(খ) text" / "c. text"
        Regex("^\\(?([A-Ea-eক-ঙ])[.):]\\s*(.+)$").find(s)?.let { m ->
            opts.firstOrNull { it.equals(m.groupValues[2].trim(), true) }?.let { return it }
            letterIndex(m.groupValues[1])?.let { return opts.getOrNull(it) }
        }
        fun loose(x: String) = x.lowercase().replace(Regex("[\\s.,;:!?'\"‘’“”()।-]+"), "")
        return opts.firstOrNull { loose(it) == loose(s) }
    }

    private fun bnDigits(s: String) = s.map { if (it in '0'..'9') BN[it - '0'] else it }.joinToString("")

    /** "44th BCS" / "৪৪ তম বিসিএস" → "৪৪তম বিসিএস"; year appended unless already there; digits Bangla (like all stored text). */
    fun source(exam: String, year: String): String {
        var e = exam.replace(Regex("(\\d+)\\s*(?:st|nd|rd|th)\\s*BCS", RegexOption.IGNORE_CASE)) { "${it.groupValues[1]}তম বিসিএস" }
            .replace(Regex("BCS\\s*(\\d+)", RegexOption.IGNORE_CASE)) { "${it.groupValues[1]}তম বিসিএস" }
            .replace(Regex("([০-৯0-9]+)\\s+তম"), "$1তম")
        val y = year.trim()
        if (y.isNotEmpty() && !bnDigits(e).contains(bnDigits(y))) e = "$e $y".trim()
        return bnDigits(e.trim())
    }

    fun bcsOf(source: String): Int? =
        Regex("([০-৯0-9]+)তম বিসিএস").find(source)?.groupValues?.get(1)?.map { c -> if (c in BN) '0' + BN.indexOf(c) else c }?.joinToString("")?.toIntOrNull()

    fun idFor(question: String): String {
        val md = MessageDigest.getInstance("SHA-1").digest(Srs.normKey(question).toByteArray())
        return "imp-" + md.take(6).joinToString("") { "%02x".format(it) }
    }

    fun parse(fileName: String, arr: JsonArray, subjectIdByName: Map<String, String>): Result {
        val problems = ArrayList<String>()
        val byKey = LinkedHashMap<String, Question>()
        arr.forEachIndexed { i, el ->
            val o = el as? JsonObject ?: run { problems += "#${i + 1}: অবজেক্ট নয়"; return@forEachIndexed }
            val question = str(field(o, Q_KEYS))
            val opts = options(field(o, OPT_KEYS))
            if (question.isEmpty() || opts.size < 2) { problems += "#${i + 1}: প্রশ্ন বা অন্তত ২টি অপশন নেই"; return@forEachIndexed }
            val answer = resolveAnswer(field(o, ANS_KEYS), field(o, IDX_KEYS), opts)
            var explanation = str(field(o, EXP_KEYS))
            val exam = str(field(o, EXAM_KEYS))
            val src = source(exam, str(field(o, YEAR_KEYS))).ifEmpty { "ইমপোর্ট: " + fileName.substringAfterLast('/').substringBeforeLast('.') }
            val rawSubject = str(o["subject"] ?: o["sub"] ?: o["বিষয়"])
            val subject = if (rawSubject.isNotEmpty()) QuestionSorter.subject(rawSubject, question, subjectIdByName)
                else QuestionSorter.guessSubject(question, opts, subjectIdByName)
            val topic = QuestionSorter.topic(str(o["topic"] ?: o["chapter"] ?: o["টপিক"]), subject, question, opts, subjectIdByName)
            if (answer == null) {
                problems += "#${i + 1}: উত্তর অপশনের সাথে মেলেনি — low হিসেবে নেওয়া হলো"
                explanation = "সন্দেহ: ফাইলের উত্তর (${str(field(o, ANS_KEYS))}) অপশনের সাথে মেলেনি — আপাতত প্রথম অপশন, অ্যাপে ঠিক করুন" +
                    if (explanation.isNotEmpty()) " — $explanation" else ""
            }
            val q = Question(
                id = str(o["id"]).ifEmpty { idFor(question) }, subject = subject, topic = topic, question = question, options = opts,
                answer = answer ?: opts[0], explanation = explanation, source = src, bcs = bcsOf(src),
                answerSource = str(o["answerSource"] ?: o["reference"]).ifEmpty { "নিজের ইমপোর্ট (${fileName.substringAfterLast('/')})" },
                confidence = if (answer == null) "low" else "high",
            )
            val key = Srs.normKey(question)
            val old = byKey[key]
            byKey[key] = if (old == null) q else mergeInto(old, q)
        }
        return Result(byKey.values.toList(), problems)
    }

    /** The same question again: keep [base]'s answer, add the other exam to source, keep the longer explanation. */
    fun mergeInto(base: Question, other: Question): Question {
        val parts = (base.source.split(" · ") + other.source.split(" · ")).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return base.copy(
            source = parts.joinToString(" · "), bcs = base.bcs ?: other.bcs,
            explanation = if (other.explanation.length > base.explanation.length && base.confidence == "high") other.explanation else base.explanation,
        )
    }
}
