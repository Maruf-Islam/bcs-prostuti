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
    /** Public GitHub repo ("owner/name") with manifest.json + APK releases for over-the-air updates (sync/). */
    val updateRepo: String = "",
    /** Community library (notes + quotes everyone adds): a free Supabase project — see scripts/community/supabase.sql. */
    val community: CommunityDef = CommunityDef(),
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
            "morningTitle" to "Today's tasks: {total} ({overdue} overdue)",
            "morningBody" to "Start with the must-dos. Small steps still add up by tonight.",
            "afternoonTitle" to "{left} still left",
            "afternoonBody" to "{names}",
            "eveningTitle" to "{left} must-do tasks left",
            "eveningBody" to "{names}",
            "eveningAllMandatoryDone" to "Must-dos done! {left} more left",
            "overdueTitle" to "{count} tasks overdue for {days}+ days",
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
    /** English display name (UI only — `name` stays the stored/matching key). */
    val nameEn: String = "",
) {
    val label: String get() = nameEn.ifBlank { name }
}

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
data class ExamBody(val id: String, val name: String, val match: List<String> = emptyList(), val nameEn: String = "") {
    val label: String get() = nameEn.ifBlank { name }
}

@Serializable
data class FeatureDef(
    val id: String,
    val name: String,
    val phase: Int = 0,
    /** false = not implemented yet; hidden in Settings. */
    val built: Boolean = false,
    val nameEn: String = "",
)

/**
 * English display names for subjects (UI only). Questions, mistakes and content keep the exact Bangla subject `name`
 * (DB rows, JSON, dedupe and mistake imports depend on it); screens show [en] of it. Filled by ConfigRepository.
 */
object SubjectNames {
    val DEFAULTS = mapOf(
        "বাংলা ভাষা ও সাহিত্য" to "Bangla Language & Literature",
        "English Language & Literature" to "English Language & Literature",
        "বাংলাদেশ বিষয়াবলি" to "Bangladesh Affairs",
        "আন্তর্জাতিক বিষয়াবলি" to "International Affairs",
        "ভূগোল, পরিবেশ ও দুর্যোগ ব্যবস্থাপনা" to "Geography, Environment & Disaster Management",
        "সাধারণ বিজ্ঞান" to "General Science",
        "কম্পিউটার ও তথ্যপ্রযুক্তি" to "Computer & ICT",
        "গাণিতিক যুক্তি" to "Mathematical Reasoning",
        "মানসিক দক্ষতা" to "Mental Ability",
        "নৈতিকতা, মূল্যবোধ ও সুশাসন" to "Ethics, Values & Good Governance",
        "বিবিধ (ইমপোর্ট)" to "Miscellaneous (imported)",
    )

    @Volatile
    private var map: Map<String, String> = DEFAULTS

    fun set(cfg: AppConfig) {
        map = DEFAULTS + cfg.subjects.filter { it.nameEn.isNotBlank() }.associate { it.name to it.nameEn } +
            cfg.subjects.filter { it.nameEn.isNotBlank() }.associate { it.id to it.nameEn }
    }

    /** English name for a stored subject name (or id); unknown names are returned unchanged. */
    fun en(name: String): String = map[name] ?: name

}

/** Supabase project URL ("https://xxxx.supabase.co") + its public (anon / publishable) key; empty = feature off. */
@Serializable
data class CommunityDef(val url: String = "", val key: String = "")
