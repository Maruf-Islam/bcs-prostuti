package com.maruf.bcsprostuti.exam

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.data.ExamAttempt
import com.maruf.bcsprostuti.data.TaskEntity
import com.maruf.bcsprostuti.plan.Tracks
import com.maruf.bcsprostuti.ui.components.LineChart
import com.maruf.bcsprostuti.ui.components.ScreenHeader
import com.maruf.bcsprostuti.ui.components.StitchCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class ExamUi(
    val openWeekly: TaskEntity?,
    val nextWeekly: LocalDate,
    val counts: List<Pair<String, Int>>,
    val attempts: List<ExamAttempt>,
    /** (exam id, label, question count) for the প্রশ্নব্যাংক buttons. */
    val banks: List<Triple<String, String, Int>> = emptyList(),
    /** Mistake bank: all questions, non-stacking optional review quota left today, and whether any are reviewable. */
    val mistakes: Int = 0,
    val mistakesReviewToday: Int = 0,
    val mistakesReviewable: Int = 0,
    val mistakesPerDay: Int = 0,
)

class ExamViewModel(private val c: AppContainer) : ViewModel() {
    /** Result of the last "প্রশ্ন ইমপোর্ট" (null = none / shown). */
    val importMessage = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val importing = kotlinx.coroutines.flow.MutableStateFlow(false)

