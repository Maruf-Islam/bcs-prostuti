package com.maruf.bcsprostuti.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/*
 * Room entities. Exact schemas are documented in CLAUDE.md — keep both in sync.
 *
 * Two kinds of tables:
 *  - CONTENT tables (subject, chapter, memo_item, vocab_word, question) are upserted from
 *    the JSON files in content/ and may be overwritten at any time. Never store user progress in them.
 *  - PROGRESS tables (everything else) hold the user's data and are only changed by the app.
 */

// ---------------- Content ----------------

@Serializable
@Entity(tableName = "subject")
data class Subject(
    @PrimaryKey val id: String,
    /** Exact name, shared with the web mistake bank (e.g. "বাংলাদেশ বিষয়াবলি"). */
    val name: String,
    val shortName: String,
    val marks: Int,
    val sortOrder: Int,
    /** "language" | "bangladesh" | "flexible" */
    val kind: String,
)

@Serializable
@Entity(tableName = "chapter", indices = [Index("subjectId"), Index("topicId")])
data class Chapter(
    @PrimaryKey val id: String,
    val subjectId: String,
    val sortOrder: Int,
    val title: String,
    /** Markdown notes. */
    val notes: String = "",
    val sourceBook: String? = null,
    val pageStart: Int? = null,
    val pageEnd: Int? = null,
    /**
     * Null for a normal book chapter (used by the subject rotation).
     * Set for topic notes: "grammar:<topicId>", "lit:bn:<periodId>", "lit:en:<periodId>", "memo:<topicId>".
     */
    val topicId: String? = null,
)

@Serializable
@Entity(tableName = "memo_item", indices = [Index("topicId")])
data class MemoItem(
    @PrimaryKey val id: String,
    val topicId: String,
    val sortOrder: Int,
    val item: String,
    val answer: String,
    /** e.g. সন্ধিবিচ্ছেদ / সমাসের নাম. */
    val extra: String? = null,
    val sourcePage: String? = null,
    val confidence: String = "high",
    /** Sample seed item; ignored by the planner once real items exist for the topic. */
    val sample: Boolean = false,
)

@Serializable
@Entity(tableName = "vocab_word", indices = [Index("listId")])
data class VocabWord(
    @PrimaryKey val id: String,
    /** File name the word came from (without extension). Words are taken in (listId, sortOrder) order. */
    val listId: String,
    val sortOrder: Int,
    val word: String,
    val meaningBn: String,
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList(),
    val sample: Boolean = false,
    /** English definition, example sentence, pronunciation and book (Word Smart, DB v2). */
    @ColumnInfo(defaultValue = "") val definition: String = "",
    @ColumnInfo(defaultValue = "") val example: String = "",
    @ColumnInfo(defaultValue = "") val pronunciation: String = "",
    @ColumnInfo(defaultValue = "") val source: String = "",
    /** DB v3 (Word Smart hub): part of speech ("v", "n", "adj"), Word Smart notes, example sentences, dictionary lines. */
    @ColumnInfo(defaultValue = "") val pos: String = "",
    @ColumnInfo(defaultValue = "[]") val notes: List<String> = emptyList(),
    @ColumnInfo(defaultValue = "[]") val examples: List<String> = emptyList(),
    @ColumnInfo(defaultValue = "[]") val detail: List<String> = emptyList(),
)

/**
 * Something the user memorized and typed in (weekly routine, DB v2): a preposition, a one-word substitution or a Bangla
 * বিরচন item. [kind] = see weekly.EntryKind; [term] → [answer] (e.g. "সৌম্য" → "উগ্র"); [weekStart] = Saturday of the week.
 * User data (backed up); the Thursday revision and the weekly memorizing exam are built from it.
 */
@Serializable
@Entity(tableName = "entry", indices = [Index("weekStart"), Index("kind")])
data class EntryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val term: String,
    val answer: String,
    val note: String = "",
    val day: Long,
    val weekStart: Long,
    val taskId: Long? = null,
    val createdAt: Long,
)

