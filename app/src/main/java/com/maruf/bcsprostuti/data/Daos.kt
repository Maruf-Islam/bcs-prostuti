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

@Dao
interface ContentDao {
    @Upsert suspend fun upsertSubjects(items: List<Subject>)
    @Upsert suspend fun upsertChapters(items: List<Chapter>)
    @Upsert suspend fun upsertMemo(items: List<MemoItem>)
    @Upsert suspend fun upsertVocab(items: List<VocabWord>)
    @Upsert suspend fun upsertQuestions(items: List<Question>)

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
    @Query("SELECT * FROM task WHERE id = :id") fun observe(id: Long): Flow<TaskEntity?>

    @Query("SELECT * FROM task WHERE parentId = :parentId ORDER BY sortOrder, id")
    suspend fun children(parentId: Long): List<TaskEntity>

    @Query("SELECT * FROM task WHERE parentId = :parentId ORDER BY sortOrder, id")
    fun observeChildren(parentId: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task WHERE parentId IS NULL AND status = 'OPEN'")
    suspend fun openParents(): List<TaskEntity>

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
    @Query("SELECT * FROM kv") suspend fun all(): List<KvEntry>
    @Query("DELETE FROM kv") suspend fun clear()
}

@Dao
interface VocabProgressDao {
    @Query("SELECT * FROM vocab_progress") suspend fun all(): List<VocabProgress>
    @Upsert suspend fun upsertAll(items: List<VocabProgress>)
    @Query("DELETE FROM vocab_progress") suspend fun clear()
}

@Dao
interface ExamDao {
    @Insert suspend fun insert(attempt: ExamAttempt): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(items: List<ExamAttempt>)
    @Query("SELECT * FROM exam_attempt ORDER BY startedAt DESC") suspend fun all(): List<ExamAttempt>
    @Query("DELETE FROM exam_attempt") suspend fun clear()
}

@Dao
interface MistakeDao {
    @Upsert suspend fun upsertAll(items: List<MistakeItem>)
    @Query("SELECT * FROM mistake") suspend fun all(): List<MistakeItem>
    @Query("DELETE FROM mistake") suspend fun clear()
}
