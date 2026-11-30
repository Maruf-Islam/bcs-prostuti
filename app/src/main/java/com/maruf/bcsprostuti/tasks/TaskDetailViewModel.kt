package com.maruf.bcsprostuti.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.content.RoutineDay
import com.maruf.bcsprostuti.content.RoutineWeek
import com.maruf.bcsprostuti.content.SubjectDef
import com.maruf.bcsprostuti.content.TopicDef
import com.maruf.bcsprostuti.data.Chapter
import com.maruf.bcsprostuti.data.MemoItem
import com.maruf.bcsprostuti.data.TaskEntity
import com.maruf.bcsprostuti.data.VocabWord
import com.maruf.bcsprostuti.plan.TaskType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface TaskContent {
    data class Vocab(val words: List<VocabWord>, val sample: Boolean) : TaskContent
    data class Memo(val topic: TopicDef?, val items: List<MemoItem>, val notes: List<Chapter>) : TaskContent
    data class Topic(val kind: String, val topic: TopicDef?, val notes: List<Chapter>) : TaskContent
    data class BookChapter(val subject: SubjectDef?, val chapter: Chapter?) : TaskContent
    data class Routine(val name: String, val week: RoutineWeek, val day: RoutineDay, val slot: String) : TaskContent
    data class Quiz(val mode: String) : TaskContent
    data object None : TaskContent
}

class TaskDetailViewModel(private val c: AppContainer, private val taskId: Long) : ViewModel() {
    val task: StateFlow<TaskEntity?> = c.db.tasks().observe(taskId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val children: StateFlow<List<TaskEntity>> = c.db.tasks().observeChildren(taskId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _content = MutableStateFlow<TaskContent?>(null)
    val content: StateFlow<TaskContent?> = _content

    val today = MutableStateFlow<Long?>(null)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            today.value = c.plan.today()
            val t = c.db.tasks().get(taskId) ?: run { _content.value = TaskContent.None; return@launch }
            _content.value = load(t)
        }
    }

    private suspend fun load(t: TaskEntity): TaskContent {
        val cfg = c.config.config.value
        val db = c.db.content()
        return when (t.type) {
            TaskType.VOCAB -> {
                val byId = db.vocabWords(t.items).associateBy { it.id }
                val words = t.items.mapNotNull { byId[it] }
                TaskContent.Vocab(words, words.any { it.sample })
            }
            TaskType.MEMO -> {
                val byId = db.memoItems(t.items).associateBy { it.id }
                TaskContent.Memo(cfg.memoTopic(t.ref), t.items.mapNotNull { byId[it] }, db.chaptersForTopic("memo:${t.ref}"))
            }
            TaskType.GRAMMAR -> TaskContent.Topic("grammar", cfg.grammarTopic(t.ref), db.chaptersForTopic("grammar:${t.ref}"))
            TaskType.LITERATURE -> {
                val side = t.trackKey.removePrefix("lit:")
                TaskContent.Topic("lit:$side", cfg.period(side, t.ref), db.chaptersForTopic("lit:$side:${t.ref}"))
            }
            TaskType.CHAPTER -> TaskContent.BookChapter(
                cfg.subject(t.trackKey.removePrefix("subject:")),
                t.ref.takeIf { it.isNotBlank() }?.let { db.chapter(it) },
            )
            TaskType.ROUTINE -> {
                val plan = c.routines.get(c.settings.current().routineId)
                val slot = t.ref.substringBefore(':')
                val abs = t.ref.substringAfter(':').toIntOrNull()
                val wd = abs?.let { plan?.days?.getOrNull(it - 1) }
                if (plan != null && wd != null) TaskContent.Routine(plan.doc.name, wd.first, wd.second, slot) else TaskContent.None
            }
            TaskType.EXAM -> TaskContent.Quiz(com.maruf.bcsprostuti.exam.QuizMode.WEEKLY)
            TaskType.REVIEW -> TaskContent.Quiz(com.maruf.bcsprostuti.exam.QuizMode.REVIEW)
            else -> TaskContent.None
        }
    }

    fun toggle(id: Long, done: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            c.plan.setDone(id, done)
            c.afterTaskChange()
        }
    }

    fun split(parts: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val ch = (content.value as? TaskContent.BookChapter)?.chapter
            val pages = if (ch?.pageStart != null && ch.pageEnd != null && ch.pageEnd >= ch.pageStart) ch.pageStart..ch.pageEnd else null
            c.plan.split(taskId, parts, pages)
        }
    }
}
