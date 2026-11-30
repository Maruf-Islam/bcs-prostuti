package com.maruf.bcsprostuti.content

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * content/config.json — routine rules that should change without touching Kotlin:
 * subjects + marks, topic pools, grammar topics, literature periods, rotation order,
 * notification texts, feature list and default settings.
 */
@Serializable
data class AppConfig(
    val schema: String = "bcs-config/1",
    /** Raise when you change config.json; an imported config only wins if its version is >= the bundled one. */
    val version: Int = 1,
    val settings: JsonObject = JsonObject(emptyMap()),
    val subjects: List<SubjectDef> = emptyList(),
    /** Section 3b-E: one chapter per day. */
    val bangladeshSubject: String = "bangladesh",
    /** Section 3b-F, in rotation order. */
    val flexibleSubjects: List<String> = emptyList(),
    val memoTopics: List<TopicDef> = emptyList(),
    val grammarTopics: List<TopicDef> = emptyList(),
    val literature: LiteratureDef = LiteratureDef(),
    val features: List<FeatureDef> = emptyList(),
    val texts: Map<String, String> = emptyMap(),
    /** Exam bodies for grouping questions by where they appeared ("পেট্রোবাংলা", "বিসিআইসি" …), matched in `source`. */
    val examBodies: List<ExamBody> = emptyList(),
) {
    fun subject(id: String): SubjectDef? = subjects.firstOrNull { it.id == id }
    fun subjectByName(name: String): SubjectDef? = subjects.firstOrNull { it.name == name }

    /** Which exam body a question's `source` belongs to (first match wins), or null. */
    fun examBodyOf(source: String): ExamBody? = examBodies.firstOrNull { b -> b.match.any { source.contains(it, ignoreCase = true) } }
    fun memoTopic(id: String): TopicDef? = memoTopics.firstOrNull { it.id == id }
    fun grammarTopic(id: String): TopicDef? = grammarTopics.firstOrNull { it.id == id }
    fun period(side: String, id: String): TopicDef? =
        (if (side == "bn") literature.bangla else literature.english).firstOrNull { it.id == id }

    /** Fill a text template: text("morning", "total" to "১২") replaces {total}. */
    fun text(key: String, vararg args: Pair<String, String>): String {
        var t = texts[key] ?: DEFAULT_TEXTS[key] ?: key
        for ((k, v) in args) t = t.replace("{$k}", v)
        return com.maruf.bcsprostuti.core.Bn.show(t)
    }

    companion object {
        val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
        fun parse(text: String): AppConfig = json.decodeFromString(serializer(), text)

        val DEFAULT_TEXTS = mapOf(
            "morningTitle" to "আজকের টাস্ক: {total}টি",
            "morningBody" to "বকেয়া {overdue}টি। আবশ্যিক দিয়ে শুরু করুন।",
            "afternoonTitle" to "এখনও {left}টি বাকি",
            "afternoonBody" to "{names}",
            "eveningTitle" to "আবশ্যিক {left}টি বাকি",
            "eveningBody" to "{names}",
            "eveningAllMandatoryDone" to "আবশ্যিক শেষ! আরও {left}টি বাকি",
            "overdueTitle" to "{count}টি কাজ {days}+ দিন ধরে বকেয়া",
            "overdueBody" to "{names}",
        )
    }
}

@Serializable
data class SubjectDef(
    val id: String,
    /** Exact name used by the web mistake bank. */
    val name: String,
    val short: String = name,
    val marks: Int = 0,
    /** "language" | "bangladesh" | "flexible" */
    val kind: String = "flexible",
)

@Serializable
data class TopicDef(
    val id: String,
    val name: String,
    val subject: String = "",
    /** Where the notes are on the laptop (e.g. a PDF), shown until notes are ingested. */
    val book: String? = null,
)

@Serializable
data class LiteratureDef(
    val alternate: Boolean = true,
    val bangla: List<TopicDef> = emptyList(),
    val english: List<TopicDef> = emptyList(),
)

@Serializable
data class ExamBody(val id: String, val name: String, val match: List<String> = emptyList())

@Serializable
data class FeatureDef(
    val id: String,
    val name: String,
    val phase: Int = 0,
    /** false = not implemented yet; the switch is shown disabled. */
    val built: Boolean = false,
)
