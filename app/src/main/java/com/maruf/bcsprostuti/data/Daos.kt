package com.maruf.bcsprostuti.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class MemoIndexRow(val id: String, val topicId: String, val sample: Boolean)
data class VocabIndexRow(val id: String, val word: String, val sample: Boolean)
data class CountRow(val key: String, val n: Int)
data class IdText(val id: String, val key: String)
data class QuestionMeta(val id: String, val subject: String, val topic: String, val source: String, val bcs: Int?, val confidence: String)

@Dao
interface ContentDao {
    @Upsert suspend fun upsertSubjects(items: List<Subject>)
    @Upsert suspend fun upsertChapters(items: List<Chapter>)
    @Upsert suspend fun upsertMemo(items: List<MemoItem>)
    @Upsert suspend fun upsertVocab(items: List<VocabWord>)
    @Upsert suspend fun upsertQuestions(items: List<Question>)
    @Query("DELETE FROM question WHERE id IN (:ids)") suspend fun deleteQuestions(ids: List<String>)

    @Query("SELECT * FROM subject ORDER BY sortOrder") suspend fun subjects(): List<Subject>
    @Query("SELECT * FROM subject ORDER BY sortOrder") fun observeSubjects(): Flow<List<Subject>>

    @Query("SELECT * FROM chapter WHERE topicId IS NULL ORDER BY subjectId, sortOrder")
    suspend fun bookChapters(): List<Chapter>

    @Query("SELECT * FROM chapter WHERE topicId IS NULL ORDER BY subjectId, sortOrder")
    fun observeBookChapters(): Flow<List<Chapter>>

    @Query("SELECT * FROM chapter WHERE id = :id") suspend fun chapter(id: String): Chapter?

    @Query("SELECT * FROM chapter WHERE topicId = :topicId ORDER BY sortOrder")
    suspend fun chaptersForTopic(topicId: String): List<Chapter>

    @Query("SELECT id, topicId, sample FROM memo_item ORDER BY topicId, sortOrder")
    suspend fun memoIndex(): List<MemoIndexRow>

    @Query("SELECT * FROM memo_item WHERE id IN (:ids)") suspend fun memoItems(ids: List<String>): List<MemoItem>

    @Query("SELECT id, word, sample FROM vocab_word ORDER BY listId, sortOrder")
    suspend fun vocabIndex(): List<VocabIndexRow>

    @Query("SELECT * FROM vocab_word WHERE id IN (:ids)") suspend fun vocabWords(ids: List<String>): List<VocabWord>

    // ---- weekly-stack routine ----
    @Query("SELECT id, word, sample FROM vocab_word WHERE listId = :listId ORDER BY sortOrder")
    suspend fun vocabList(listId: String): List<VocabIndexRow>

    @Query("SELECT * FROM vocab_word WHERE listId = :listId ORDER BY sortOrder") suspend fun vocabListFull(listId: String): List<VocabWord>

    @Query("SELECT id FROM vocab_word WHERE listId = :listId") suspend fun vocabIdsOfList(listId: String): List<String>

    @Query("DELETE FROM vocab_word WHERE id IN (:ids)") suspend fun deleteVocab(ids: List<String>)

    @Query("SELECT * FROM memo_item WHERE topicId = :topicId AND sample = 0 ORDER BY sortOrder")
    suspend fun memoForTopic(topicId: String): List<MemoItem>

    @Query("SELECT * FROM chapter WHERE topicId LIKE 'toc:%' ORDER BY topicId, sortOrder") suspend fun tocChapters(): List<Chapter>

    @Query("SELECT * FROM question WHERE subject IN (:subjects) AND options != '[]' AND confidence = 'high'")
    suspend fun mcqForSubjects(subjects: List<String>): List<Question>

    @Query("SELECT * FROM question WHERE options != '[]' AND confidence = 'high'") suspend fun allMcq(): List<Question>

    @Query("SELECT id, subject, topic, source, bcs, confidence FROM question") suspend fun questionMeta(): List<QuestionMeta>

    @Query("SELECT * FROM question WHERE id IN (:ids)") suspend fun questionsByIds(ids: List<String>): List<Question>

