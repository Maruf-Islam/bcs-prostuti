package com.maruf.bcsprostuti.bank

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.content.AppConfig
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.data.Question
import com.maruf.bcsprostuti.data.QuestionMeta
import com.maruf.bcsprostuti.mistakes.Srs
import com.maruf.bcsprostuti.ui.components.EmptyState
import com.maruf.bcsprostuti.ui.components.StitchCard
import com.maruf.bcsprostuti.ui.theme.BcsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.collectLatest

/**
 * A question that appeared in several exams is stored once (scripts/dedupe.py) with all of them in `source`,
 * joined by [SEP] ("৪৪তম বিসিএস · ৩৮তম বিসিএস"); each part is matched to an exam body on its own.
 */
object Sources {
    const val SEP = " · "
    private val BCS_NO = Regex("([০-৯0-9]+)তম বিসিএস")

    fun parts(source: String): List<String> = source.split(SEP).map { it.trim() }.filter { it.isNotEmpty() }

    /** Every BCS number the question appeared in: the `bcs` field plus "NNতম বিসিএস" in the source. */
    fun bcsNumbers(bcs: Int?, source: String): Set<Int> =
        BCS_NO.findAll(source).mapNotNull { m -> m.groupValues[1].map { c -> if (c in '০'..'৯') '0' + (c - '০') else c }.joinToString("").toIntOrNull() }
            .toSet() + listOfNotNull(bcs)
}

/** Which exam a question belongs to, for the বিসিএস / পেট্রোবাংলা / বিসিআইসি buttons ("all" = everything). */
object ExamFilter {
    const val ALL = "all"
    /** Doubtful questions waiting for the user's verification ("সংশোধন প্রয়োজন"). */
    const val FIX = "fix"

    fun matches(m: QuestionMeta, exam: String, cfg: AppConfig): Boolean = when (exam) {
        ALL -> true
        FIX -> m.confidence == "low"
        "bcs" -> m.bcs != null || Sources.parts(m.source).any { cfg.examBodyOf(it)?.id == "bcs" }
        else -> Sources.parts(m.source).any { cfg.examBodyOf(it)?.id == exam }
    }

    fun label(exam: String, cfg: AppConfig): String =
        if (exam == ALL) "All questions" else if (exam == FIX) "Needs correction" else cfg.examBodies.firstOrNull { it.id == exam }?.label ?: exam
}

data class BankUi(
    val loading: Boolean = true,
    val title: String = "",
    /** (name, count) — subjects on the first level, topics on the second. */
    val groups: List<Pair<String, Int>> = emptyList(),
    val questions: List<Question> = emptyList(),
    val bcsNumbers: List<Int> = emptyList(),
    /** Questions the user has verified (shown with "আপনার যাচাই করা উত্তর"). */
    val corrected: Set<String> = emptySet(),
)

