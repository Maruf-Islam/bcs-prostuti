package com.maruf.bcsprostuti.exam

import androidx.room.withTransaction
import com.maruf.bcsprostuti.content.ConfigRepository
import com.maruf.bcsprostuti.content.RoutineRepository
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.core.DayClock
import com.maruf.bcsprostuti.data.AppDatabase
import com.maruf.bcsprostuti.data.ExamAttempt
import com.maruf.bcsprostuti.data.MistakeItem
import com.maruf.bcsprostuti.mistakes.Srs
import com.maruf.bcsprostuti.plan.PlanRepository
import com.maruf.bcsprostuti.plan.TaskType
import com.maruf.bcsprostuti.settings.SettingsRepository
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import kotlin.random.Random

/** Builds quizzes (weekly exam, mistake review, practice) and records their results. */
class ExamRepository(
    private val db: AppDatabase,
    private val configRepo: ConfigRepository,
    private val settings: SettingsRepository,
    private val clock: DayClock,
    private val plan: PlanRepository,
    private val routines: RoutineRepository,
    private val weekly: com.maruf.bcsprostuti.weekly.WeeklyRepository? = null,
    private val index: com.maruf.bcsprostuti.bank.QuestionIndex? = null,
    private val graduation: com.maruf.bcsprostuti.mistakes.Graduation? = null,
) {
    private suspend fun entries() = index?.entries()
        ?: com.maruf.bcsprostuti.bank.QuestionIndex.build(db.content().questionMeta(), configRepo.config.value)

    /** Subject names read in the last 7 days (routine main slot, or rotation chapter/memo/grammar/literature). */
    suspend fun weeklySubjects(today: Long): Set<String> {
        val cfg = configRepo.config.value
        val ids = mutableSetOf<String>()
        val k = settings.current()
        routines.get(k.routineId)?.let { routine ->
            db.tasks().parentsOfTypeBetween(TaskType.ROUTINE, today - 6, today).forEach { t ->
                val abs = t.ref.substringAfter(':').toIntOrNull() ?: return@forEach
                routine.days.getOrNull(abs - 1)?.first?.subjects?.let(ids::addAll)
            }
        }
        db.tasks().parentsOfTypeBetween(TaskType.CHAPTER, today - 6, today).forEach { ids += it.trackKey.removePrefix("subject:") }
        if (db.tasks().parentsOfTypeBetween(TaskType.GRAMMAR, today - 6, today).isNotEmpty()) ids += "english"
        db.tasks().parentsOfTypeBetween(TaskType.LITERATURE, today - 6, today).forEach { ids += if (it.trackKey.endsWith("bn")) "bangla" else "english" }
        db.tasks().parentsOfTypeBetween(TaskType.MEMO, today - 6, today).forEach { t -> cfg.memoTopic(t.ref)?.subject?.let(ids::add) }
        val names = ids.mapNotNull { cfg.subject(it)?.name }.toSet()
        return names.ifEmpty { cfg.subjects.map { it.name }.toSet() }
    }

    suspend fun build(mode: String, subject: String?, topic: String? = null, exam: String? = null): List<QuizQuestion> {
        val k = settings.current()
        val rnd = Random(clock.millis())
        val now = Instant.ofEpochMilli(clock.millis())
        return when (mode) {
            QuizMode.WEEKLY -> {
                val subjects = weeklySubjects(plan.today())
                QuizBuilder.weekly(db.content().allMcq(), db.mistakes().all(), subjects, k.weeklyExamQuestions, rnd)
            }
            QuizMode.MEMORIZE -> weekly?.buildExam().orEmpty()
            QuizMode.REVIEW -> QuizBuilder.review(db.mistakes().all().filter { Srs.isDue(it, now) }, k.mistakeReviewPerDay.coerceAtLeast(5), rnd)
            else -> {
                val ids = entries().filter { e ->
                    val m = e.meta
                    m.confidence == "high" && (subject.isNullOrBlank() || m.subject == subject) &&
                        (topic.isNullOrBlank() || topic == com.maruf.bcsprostuti.bank.BankViewModel.ALL_TOPICS || m.topic == topic) &&
                        e.matches(exam ?: com.maruf.bcsprostuti.bank.ExamFilter.ALL)
                }.map { it.meta.id }
                QuizBuilder.practice(ids.chunked(500).flatMap { db.content().questionsByIds(it) }, 30, rnd)
            }
        }
    }

    /** "নিজের পছন্দের পরীক্ষা": random questions from the chosen exam/subjects/topics, split by subject marks. */
    suspend fun buildCustom(spec: CustomExamSpec): List<QuizQuestion> {
        val cfg = configRepo.config.value
        val rnd = Random(clock.millis())
        val metas = entries().filter { e ->
            val m = e.meta
            m.confidence == "high" && e.matches(spec.exam) && spec.subjects[m.subject]?.let { topics -> topics.isEmpty() || m.topic in topics } == true
        }.map { it.meta }
        val bySubject = metas.groupBy { it.subject }
        val marks = spec.subjects.keys.associateWith { s -> cfg.subjectByName(s)?.marks ?: 1 }
        val plan = QuizBuilder.allocate(spec.count, marks, bySubject.mapValues { it.value.size })
        val ids = plan.flatMap { (s, k) -> bySubject.getValue(s).shuffled(rnd).take(k).map { it.id } }
        val qs = ids.chunked(500).flatMap { db.content().questionsByIds(it) }.filter { it.options.size >= 2 }
        return qs.shuffled(rnd).map { QuizBuilder.shuffleOptions(QuizBuilder.fromQuestion(it), rnd) }
    }

    /**
     * Records the attempt, updates the mistake bank (wrong → added / wrongCount+1; mistake answered right →
     * streak+1), and ticks the task that opened the quiz.
     */
    suspend fun finish(mode: String, taskId: Long?, questions: List<QuizQuestion>, chosen: Map<String, String?>, startedAt: Long): Score {
        val score = QuizBuilder.score(questions, chosen)
        val now = Instant.ofEpochMilli(clock.millis())
        val label = storedLabel(QuizMode.label(mode))
        var graduated = false
        db.withTransaction {
            val dao = db.mistakes()
            val byKey = dao.byNormKeys(questions.map { Srs.normKey(it.question) }).associateBy { it.normKey }
            for (q in questions) {
                val c = chosen[q.key] ?: continue
                graduated = applyAnswer(dao, q, c, now, label, byKey[Srs.normKey(q.question)]) || graduated
            }
            val log = questions.map { q -> QuizAnswerLog(q.key, chosen[q.key], chosen[q.key] == q.answer) }
            db.exams().insert(
                ExamAttempt(
                    kind = mode, refId = plan.today().toString(), topic = QuizMode.label(mode), startedAt = startedAt,
                    finishedAt = clock.millis(), total = score.total, correct = score.correct, wrong = score.wrong,
                    skipped = score.skipped, score = score.net,
                    answersJson = Json.encodeToString(ListSerializer(QuizAnswerLog.serializer()), log),
                ),
            )
        }
        if (graduated) index?.invalidate() // again after commit, so no reload can cache the pre-commit rows
        if (taskId != null && taskId > 0) plan.setDone(taskId, true)
        return score
    }

    /** "<where> · <date>" for a new mistake's source; stored with Bangla digits like all DB text. */
    private suspend fun storedLabel(where: String) = where + " · " + Bn.bnDigits(Bn.date(LocalDate.ofEpochDay(plan.today())))

    /** Wrong → added to the mistake bank (or wrongCount+1); an existing mistake answered → SRS step. True = it graduated. */
    private suspend fun applyAnswer(
        dao: com.maruf.bcsprostuti.data.MistakeDao, q: QuizQuestion, c: String, now: Instant, label: String, byKey: MistakeItem?,
    ): Boolean {
        val right = c == q.answer
        val key = Srs.normKey(q.question)
        val existing = q.mistakeId?.let { dao.get(it) } ?: byKey
        when {
            existing != null -> {
                val next = Srs.onAnswer(existing, right, now, c, settings.current().zone())
                dao.upsert(next)
                // right on 3 different days in a row → moves to the question bank (পরীক্ষা)
                return graduation?.graduateIfMastered(next, now) == true
            }
            !right -> dao.upsert(
                MistakeItem(
                    id = Srs.idFor(key), subject = q.subject, topic = q.topic, question = q.question,
                    options = q.options, answer = q.answer, myAnswer = c, explanation = q.explanation,
                    source = if (q.source.isBlank()) label else "$label (${q.source})",
                    answerSource = q.answerSource, addedAt = now.toString(), streak = 0, reviews = 0,
                    wrongCount = 1, lastReviewed = now.toString(), normKey = key,
                ),
            )
        }
        return false
    }

    /** An option tapped outside a quiz (প্রশ্নব্যাংক, ভুল প্রশ্ন): same mistake-bank rules as in a quiz. */
    suspend fun recordTap(q: QuizQuestion, chosen: String, where: String) {
        val now = Instant.ofEpochMilli(clock.millis())
        val graduated = db.withTransaction {
            val dao = db.mistakes()
            applyAnswer(dao, q, chosen, now, storedLabel(where), dao.byNormKeys(listOf(Srs.normKey(q.question))).firstOrNull())
        }
        if (graduated) index?.invalidate()
    }

    /** Mark the task done without a quiz (e.g. no questions yet, or an exam taken on paper). */
    suspend fun completeWithoutQuiz(taskId: Long) = plan.setDone(taskId, true)
}