    /** Questions the user imported from their own JSON files (SimpleQuestions ids). */
    @Query("SELECT * FROM question WHERE id LIKE 'imp-%'") suspend fun importedQuestions(): List<Question>

    /** Bank search: the term anywhere in question / options / explanation (LIKE; case-insensitive for Latin). */
    @Query(
        "SELECT * FROM question WHERE question LIKE '%' || :q || '%' OR options LIKE '%' || :q || '%' " +
            "OR explanation LIKE '%' || :q || '%' ORDER BY (question LIKE '%' || :q || '%') DESC, id LIMIT :limit",
    )
    suspend fun searchQuestions(q: String, limit: Int = 200): List<Question>

    /** Graduation dedupe: question texts of one subject ('' = all). */
    @Query("SELECT id, question AS `key` FROM question WHERE :subject = '' OR subject = :subject") suspend fun questionTexts(subject: String): List<IdText>

    /** The user's verified answer for a doubtful question (bank/Corrections). */
    @Query("UPDATE question SET answer = :answer, confidence = 'high' WHERE id = :id")
    suspend fun correctAnswer(id: String, answer: String)

    @Query("SELECT subject AS `key`, COUNT(*) AS n FROM question GROUP BY subject")
    fun observeQuestionCounts(): Flow<List<CountRow>>

    @Query(
        """
        SELECT 'chapter' AS `key`, COUNT(*) AS n FROM chapter
        UNION ALL SELECT 'memo', COUNT(*) FROM memo_item WHERE sample = 0
        UNION ALL SELECT 'memoSample', COUNT(*) FROM memo_item WHERE sample = 1
        UNION ALL SELECT 'vocab', COUNT(*) FROM vocab_word WHERE sample = 0
        UNION ALL SELECT 'vocabSample', COUNT(*) FROM vocab_word WHERE sample = 1
        UNION ALL SELECT 'question', COUNT(*) FROM question
        UNION ALL SELECT 'mistake', COUNT(*) FROM mistake
        """
    )
    fun observeCounts(): Flow<List<CountRow>>

    // Backup / restore
    @Query("SELECT * FROM subject") suspend fun allSubjects(): List<Subject>
    @Query("SELECT * FROM chapter") suspend fun allChapters(): List<Chapter>
    @Query("SELECT * FROM memo_item") suspend fun allMemo(): List<MemoItem>
    @Query("SELECT * FROM vocab_word") suspend fun allVocab(): List<VocabWord>
    @Query("SELECT * FROM question") suspend fun allQuestions(): List<Question>
    @Query("DELETE FROM subject") suspend fun clearSubjects()
    @Query("DELETE FROM chapter") suspend fun clearChapters()
    @Query("DELETE FROM memo_item") suspend fun clearMemo()
    @Query("DELETE FROM vocab_word") suspend fun clearVocab()
    @Query("DELETE FROM question") suspend fun clearQuestions()
}

/** A parent task is "on day D's list" if it existed by D and was not finished before D. */
private const val DAY_PARENTS =
    "parentId IS NULL AND createdDay <= :day AND (status = 'OPEN' OR doneDay >= :day)"

@Dao
interface TaskDao {
    @Insert suspend fun insert(task: TaskEntity): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(tasks: List<TaskEntity>)
    @Update suspend fun update(task: TaskEntity)

    @Query("SELECT * FROM task WHERE id = :id") suspend fun get(id: Long): TaskEntity?
    /** Parents on day D's list (same rule as observeDay), once. */
    @Query("SELECT * FROM task WHERE parentId IS NULL AND createdDay <= :day AND (status = 'OPEN' OR doneDay >= :day) ORDER BY sortOrder, id")
    suspend fun dayList(day: Long): List<TaskEntity>
    @Query("SELECT * FROM task WHERE id = :id") fun observe(id: Long): Flow<TaskEntity?>

    @Query("SELECT * FROM task WHERE parentId = :parentId ORDER BY sortOrder, id")
    suspend fun children(parentId: Long): List<TaskEntity>