/** One VM for all three levels: exam → subject → topic → questions. */
class BankViewModel(
    private val c: AppContainer,
    val exam: String,
    val subject: String?,
    val topic: String?,
) : ViewModel() {
    private val _ui = MutableStateFlow(BankUi())
    val ui: StateFlow<BankUi> = _ui
    val bcsFilter = MutableStateFlow<Int?>(null)
    /** Global search box (top level): debounced, runs on IO, limited to this exam filter. */
    val query = MutableStateFlow("")
    val results = MutableStateFlow<List<Question>?>(null)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            @OptIn(kotlinx.coroutines.FlowPreview::class)
            query.debounce(300).collectLatest { raw ->
                val q = raw.trim()
                if (q.length < 2) { results.value = null; return@collectLatest }
                val allowed = if (exam == ExamFilter.ALL) null else c.questionIndex.entries().filter { it.matches(exam) }.mapTo(HashSet()) { it.meta.id }
                results.value = c.db.content().searchQuestions(q.replace("%", "").replace("_", "")).filter { allowed == null || it.id in allowed }
            }
        }
    }

    /** Taps on this screen: (right, wrong). */
    val tally = MutableStateFlow(0 to 0)

    /** "সংশোধন প্রয়োজন": the user picked the right answer — saved and used from now on. */
    fun correct(q: Question, answer: String) {
        _ui.value = _ui.value.let { u ->
            u.copy(
                questions = u.questions.map { if (it.id == q.id) it.copy(answer = answer, confidence = "high") else it },
                corrected = u.corrected + q.id,
            )
        }
        viewModelScope.launch(Dispatchers.IO) { c.corrections.set(q.id, answer) }
    }

    /** Full edit of a doubtful question (wrong word, no / two right options). */
    fun edit(q: Question, question: String, options: List<String>, answer: String) {
        _ui.value = _ui.value.let { u ->
            u.copy(
                questions = u.questions.map { if (it.id == q.id) it.copy(question = question, options = options, answer = answer, confidence = "high") else it },
                corrected = u.corrected + q.id,
            )
        }
        viewModelScope.launch(Dispatchers.IO) { c.corrections.edit(q.id, question, options, answer) }
    }

    /** Tapped an option: wrong answers go to the mistake bank, like in a quiz. */
    fun answer(q: Question, chosen: String, right: Boolean) {
        tally.value = tally.value.let { (r, w) -> if (right) (r + 1) to w else r to (w + 1) }
        viewModelScope.launch(Dispatchers.IO) {
            c.exams.recordTap(com.maruf.bcsprostuti.exam.QuizBuilder.fromQuestion(q), chosen, "Question bank")
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val cfg = c.config.config.value
            val metas = c.questionIndex.metas(exam)
            val inSubject = subject?.let { s -> metas.filter { it.subject == s } } ?: metas
            val inTopic = topic?.let { t -> if (t == ALL_TOPICS) inSubject else inSubject.filter { it.topic == t } } ?: inSubject
            val title = listOfNotNull(ExamFilter.label(exam, cfg), subject?.let { com.maruf.bcsprostuti.content.SubjectNames.en(it) }, topic?.takeIf { it != ALL_TOPICS }).joinToString(" › ")
            _ui.value = when {
                subject == null -> BankUi(
                    false, title,
                    cfg.subjects.map { s -> s.name to metas.count { it.subject == s.name } }.filter { it.second > 0 } +
                        metas.filter { m -> cfg.subjects.none { it.name == m.subject } }.groupingBy { it.subject }.eachCount().toList(),
                )
                topic == null -> BankUi(
                    false, title,
                    listOf(ALL_TOPICS to inSubject.size) +
                        inSubject.groupingBy { it.topic.ifBlank { "অন্যান্য" } }.eachCount().toList().sortedByDescending { it.second },
                )
                else -> {
                    val qs = inTopic.map { it.id }.chunked(500).flatMap { c.db.content().questionsByIds(it) }
                        .sortedWith(compareByDescending<Question> { it.bcs ?: Sources.bcsNumbers(null, it.source).maxOrNull() ?: 0 }.thenBy { it.id })
                    val fixed = c.corrections.all().keys
                    BankUi(false, title, questions = qs, bcsNumbers = qs.flatMap { Sources.bcsNumbers(it.bcs, it.source) }.distinct().sortedDescending(), corrected = fixed.intersect(qs.map { it.id }.toSet()))
                }
            }
        }
    }

    companion object {
        const val ALL_TOPICS = "All topics"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankScreen(
    vm: BankViewModel,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onPractice: () -> Unit,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val bcs by vm.bcsFilter.collectAsStateWithLifecycle()
    var showAll by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val tally by vm.tally.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(Bn.show(ui.title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            windowInsets = WindowInsets(0, 0, 0, 0),
        )
        if (ui.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        val query by vm.query.collectAsStateWithLifecycle()
        val results by vm.results.collectAsStateWithLifecycle()
        if (vm.subject == null) {
            androidx.compose.material3.OutlinedTextField(
                query, { vm.query.value = it }, singleLine = true, placeholder = { Text("Search all questions (Bangla or English)") },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { vm.query.value = "" }) { Text("✕") } },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
            results?.let { found ->
                Text(if (found.size >= 200) "First 200 matches" else "${found.size} matches", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp)) {
                    items(found, key = { "s-" + it.id }) { q ->
                        com.maruf.bcsprostuti.ui.components.McqCard(
                            question = q.question, options = q.options, answer = q.answer, explanation = q.explanation,
                            header = com.maruf.bcsprostuti.content.SubjectNames.en(q.subject) + " · " + q.source, footer = q.answerSource,
                            needsCorrection = q.confidence == "low", onAnswer = { chosen, right -> vm.answer(q, chosen, right) },
                        )
                    }
                }
                return@Column
            }
        }
        if (vm.topic == null) {
            if (ui.groups.isEmpty()) EmptyState("No questions yet", "Once questions are added they show here by subject and topic.")
            LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
                items(ui.groups, key = { it.first }) { (name, n) ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onOpen(name) }.padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(Bn.show(com.maruf.bcsprostuti.content.SubjectNames.en(name)), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text("${Bn.num(n)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
            return@Column
        }
        val shown = ui.questions.filter { bcs == null || bcs in Sources.bcsNumbers(it.bcs, it.source) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${Bn.num(shown.size)} questions", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (tally.first + tally.second == 0) "Tap an option to check your answer"
                    else "Right ${Bn.num(tally.first)} · wrong ${Bn.num(tally.second)} (wrong ones go to Mistakes)",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            androidx.compose.material3.OutlinedButton(onClick = { showAll = !showAll }) { Text(if (showAll) "Hide answers" else "Show all answers") }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
            FilledTonalButton(onClick = onPractice, enabled = shown.isNotEmpty()) { Text("Practise this topic") }
        }
        if (ui.bcsNumbers.size > 1) {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(selected = bcs == null, onClick = { vm.bcsFilter.value = null }, label = { Text("All") }) }
                items(ui.bcsNumbers) { n ->
                    FilterChip(selected = bcs == n, onClick = { vm.bcsFilter.value = n }, label = { Text("${Bn.num(n)}th") })
                }
            }
        }
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp)) {
            items(shown, key = { it.id }) { q ->
                com.maruf.bcsprostuti.ui.components.McqCard(
                    question = q.question, options = q.options, answer = q.answer, explanation = q.explanation,
                    header = q.source, footer = q.answerSource, revealAll = showAll,
                    needsCorrection = q.confidence == "low",
                    corrected = q.id in ui.corrected,
                    onCorrect = { vm.correct(q, it) },
                    onEdit = { nq, no, na -> vm.edit(q, nq, no, na) },
                    onAnswer = { chosen, right -> vm.answer(q, chosen, right) },
                )
            }
        }
    }
}