    /** The user's own MCQ JSON files: sorted by subject/topic, repeated questions get the new exam added (ContentImporter). */
    fun importQuestions(uris: List<android.net.Uri>) {
        if (uris.isEmpty()) return
        importing.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val lines = uris.map { uri ->
                runCatching {
                    val name = c.app.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cur -> if (cur.moveToFirst()) cur.getString(0) else null } ?: "questions.json"
                    val text = c.app.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
                    val r = c.importer.importText(name, text)
                    "$name: ${r.summary}" + if (r.problems.isNotEmpty()) "\n${r.problems.size} problems — " + r.problems.take(3).joinToString("; ") { it.substringAfter(": ") } else ""
                }.getOrElse { "Import failed: ${it.message}" }
            }
            val shared = c.community.shareQuestions()
            importMessage.value = Bn.show((lines + listOfNotNull(shared)).joinToString("\n"))
            importing.value = false
        }
    }

    val ui: StateFlow<ExamUi?> = combine(
        c.db.content().observeQuestionCounts(),
        c.db.exams().observeFinished(),
        c.settings.knobs,
        c.db.mistakes().observeAll(),
        c.questionIndex.version,
    ) { counts, attempts, k, mistakes, _ ->
        val todayEpoch = c.plan.today()
        val today = LocalDate.ofEpochDay(todayEpoch)
        val examDay = DayOfWeek.of(k.weeklyExamDay)
        val now = Instant.ofEpochMilli(c.clock.millis())
        val doneBatchToday = attempts.any { it.kind == QuizMode.REVIEW && it.refId == todayEpoch.toString() }
        val reviewable = mistakes.count { it.options.size >= 2 && com.maruf.bcsprostuti.mistakes.Srs.isDue(it, now) }
        ExamUi(
            openWeekly = c.db.tasks().openForTrack(Tracks.WEEKLY_EXAM),
            nextWeekly = today.with(TemporalAdjusters.nextOrSame(examDay)),
            counts = c.config.config.value.subjects.map { s -> s.name to (counts.firstOrNull { it.key == s.name }?.n ?: 0) },
            attempts = attempts,
            banks = run {
                val cfg = c.config.config.value
                val ids = listOf("all", "bcs", "petrobangla", "bcic", com.maruf.bcsprostuti.bank.ExamFilter.FIX)
                // cached index (loaded once on IO) + all five counts in a single pass
                val n = com.maruf.bcsprostuti.bank.QuestionIndex.counts(c.questionIndex.entries(), ids)
                ids.map { id -> Triple(id, com.maruf.bcsprostuti.bank.ExamFilter.label(id, cfg), n[id] ?: 0) }
                    .filter { it.first != com.maruf.bcsprostuti.bank.ExamFilter.FIX || it.third > 0 }
            },
            mistakes = mistakes.size,
            mistakesReviewToday = com.maruf.bcsprostuti.mistakes.Srs.todayReviewRemaining(
                mistakes, k.mistakeReviewPerDay, todayEpoch, now, k.zone(), completedBatchToday = doneBatchToday,
            ),
            mistakesReviewable = reviewable,
            mistakesPerDay = k.mistakeReviewPerDay,
        )
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun ExamScreen(
    vm: ExamViewModel,
    onStartQuiz: (mode: String, taskId: Long, subject: String?) -> Unit,
    onOpenBank: (exam: String) -> Unit = {},
    onOpenMistakes: () -> Unit = {},
    onCustomExam: () -> Unit = {},
) {
    val state by vm.ui.collectAsStateWithLifecycle()
    val ui = state ?: return
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { ScreenHeader("Exams", "Question bank, mistakes, custom and weekly exams") }
        item { MistakesCard(ui, onOpenMistakes) }
        item {
            StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                        Text("Custom exam", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Pick the number of questions, subjects and topics", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = onCustomExam) { Text("Start") }
                }
            }
        }
        item {
            StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("Question Bank", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Text("Exam → subject → topic, with answers and explanations", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ui.banks.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (id, label, n) ->
                            FilledTonalButton(onClick = { onOpenBank(id) }, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                                androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(label, style = MaterialTheme.typography.titleSmall)
                                    Text("${Bn.num(n)}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                ImportQuestionsRow(vm)
            }
        }
        item {
            StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("Weekly exam", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                if (ui.openWeekly != null) {
                    Text(Bn.show("Questions from what you read this week · −0.5 per wrong"), style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(onClick = { onStartQuiz(QuizMode.WEEKLY, ui.openWeekly.id, null) }) { Text("Take it now") }
                    }
                } else {
                    Text("Next exam: ${Bn.dateWithDay(ui.nextWeekly)}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "A 'Weekly exam' task appears on Today on Friday.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (ui.attempts.isNotEmpty()) {
            item {
                StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Score trend", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    val pts = ui.attempts.takeLast(20)
                    LineChart(
                        values = pts.map { if (it.total == 0) 0f else (it.score.toFloat() / it.total * 100f).coerceAtLeast(0f) },
                        labels = pts.map { Bn.dateShort(Instant.ofEpochMilli(it.startedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate()) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
            }
        }
        if (ui.attempts.isNotEmpty()) {
            item { Text("Past exams", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 4.dp)) }
            items(ui.attempts.reversed().take(30), key = { it.id }) { a ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp)) {
                    Column2(a)
                }
            }
        }
    }
}

/** Mistakes (moved here from the bottom bar): optional non-stacking review count + Open/Review. */
@Composable
private fun MistakesCard(ui: ExamUi, onOpen: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                Text("Mistakes", style = MaterialTheme.typography.titleLarge, color = cs.primary)
                val sub = when {
                    ui.mistakes == 0 -> "Wrong answers are collected here for optional review"
                    ui.mistakesReviewToday > 0 -> "${Bn.num(ui.mistakes)} questions · optional review: ${Bn.num(ui.mistakesReviewToday)} today"
                    ui.mistakesReviewable > 0 && ui.mistakesPerDay > 0 -> "${Bn.num(ui.mistakes)} questions · optional review done today"
                    else -> "${Bn.num(ui.mistakes)} questions · optional review anytime"
                }
                Text(sub, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            if (ui.mistakesReviewToday > 0) FilledTonalButton(onClick = onOpen) { Text("Review") }
            else androidx.compose.material3.OutlinedButton(onClick = onOpen) { Text("Open") }
        }
    }
}

/** "Import questions (JSON)" as one slim line at the foot of the Question Bank card; format + result on demand. */
@Composable
private fun ImportQuestionsRow(vm: ExamViewModel) {
    val msg by vm.importMessage.collectAsStateWithLifecycle()
    val busy by vm.importing.collectAsStateWithLifecycle()
    var showFormat by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments(),
    ) { vm.importQuestions(it) }
    androidx.compose.material3.HorizontalDivider(Modifier.padding(top = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)
    Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.TextButton(
            onClick = { picker.launch(arrayOf("application/json", "text/plain", "*/*")) }, enabled = !busy,
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
        ) { Text(if (busy) "Importing…" else "+ Import questions (JSON)") }
        Spacer(Modifier.weight(1f))
        androidx.compose.material3.TextButton(onClick = { showFormat = !showFormat }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)) {
            Text(if (showFormat) "Hide format" else "Format", style = MaterialTheme.typography.labelMedium)
        }
    }
    if (showFormat) Text(
        IMPORT_FORMAT, style = MaterialTheme.typography.bodySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    msg?.let { m ->
        Row(verticalAlignment = Alignment.Top) {
            Text(m, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            androidx.compose.material3.TextButton(onClick = { vm.importMessage.value = null }) { Text("OK") }
        }
    }
}

private const val IMPORT_FORMAT = """[
  {
    "question": "'মহানবী' কোন সমাস?",
    "options": ["কর্মধারয়", "তৎপুরুষ", "বহুব্রীহি", "দ্বিগু"],
    "answer": "কর্মধারয়",
    "exam": "৪৪তম বিসিএস",
    "year": "2022",
    "explanation": "মহান যে নবী = মহানবী (কর্মধারয়)।",
    "subject": "Bangla",
    "topic": "সমাস"
  }
]
• answer: the option text, or "B" / "খ" / 2
• options: ["…"] or {"A": "…", "B": "…"}
• subject, topic, explanation, year are optional —
  subject/topic are worked out from the question
• {"questions": [ … ]} works too"""

@Composable
private fun Column2(a: ExamAttempt) {
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth()) {
        Text(
            "${QuizMode.label(a.kind)} · ${Bn.date(Instant.ofEpochMilli(a.startedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate())}",
            style = MaterialTheme.typography.titleSmall,
        )
        val net = if (a.score == a.score.toLong().toDouble()) a.score.toLong().toString() else "%.1f".format(java.util.Locale.ROOT, a.score)
        Text(
            "${Bn.digits(net)}/${Bn.num(a.total)} · right ${Bn.num(a.correct)} · wrong ${Bn.num(a.wrong)} · skipped ${Bn.num(a.skipped)}",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