    @Query("SELECT * FROM task WHERE parentId = :parentId ORDER BY sortOrder, id")
    fun observeChildren(parentId: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task WHERE parentId IS NULL AND status = 'OPEN'")
    suspend fun openParents(): List<TaskEntity>

    /** Retire open tasks of a planner mode that is no longer active (they disappear from the list). */
    @Query("UPDATE task SET status = 'ARCHIVED' WHERE status = 'OPEN' AND type IN (:types)")
    suspend fun archiveOpen(types: List<String>)

    /** Expire earlier days' open tasks of [type] so non-stacking optional tasks (e.g. mistake review) never carry over. */
    @Query("UPDATE task SET status = 'ARCHIVED' WHERE status = 'OPEN' AND type = :type AND createdDay < :today")
    suspend fun archiveOpenBefore(type: String, today: Long)

    @Query("SELECT * FROM task WHERE parentId IS NULL AND type = :type AND createdDay BETWEEN :from AND :to")
    suspend fun parentsOfTypeBetween(type: String, from: Long, to: Long): List<TaskEntity>

    @Query("SELECT * FROM task WHERE parentId IS NULL AND status = 'OPEN' AND trackKey = :trackKey LIMIT 1")
    suspend fun openForTrack(trackKey: String): TaskEntity?

    /** Parents on [day]'s list plus all their sub-tasks. */
    @Query("SELECT * FROM task WHERE ($DAY_PARENTS) OR parentId IN (SELECT id FROM task WHERE $DAY_PARENTS)")
    fun observeDay(day: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task WHERE $DAY_PARENTS") suspend fun parentsOnDay(day: Long): List<TaskEntity>

    @Query("UPDATE task SET carriedDays = :today - createdDay WHERE status = 'OPEN' AND createdDay < :today")
    suspend fun refreshCarried(today: Long)

    @Query("UPDATE task SET pinnedDay = NULL WHERE pinnedDay = :day") suspend fun clearPins(day: Long)

    @Query("DELETE FROM task WHERE id IN (:ids) OR parentId IN (:ids)") suspend fun deleteWithChildren(ids: List<Long>)

    @Query("SELECT COUNT(*) FROM task WHERE parentId IS NULL AND type = 'CHAPTER' AND trackKey = :trackKey AND status = 'DONE'")
    suspend fun doneChapterCount(trackKey: String): Int

    @Query("SELECT * FROM task") suspend fun all(): List<TaskEntity>
    @Query("DELETE FROM task") suspend fun clear()
}

@Dao
interface DayPlanDao {
    @Upsert suspend fun upsert(plan: DayPlan)
    @Upsert suspend fun upsertAll(plans: List<DayPlan>)
    @Query("SELECT * FROM day_plan WHERE day = :day") suspend fun get(day: Long): DayPlan?
    @Query("SELECT * FROM day_plan WHERE day = :day") fun observe(day: Long): Flow<DayPlan?>
    @Query("SELECT * FROM day_plan WHERE finalized = 0 AND day < :day") suspend fun unfinalizedBefore(day: Long): List<DayPlan>
    @Query("SELECT * FROM day_plan ORDER BY day") fun observeAll(): Flow<List<DayPlan>>
    @Query("SELECT * FROM day_plan ORDER BY day") suspend fun all(): List<DayPlan>
    @Query("SELECT MIN(day) FROM day_plan") suspend fun firstDay(): Long?
    @Query("DELETE FROM day_plan") suspend fun clear()
    @Query("DELETE FROM day_plan WHERE day = :day") suspend fun delete(day: Long)
}

@Dao
interface TrackDao {
    @Query("SELECT * FROM track_state") suspend fun all(): List<TrackState>
    @Query("SELECT * FROM track_state") fun observeAll(): Flow<List<TrackState>>
    @Query("SELECT * FROM track_state WHERE trackKey = :key") suspend fun get(key: String): TrackState?
    @Upsert suspend fun upsert(state: TrackState)
    @Upsert suspend fun upsertAll(states: List<TrackState>)
    @Query("DELETE FROM track_state") suspend fun clear()
}

@Dao
interface KvDao {
    @Query("SELECT * FROM kv WHERE `key` = :key") suspend fun get(key: String): KvEntry?
    @Query("SELECT * FROM kv WHERE `key` = :key") fun observe(key: String): Flow<KvEntry?>
    @Upsert suspend fun put(entry: KvEntry)
    @Upsert suspend fun putAll(entries: List<KvEntry>)
    @Query("DELETE FROM kv WHERE `key` = :key") suspend fun remove(key: String)
    @Query("DELETE FROM kv WHERE `key` LIKE :prefix || '%'") suspend fun removePrefix(prefix: String)
    @Query("SELECT * FROM kv") suspend fun all(): List<KvEntry>
    @Query("DELETE FROM kv") suspend fun clear()
}

@Dao
interface VocabProgressDao {
    @Query("SELECT * FROM vocab_progress") suspend fun all(): List<VocabProgress>
    @Upsert suspend fun upsertAll(items: List<VocabProgress>)
    @Query("DELETE FROM vocab_progress") suspend fun clear()
    @Query("DELETE FROM vocab_progress WHERE wordId IN (:ids)") suspend fun delete(ids: List<String>)
}

@Dao
interface ExamDao {
    @Insert suspend fun insert(attempt: ExamAttempt): Long
    @Query("SELECT * FROM exam_attempt WHERE finishedAt IS NOT NULL ORDER BY startedAt") fun observeFinished(): Flow<List<ExamAttempt>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(items: List<ExamAttempt>)
    @Query("SELECT * FROM exam_attempt ORDER BY startedAt DESC") suspend fun all(): List<ExamAttempt>
    @Query("DELETE FROM exam_attempt") suspend fun clear()
}

@Dao
interface MistakeDao {
    @Upsert suspend fun upsertAll(items: List<MistakeItem>)
    @Upsert suspend fun upsert(item: MistakeItem)
    @Query("SELECT * FROM mistake") suspend fun all(): List<MistakeItem>
    @Query("SELECT * FROM mistake ORDER BY addedAt DESC") fun observeAll(): Flow<List<MistakeItem>>
    @Query("SELECT * FROM mistake WHERE id = :id") suspend fun get(id: String): MistakeItem?
    @Query("SELECT * FROM mistake WHERE normKey IN (:keys)") suspend fun byNormKeys(keys: List<String>): List<MistakeItem>
    @Query("DELETE FROM mistake WHERE id = :id") suspend fun delete(id: String)
    @Query("SELECT * FROM mistake WHERE streak >= :streak") suspend fun withStreakAtLeast(streak: Int): List<MistakeItem>
    @Query("DELETE FROM mistake") suspend fun clear()
}

@Dao
interface EntryDao {
    @Insert suspend fun insert(e: EntryItem): Long
    @Update suspend fun update(e: EntryItem)
    @Query("DELETE FROM entry WHERE id = :id") suspend fun delete(id: Long)
    @Query("SELECT * FROM entry WHERE id = :id") suspend fun get(id: Long): EntryItem?
    @Query("SELECT * FROM entry WHERE weekStart = :weekStart ORDER BY day, id") suspend fun week(weekStart: Long): List<EntryItem>
    @Query("SELECT * FROM entry WHERE weekStart = :weekStart ORDER BY day, id") fun observeWeek(weekStart: Long): Flow<List<EntryItem>>
    @Query("SELECT * FROM entry WHERE taskId = :taskId ORDER BY id") fun observeTask(taskId: Long): Flow<List<EntryItem>>
    @Query("SELECT * FROM entry WHERE taskId = :taskId ORDER BY id") suspend fun forTask(taskId: Long): List<EntryItem>
    @Query("SELECT * FROM entry WHERE kind = :kind ORDER BY day, id") suspend fun ofKind(kind: String): List<EntryItem>
    @Query("SELECT * FROM entry ORDER BY day, id") suspend fun all(): List<EntryItem>
    @Query("SELECT * FROM entry ORDER BY day DESC, id DESC") fun observeAll(): Flow<List<EntryItem>>
    @Query("SELECT kind AS `key`, COUNT(*) AS n FROM entry GROUP BY kind") fun observeCounts(): Flow<List<CountRow>>
    @Upsert suspend fun upsertAll(items: List<EntryItem>)
    @Query("DELETE FROM entry") suspend fun clear()
}
