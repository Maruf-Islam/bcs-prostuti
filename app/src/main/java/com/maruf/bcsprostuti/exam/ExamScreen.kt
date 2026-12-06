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
    val quotes: Int = 0,
)

class ExamViewModel(private val c: AppContainer) : ViewModel() {
    val ui: StateFlow<ExamUi?> = combine(
        c.db.content().observeQuestionCounts(),
        c.db.exams().observeFinished(),
        c.settings.knobs,
        c.quotes.observe(),
        c.questionIndex.version,
    ) { counts, attempts, k, quotes, _ ->
        val today = LocalDate.ofEpochDay(c.plan.today())
        val examDay = DayOfWeek.of(k.weeklyExamDay)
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
            quotes = quotes.size,
        )
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun ExamScreen(
    vm: ExamViewModel,
    onStartQuiz: (mode: String, taskId: Long, subject: String?) -> Unit,
    onOpenBank: (exam: String) -> Unit = {},
    onOpenQuotes: () -> Unit = {},
    onCustomExam: () -> Unit = {},
) {
    val state by vm.ui.collectAsStateWithLifecycle()
    val ui = state ?: return
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { ScreenHeader("পরীক্ষা", "প্রশ্নব্যাংক, সাপ্তাহিক পরীক্ষা ও উক্তি") }
        item {
            StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                        Text("নিজের পছন্দের পরীক্ষা", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text("প্রশ্ন সংখ্যা, বিষয় ও টপিক বেছে নিন", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = onCustomExam) { Text("শুরু") }
                }
            }
        }
        item {
            StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("প্রশ্নব্যাংক", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Text("পরীক্ষা → বিষয় → টপিক ধরে সব প্রশ্ন, উত্তর ও ব্যাখ্যাসহ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ui.banks.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (id, label, n) ->
                            FilledTonalButton(onClick = { onOpenBank(id) }, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                                androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(label, style = MaterialTheme.typography.titleSmall)
                                    Text("${Bn.num(n)}টি", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                        Text("উক্তি", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text("লিখিত পরীক্ষার জন্য উক্তি ও অর্থ · ${Bn.num(ui.quotes)}টি", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = onOpenQuotes) { Text("খুলুন") }
                }
            }
        }
        item {
            StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("সাপ্তাহিক পরীক্ষা", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                if (ui.openWeekly != null) {
                    Text(Bn.show("এই সপ্তাহে যা পড়েছেন তা থেকে প্রশ্ন · প্রতি ভুলে −০.৫"), style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(onClick = { onStartQuiz(QuizMode.WEEKLY, ui.openWeekly.id, null) }) { Text("এখন পরীক্ষা দিন") }
                    }
                } else {
                    Text("পরের পরীক্ষা: ${Bn.dateWithDay(ui.nextWeekly)}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "শুক্রবার আজকের তালিকায় 'সাপ্তাহিক পরীক্ষা' টাস্ক আসবে।",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (ui.attempts.isNotEmpty()) {
            item {
                StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("স্কোরের রেখা", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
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
            item { Text("আগের পরীক্ষাগুলো", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 4.dp)) }
            items(ui.attempts.reversed().take(30), key = { it.id }) { a ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp)) {
                    Column2(a)
                }
            }
        }
    }
}

@Composable
private fun Column2(a: ExamAttempt) {
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth()) {
        Text(
            "${QuizMode.label(a.kind)} · ${Bn.date(Instant.ofEpochMilli(a.startedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate())}",
            style = MaterialTheme.typography.titleSmall,
        )
        val net = if (a.score == a.score.toLong().toDouble()) a.score.toLong().toString() else "%.1f".format(java.util.Locale.ROOT, a.score)
        Text(
            "${Bn.digits(net)}/${Bn.num(a.total)} · সঠিক ${Bn.num(a.correct)} · ভুল ${Bn.num(a.wrong)} · বাদ ${Bn.num(a.skipped)}",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