@Serializable
@Entity(tableName = "question", indices = [Index("subject"), Index("topic"), Index("chapterId")])
data class Question(
    @PrimaryKey val id: String,
    /** Exact subject name (mistake-bank compatible). */
    val subject: String,
    val topic: String,
    val chapterId: String? = null,
    val question: String,
    val options: List<String>,
    /** Exact text of the correct option. */
    val answer: String,
    val explanation: String = "",
    val source: String = "",
    val bcs: Int? = null,
    val answerSource: String = "",
    val confidence: String = "high",
)

// ---------------- Progress ----------------

@Serializable
@Entity(tableName = "day_plan")
data class DayPlan(
    /** LocalDate.toEpochDay() in the configured time zone (Asia/Dhaka). */
    @PrimaryKey val day: Long,
    val generatedAt: Long,
    val catchUp: Boolean = false,
    /** Snapshot written at rollover; until then the numbers are computed live. */
    val finalized: Boolean = false,
    val total: Int = 0,
    val done: Int = 0,
    val mandatoryTotal: Int = 0,
    val mandatoryDone: Int = 0,
    val complete: Boolean = false,
)

object TaskStatus {
    const val OPEN = "OPEN"
    const val DONE = "DONE"
    /** Retired when the planner mode changed (e.g. rotation → routine); hidden everywhere. */
    const val ARCHIVED = "ARCHIVED"
}

@Serializable
@Entity(
    tableName = "task",
    indices = [Index("createdDay"), Index("status"), Index("parentId"), Index("trackKey")],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Non-null for a sub-task. */
    val parentId: Long? = null,
    /** See plan.TaskType. */
    val type: String,
    /** Rotation slot this task occupies: "vocab", "memo:<topic>", "grammar", "lit:bn", "subject:<id>"… */
    val trackKey: String,
    /** Main reference: chapter id / topic id / period id. */
    val ref: String = "",
    /** Item ids (vocab words, memo items). */
    val items: List<String> = emptyList(),
    val title: String,
    val subtitle: String = "",
    val mandatory: Boolean,
    val status: String = TaskStatus.OPEN,
    /** The day the task was created (= "createdDate"). Age = today - createdDay. */
    val createdDay: Long,
    val doneDay: Long? = null,
    val doneAt: Long? = null,
    /** How many days the task has been carried over; refreshed at every rollover. */
    val carriedDays: Int = 0,
    /** Close-out answer: show at the very top on this day. */
    val pinnedDay: Long? = null,
    /** Track cursor this task represents; the cursor moves past it only when it is ticked. */
    val cursorValue: Int? = null,
    val sortOrder: Int = 0,
)

@Serializable
@Entity(tableName = "track_state")
data class TrackState(
    @PrimaryKey val trackKey: String,
    val cursor: Int = 0,
    val lastAssignedDay: Long? = null,
    val cycle: Int = 0,
)

@Serializable
@Entity(tableName = "vocab_progress")
data class VocabProgress(
    @PrimaryKey val wordId: String,
    val shownCount: Int = 0,
    val missCount: Int = 0,
    val lastShownDay: Long? = null,
)

@Serializable
@Entity(tableName = "exam_attempt", indices = [Index("kind"), Index("refId")])
data class ExamAttempt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** "memo" | "grammar" | "literature" | "chapter" | "mock" | "random" */
    val kind: String,
    val refId: String = "",
    val subject: String = "",
    val topic: String = "",
    val startedAt: Long,
    val finishedAt: Long? = null,
    val total: Int = 0,
    val correct: Int = 0,
    val wrong: Int = 0,
    val skipped: Int = 0,
    val score: Double = 0.0,
    val answersJson: String = "[]",
)

/** Same fields as the web mistake bank (plus normKey for duplicate merging). */
@Serializable
@Entity(tableName = "mistake", indices = [Index("normKey")])
data class MistakeItem(
    @PrimaryKey val id: String,
    val subject: String,
    val topic: String = "",
    val question: String,
    val options: List<String> = emptyList(),
    val answer: String,
    val myAnswer: String = "",
    val explanation: String = "",
    val source: String = "",
    val answerSource: String = "",
    val addedAt: String = "",
    val streak: Int = 0,
    val reviews: Int = 0,
    val wrongCount: Int = 1,
    val lastReviewed: String? = null,
    val normKey: String = "",
)

@Serializable
@Entity(tableName = "kv")
data class KvEntry(
    @PrimaryKey val key: String,
    val value: String,
)
