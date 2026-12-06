package com.maruf.bcsprostuti.settings

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Every user-tunable setting. Defaults come from content/config.json -> "settings";
 * the user's in-app changes are stored as overrides (only the changed keys).
 * Adding a field here = add it to config.json, the Settings screen and CLAUDE.md.
 */
@Serializable
data class Knobs(
    val examDate: String? = null,
    val timezone: String = "Asia/Dhaka",
    val morningTime: String = "07:00",
    val afternoonNudge: Boolean = true,
    val afternoonTime: String = "15:00",
    val eveningTime: String = "21:00",
    val quietStart: String = "00:00",
    val quietEnd: String = "06:00",
    val vocabPerDay: Int = 5,
    val memoTopicsPerDay: Int = 3,
    val memoItemsPerTask: Int = 7,
    val examQuestions: Int = 10,
    /** 0 = all flexible subjects every day. */
    val subjectsPerDay: Int = 0,
    val splitPagesOver: Int = 15,
    val chunkPages: Int = 10,
    val backlogThreshold: Int = 10,
    val loadBalanceDays: Int = 3,
    val overdueRedDays: Int = 3,
    val weakScoreThreshold: Double = 0.6,
    /** "system" | "light" | "dark" */
    val theme: String = "system",
    /** Show numbers as 0-9 (true) or ০-৯ (false). */
    val latinDigits: Boolean = true,
    /** Active day-by-day routine (content/routine/<id>.json); "" = generic rotation (Section 3). */
    val routineId: String = "",
    /** "YYYY-MM-DD": the routine's Day 1. */
    val routineStart: String? = null,
    val weeklyExam: Boolean = true,
    /** ISO day of week (1 = Monday … 5 = Friday … 7 = Sunday). */
    val weeklyExamDay: Int = 5,
    val weeklyExamQuestions: Int = 25,
    val mistakeReviewPerDay: Int = 20,
    val features: Map<String, Boolean> = emptyMap(),
    /** "3-minute bedtime recall": a notification at [bedtimeTime] opening 10 cards from today's items / mistakes. */
    val bedtimeRecall: Boolean = true,
    val bedtimeTime: String = "22:30",
    /** Daily background content sync from the public updates repo (unmetered network only). */
    val autoSync: Boolean = true,
    /** Upload the notes and quotes I add to the community library so everyone gets them. */
    val shareMine: Boolean = true,
) {
    fun routineStartDay(): Long? = routineStart?.let { runCatching { LocalDate.parse(it).toEpochDay() }.getOrNull() }
    fun zone(): ZoneId = runCatching { ZoneId.of(timezone) }.getOrDefault(ZoneId.of("Asia/Dhaka"))
    fun exam(): LocalDate? = examDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    fun feature(id: String): Boolean = features[id] == true

    val morning: LocalTime get() = time(morningTime, LocalTime.of(7, 0))
    val afternoon: LocalTime get() = time(afternoonTime, LocalTime.of(15, 0))
    val evening: LocalTime get() = time(eveningTime, LocalTime.of(21, 0))
    val bedtime: LocalTime get() = time(bedtimeTime, LocalTime.of(22, 30))

    /** Clamp values into sane ranges so a typo in config.json can't break the planner. */
    fun sanitized(): Knobs = copy(
        vocabPerDay = vocabPerDay.coerceIn(0, 30),
        memoTopicsPerDay = memoTopicsPerDay.coerceIn(0, 13),
        memoItemsPerTask = memoItemsPerTask.coerceIn(5, 10),
        examQuestions = examQuestions.coerceIn(5, 50),
        subjectsPerDay = subjectsPerDay.coerceIn(0, 20),
        splitPagesOver = splitPagesOver.coerceIn(5, 200),
        chunkPages = chunkPages.coerceIn(3, 100),
        backlogThreshold = backlogThreshold.coerceIn(3, 50),
        loadBalanceDays = loadBalanceDays.coerceIn(2, 14),
        overdueRedDays = overdueRedDays.coerceIn(2, 14),
        weeklyExamDay = weeklyExamDay.coerceIn(1, 7),
        weeklyExamQuestions = weeklyExamQuestions.coerceIn(5, 100),
        mistakeReviewPerDay = mistakeReviewPerDay.coerceIn(0, 100),
    )

    companion object {
        fun time(s: String, fallback: LocalTime): LocalTime = runCatching { LocalTime.parse(s) }.getOrDefault(fallback)
        fun fmt(t: LocalTime): String = "%02d:%02d".format(java.util.Locale.ROOT, t.hour, t.minute)
    }
}

object KnobsResolver {
    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
        explicitNulls = true
    }

    /** defaults (config.json) + overrides (user), merging the nested "features" object. */
    fun resolve(defaults: JsonObject, overrides: JsonObject): Knobs {
        val merged = merge(defaults, overrides)
        return runCatching { json.decodeFromJsonElement(Knobs.serializer(), merged) }
            .recoverCatching { json.decodeFromJsonElement(Knobs.serializer(), defaults) }
            .getOrDefault(Knobs())
            .sanitized()
    }

    fun merge(a: JsonObject, b: JsonObject): JsonObject {
        val out = LinkedHashMap<String, JsonElement>(a)
        for ((k, v) in b) {
            val prev = out[k]
            out[k] = if (prev is JsonObject && v is JsonObject) JsonObject(prev + v) else v
        }
        return JsonObject(out)
    }

    /** Keys of [updated] that differ from [base] — this is what gets stored as overrides. */
    fun diff(base: Knobs, updated: Knobs): JsonObject {
        val a = json.encodeToJsonElement(Knobs.serializer(), base).jsonObject
        val b = json.encodeToJsonElement(Knobs.serializer(), updated).jsonObject
        return JsonObject(b.filter { (k, v) -> a[k] != v })
    }
}
