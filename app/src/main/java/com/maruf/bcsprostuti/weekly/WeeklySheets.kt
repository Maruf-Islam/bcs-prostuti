package com.maruf.bcsprostuti.weekly

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.maruf.bcsprostuti.core.Bn
import kotlinx.coroutines.launch
import com.maruf.bcsprostuti.data.TaskStatus
import com.maruf.bcsprostuti.exam.QuizBuilder
import com.maruf.bcsprostuti.exam.QuizQuestion
import com.maruf.bcsprostuti.ui.components.McqCard
import com.maruf.bcsprostuti.ui.theme.BcsTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklySheet(sheet: WSheet, vm: WeeklyTodayViewModel) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = vm::closeSheet, sheetState = state, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        when (sheet) {
            is WSheet.Input -> InputSheet(sheet, vm)
            is WSheet.Stack -> StackSheet(sheet, vm)
            is WSheet.Questions -> QuestionsList(sheet.title, sheet.questions, onAnswer = vm::answer)
            is WSheet.Prompts -> PromptsSheet(sheet, vm)
            is WSheet.ReadNote -> ReadNoteSheet(sheet, vm)
            is WSheet.Learned -> LearnedSheet(sheet, vm)
            is WSheet.AddIdioms -> AddIdiomsSheet(sheet, vm)
        }
    }
    val editing by vm.editing.collectAsState()
    editing?.let { t -> EditItemDialog(t, onSave = { vm.saveEdit(t.ref, it) }, onDelete = { vm.deleteItem(t.ref) }, onDismiss = vm::closeEdit) }
}

/**
 * One memorized item on one line: **term** : meaning, extra (synonyms / English meaning / "Ex: …" for prepositions).
 * No per-row pencil: in [editing] mode the row is highlighted and a tap opens the editor; a long-press always does.
 * Otherwise a tap opens the item's [MemoEntry.details] (Word Smart notes, examples …) below the line.
 * [covered] = revision mode: the meaning is hidden behind a bar until the row is tapped (active recall, not re-reading).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MemoItemView(m: MemoEntry, modifier: Modifier = Modifier, editing: Boolean = false, onEdit: (() -> Unit)? = null, covered: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val d = EntryKind.def(m.kind)
    var revealed by remember(m.ref, m.term, covered) { mutableStateOf(false) }
    var open by remember(m.ref, m.term) { mutableStateOf(false) }
    val hidden = covered && !revealed
    val text = androidx.compose.ui.text.buildAnnotatedString {
        withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = cs.onSurface)) { append(m.term) }
        withStyle(androidx.compose.ui.text.SpanStyle(color = cs.outline)) { append(" : ") }
        if (hidden) {
            // a bar as long as the meaning: you see how much there is to recall, not what it is
            withStyle(androidx.compose.ui.text.SpanStyle(color = cs.surfaceVariant, background = cs.surfaceVariant)) { append(m.answer.take(40)) }
            return@buildAnnotatedString
        }
        withStyle(androidx.compose.ui.text.SpanStyle(color = cs.primary)) { append(m.answer) }
        if (m.extra.isNotBlank()) withStyle(
            androidx.compose.ui.text.SpanStyle(
                color = cs.onSurfaceVariant,
                fontStyle = if (m.kind == EntryKind.PREP) androidx.compose.ui.text.font.FontStyle.Italic else null,
            ),
        ) { append(", " + d.notePrefix + m.extra) }
        if (m.details.isNotEmpty()) withStyle(androidx.compose.ui.text.SpanStyle(color = cs.outline)) { append(if (open) "  ▴" else "  ▾") }
    }
    val active = editing && onEdit != null
    if (m.rows.isNotEmpty()) {
        VocabCard(m, modifier, active, hidden, open, onClick = {
            when {
                editing && onEdit != null -> onEdit()
                hidden -> revealed = true
                m.details.isNotEmpty() -> open = !open
            }
        }, onLongClick = onEdit)
        return
    }
    val click = Modifier.combinedClickable(
        onClick = {
            when {
                editing && onEdit != null -> onEdit()
                hidden -> revealed = true
                m.details.isNotEmpty() -> open = !open
            }
        },
        onLongClick = onEdit,
    )
    Surface(
        color = when {
            active -> BcsTheme.colors.highlight.copy(alpha = 0.6f)
            open -> cs.surfaceContainer
            else -> androidx.compose.ui.graphics.Color.Transparent
        },
        shape = RoundedCornerShape(6.dp),
        border = if (active) BorderStroke(1.dp, cs.outlineVariant) else null,
        modifier = modifier.fillMaxWidth().padding(vertical = 1.dp),
    ) {
        Column(click.padding(horizontal = 6.dp, vertical = 5.dp)) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
            if (open && !hidden) Column(Modifier.padding(top = 6.dp, start = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                m.details.forEach { x ->
                    Column {
                        Text(x.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = cs.secondary)
                        Text(x.text, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                    }
                }
            }
        }
    }
}

/**
 * A Word Smart word or an idiom as a small card: the term (+ part of speech), then one labelled row each for Meaning,
 * বাংলা, Synonyms, Antonyms / Note, Example. A tap opens the rest (pronunciation, all meanings, notes, more examples …) in a
 * bordered panel under a divider, and the whole open card gets an ink border so it stands apart from the next word.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun VocabCard(
    m: MemoEntry, modifier: Modifier, active: Boolean, hidden: Boolean, open: Boolean,
    onClick: () -> Unit, onLongClick: (() -> Unit)?,
) {
    val cs = MaterialTheme.colorScheme
    val showMore = open && !hidden
    Surface(
        color = when {
            active -> BcsTheme.colors.highlight.copy(alpha = 0.6f)
            showMore -> cs.surfaceContainerLowest
            else -> androidx.compose.ui.graphics.Color.Transparent
        },
        shape = RoundedCornerShape(10.dp),
        border = when {
            showMore -> BorderStroke(1.5.dp, BcsTheme.colors.ink)
            active -> BorderStroke(1.dp, cs.outlineVariant)
            else -> null
        },
        modifier = modifier.fillMaxWidth().padding(vertical = if (showMore) 6.dp else 0.dp),
    ) {
        Column(Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(m.term, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = cs.onSurface)
                if (m.tag.isNotBlank()) Text(
                    m.tag, style = MaterialTheme.typography.labelMedium, color = cs.tertiary,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, modifier = Modifier.padding(start = 8.dp),
                )
                Spacer(Modifier.weight(1f))
                if (m.details.isNotEmpty() && !hidden) Text(if (open) "▴" else "▾", color = cs.outline)
            }
            Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                m.rows.forEach { r -> VocabRow(r.label, r.text, hidden) }
            }
            if (showMore) {
                HorizontalDivider(Modifier.padding(top = 10.dp, bottom = 8.dp), thickness = 1.dp, color = cs.outline)
                Surface(
                    color = cs.surfaceContainer, shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, cs.outlineVariant), modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        m.details.forEach { x ->
                            Column {
                                Text(x.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = cs.secondary)
                                Text(x.text, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
    if (!showMore) HorizontalDivider(thickness = 0.5.dp, color = cs.outlineVariant)
}

/** "Synonyms   subside, lessen, ease" — fixed-width label column, value wraps beside it; [hidden] = a bar instead. */
@Composable
private fun VocabRow(label: String, value: String, hidden: Boolean) {
    val cs = MaterialTheme.colorScheme
    Row {
        Text(label, style = MaterialTheme.typography.labelMedium, color = cs.secondary, modifier = Modifier.width(78.dp).padding(top = 2.dp))
        val color = when (label) {
            "বাংলা" -> cs.primary
            "Synonyms" -> BcsTheme.colors.success
            "Antonyms" -> cs.error
            "Note" -> cs.onSurfaceVariant
            else -> cs.onSurface
        }
        if (hidden) Text(
            value.take(30), style = MaterialTheme.typography.bodyMedium, color = cs.surfaceVariant,
            modifier = Modifier.weight(1f).background(cs.surfaceVariant, RoundedCornerShape(3.dp)),
        ) else Text(
            value, style = MaterialTheme.typography.bodyMedium, color = color, modifier = Modifier.weight(1f),
            fontStyle = if (label == "Example") androidx.compose.ui.text.font.FontStyle.Italic else null,
        )
    }
}

/** "Edit" / "Done" pill for a screen or sheet header. */
@Composable
fun EditToggle(editing: Boolean, onToggle: () -> Unit) {
    com.maruf.bcsprostuti.ui.components.Stamp(
        if (editing) "Done" else "Edit", onClick = onToggle,
        color = if (editing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        container = if (editing) BcsTheme.colors.highlight else MaterialTheme.colorScheme.surfaceContainerLowest,
    )
}

/** Edit dialog pre-filled with the item's fields; delete asks once more. */
@Composable
fun EditItemDialog(t: EditTarget, onSave: (Map<String, String>) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val values = remember(t.ref) { androidx.compose.runtime.mutableStateMapOf<String, String>().apply { t.fields.forEach { put(it.key, it.value) } } }
    var confirmDelete by remember(t.ref) { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(t.deleteLabel + "?") },
            text = { Text("“${t.fields.firstOrNull()?.value.orEmpty()}” — are you sure?") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(t.deleteLabel, color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("No") } },
        )
        return
    }
    val ok = t.fields.filter { it.required }.all { values[it.key].orEmpty().isNotBlank() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                t.fields.forEach { f ->
                    OutlinedTextField(
                        values[f.key].orEmpty(), { values[f.key] = it }, label = { Text(f.label + if (f.required) " *" else "") },
                        placeholder = f.hint.takeIf { it.isNotBlank() }?.let { h -> { Text(h) } }, modifier = Modifier.fillMaxWidth(),
                    )
                }
                TextButton(onClick = { confirmDelete = true }, contentPadding = PaddingValues(0.dp)) {
                    Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error)
                    Text(" " + t.deleteLabel, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(values.toMap()) }, enabled = ok) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SheetHeader(title: String, sub: String?, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            sub?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        trailing()
    }
}

// ---------------- typed entries ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InputSheet(s: WSheet.Input, vm: WeeklyTodayViewModel) {
    val t = s.task
    val d = EntryKind.def(t.ref)
    val entries by vm.entries(t.id).collectAsState(initial = emptyList())
    var term by rememberSaveable { mutableStateOf("") }
    var answer by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var bulk by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var bulkText by rememberSaveable { mutableStateOf("") }
    val parsed = remember(bulkText, d.kind) { EntryParser.parse(bulkText, d.kind) }
    var confirmShort by remember { mutableStateOf(false) }
    val termFocus = remember { FocusRequester() }
    val open = t.status == TaskStatus.OPEN
    fun add() {
        if (term.isBlank() || answer.isBlank()) return
        vm.addEntry(t.id, term, answer, note); term = ""; answer = ""; note = ""
        runCatching { termFocus.requestFocus() }
    }
    if (confirmShort) AlertDialog(
        onDismissRequest = { confirmShort = false },
        title = { Text("Below today's target") },
        text = { Text("Target ${Bn.num(d.perDay)}, written ${Bn.num(entries.size)}. Finish anyway?") },
        confirmButton = { TextButton(onClick = { confirmShort = false; vm.complete(t.id) }) { Text("Finish") } },
        dismissButton = { TextButton(onClick = { confirmShort = false }) { Text("Write more") } },
    )
    LazyColumn(Modifier.imePadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            SheetHeader(Bn.task(t.title), "Write down what you memorized — Thursday's revision and Friday's exam are built from these.") {
                if (entries.isNotEmpty()) EditToggle(editing) { editing = !editing }
            }
        }
        if (open && t.ref in EntryKind.EXTRAS && entries.isEmpty()) item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("Swap today's extra topic?", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EntryKind.EXTRAS.filter { it != t.ref }.forEach { k ->
                        TextButton(onClick = { vm.swap(t, k) }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text(EntryKind.def(k).name) }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
            }
        }
        if (open) item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    androidx.compose.material3.FilterChip(selected = !bulk, onClick = { bulk = false }, label = { Text("One by one") })
                    androidx.compose.material3.FilterChip(selected = bulk, onClick = { bulk = true }, label = { Text("Paste many") })
                }
                if (!bulk) {
                    OutlinedTextField(term, { term = it }, label = { Text(d.termLabel + " *") }, singleLine = true,
                        placeholder = d.termHint.takeIf { it.isNotBlank() }?.let { h -> { Text(h) } },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth().focusRequester(termFocus))
                    OutlinedTextField(answer, { answer = it }, label = { Text(d.answerLabel + " *") }, singleLine = true,
                        placeholder = d.answerHint.takeIf { it.isNotBlank() }?.let { h -> { Text(h) } },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text(d.noteLabel) },
                        placeholder = d.noteHint.takeIf { it.isNotBlank() }?.let { h -> { Text(h) } }, modifier = Modifier.fillMaxWidth())
                } else {
                    Text(
                        "One per line: ${d.termLabel} | ${d.answerLabel} | ${d.noteLabel.substringBefore(" (")}" +
                            (d.termHint.takeIf { it.isNotBlank() }?.let { "\n" + "e.g. " + (when (d.kind) {
                                EntryKind.PREP -> "Abide by | মেনে চলা | We must abide by the rules."
                                EntryKind.BN_ORIGIN -> "আরবি : কলম, কিতাব, দুনিয়া"
                                else -> "term | answer | note"
                            }) } ?: ""),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(bulkText, { bulkText = it }, label = { Text("Paste here") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    if (parsed.bad.isNotEmpty()) Text("${Bn.num(parsed.bad.size)} lines not understood (need at least two parts separated by |): ${parsed.bad.first().take(40)}",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${Bn.num(entries.size)}/${Bn.num(d.perDay)} written", style = MaterialTheme.typography.labelLarge,
                        color = if (entries.size >= d.perDay) BcsTheme.colors.success else MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    if (!bulk) Button(onClick = ::add, enabled = term.isNotBlank() && answer.isNotBlank()) { Text("Add") }
                    else Button(onClick = { vm.addBulk(t.id, parsed.items); bulkText = "" }, enabled = parsed.items.isNotEmpty()) {
                        Text("Add (${Bn.num(parsed.items.size)})")
                    }
                }
            }
        }
        items(entries.reversed(), key = { it.id }) { e ->
            MemoItemView(
                MemoEntry(e.kind, e.term, e.answer, e.note, e.day, "entry:${e.id}"),
                Modifier.padding(horizontal = 14.dp),
                editing = editing, onEdit = { vm.openEdit("entry:${e.id}") },
            )
        }
        if (open) item {
            Column(Modifier.padding(20.dp)) {
                Button(
                    onClick = { if (entries.size >= d.perDay) vm.complete(t.id) else confirmShort = true },
                    enabled = entries.isNotEmpty(), modifier = Modifier.fillMaxWidth(),
                ) { Text("Done for today") }
                if (entries.isEmpty()) Text("Write at least one to finish.", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

// ---------------- stack drawer ----------------

/**
 * The week's stack as one page per day (swipe, or tap a day tab): you revise in the same 5-word / 20-idiom chunks you
 * learned them in instead of one long list. Opens on the task's own day. "Hide meanings" turns every page into a
 * recall test (tap a row to check); "Cards" runs flashcards for the day shown or the whole stack.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun StackSheet(s: WSheet.Stack, vm: WeeklyTodayViewModel) {
    val days = s.days
    val total = days.sumOf { it.items.size }
    var editing by rememberSaveable { mutableStateOf(false) }
    var covered by rememberSaveable { mutableStateOf(false) }
    var deck by remember { mutableStateOf<Pair<String, List<MemoEntry>>?>(null) }
    var info by remember { mutableStateOf(false) }
    deck?.let { (title, items) -> FlashcardDialog(title, items, onClose = { deck = null }) }
    if (info) AlertDialog(
        onDismissRequest = { info = false },
        title = { Text("How the weekly stack works") },
        text = { Text(STACK_INFO) },
        confirmButton = { TextButton(onClick = { info = false }) { Text("OK") } },
    )
    Column(Modifier.padding(bottom = 16.dp)) {
        SheetHeader(Bn.task(s.task.title), "This week: ${Bn.num(total)} items · swipe for other days · tap a word for details") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (total > 0) com.maruf.bcsprostuti.ui.components.Stamp("Cards (all)", onClick = { deck = Bn.task(s.task.title) to days.flatMap { it.items } })
                EditToggle(editing) { editing = !editing }
            }
        }
        if (days.isEmpty()) {
            Text("Nothing stacked yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp))
            return@Column
        }
        DayPager(
            days = days.map { DayPage(it.day, it.items, it.isToday) },
            initial = days.indexOfFirst { it.isToday }.coerceAtLeast(0),
            covered = covered, onCover = { covered = it }, editing = editing,
            onEdit = { r -> vm.openEdit(r) }, onCards = { title, items -> deck = title to items },
            modifier = Modifier.weight(1f, fill = false),
        )
        TextButton(onClick = { info = true }, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text("How the weekly stack works", style = MaterialTheme.typography.labelMedium)
        }
    }
}

const val STACK_INFO =
    "Saturday to Wednesday are stacking days: each day adds 5 new words, 20 idioms and the items you type. " +
        "Every day you revise today's new items first, then the earlier days of the week — swipe between the day pages. " +
        "Thursday is the Revision Hub for the whole week, and on Friday evening the memorizing exam covers everything " +
        "(−0.5 per wrong answer; wrong ones go to Mistakes). A new stack starts on Saturday."

data class DayPage(val day: Long, val items: List<MemoEntry>, val isToday: Boolean = false)

/**
 * Day tabs ("Day 1 · Sat · 5") + a swipeable page per day; shared by the stack drawer (scrolling pages, [lazyPages])
 * and the Revision Hub cards (plain pages inside the hub's own list). [onCover] null = no "Hide meanings" chip here.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun DayPager(
    days: List<DayPage>, initial: Int, covered: Boolean, editing: Boolean, onEdit: (String) -> Unit,
    modifier: Modifier = Modifier, onCover: ((Boolean) -> Unit)? = null, onCards: ((String, List<MemoEntry>) -> Unit)? = null,
    lazyPages: Boolean = true, padding: androidx.compose.ui.unit.Dp = 16.dp,
) {
    val cs = MaterialTheme.colorScheme
    val pager = androidx.compose.foundation.pager.rememberPagerState(initialPage = initial.coerceIn(0, (days.size - 1).coerceAtLeast(0))) { days.size }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun label(p: DayPage): String {
        val i = Week.studyIndex(p.day)
        return (if (i >= 0) "Day ${i + 1} · " else "") + Week.dayName(p.day).take(3)
    }
    Column(modifier) {
        androidx.compose.foundation.lazy.LazyRow(
            contentPadding = PaddingValues(horizontal = padding), horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(bottom = 6.dp),
        ) {
            items(days.size) { i ->
                val p = days[i]
                val sel = pager.currentPage == i
                com.maruf.bcsprostuti.ui.components.Stamp(
                    label(p) + " · ${Bn.num(p.items.size)}" + if (p.isToday) " ★" else "",
                    onClick = { scope.launch { pager.animateScrollToPage(i) } },
                    color = if (sel) cs.onPrimary else cs.onSurface,
                    container = if (sel) cs.primary else cs.surfaceContainerLowest,
                )
            }
        }
        val page = days.getOrNull(pager.currentPage)
        if (onCover != null || onCards != null) Row(Modifier.padding(horizontal = padding).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (onCover != null) androidx.compose.material3.FilterChip(
                selected = covered, onClick = { onCover(!covered) },
                label = { Text(if (covered) "Meanings hidden · tap a row" else "Hide meanings") },
            )
            Spacer(Modifier.weight(1f))
            if (onCards != null && page != null && page.items.isNotEmpty()) com.maruf.bcsprostuti.ui.components.Stamp(
                "Cards · ${label(page).substringAfterLast("· ")}", onClick = { onCards(label(page), page.items) },
            )
        }
        androidx.compose.foundation.pager.HorizontalPager(
            state = pager, verticalAlignment = Alignment.Top,
            // weight only inside a bounded sheet; in the hub's list (unbounded height) the page sizes itself
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).let { if (lazyPages) it.weight(1f, fill = false) else it },
        ) { i ->
            val p = days[i]
            val pad = (padding - 2.dp).coerceAtLeast(0.dp)
            @Composable fun row(m: MemoEntry) = MemoItemView(
                m, editing = editing, covered = covered, onEdit = m.ref.takeIf { it.isNotBlank() }?.let { r -> { onEdit(r) } },
            )
            when {
                p.items.isEmpty() -> Text("Nothing on this day.", color = cs.onSurfaceVariant, modifier = Modifier.padding(20.dp))
                lazyPages -> LazyColumn(contentPadding = PaddingValues(horizontal = pad)) {
                    items(p.items, key = { it.ref.ifBlank { it.term } + "@" + it.day }) { m -> row(m) }
                }
                else -> Column(Modifier.padding(horizontal = pad)) { p.items.forEach { m -> row(m) } }
            }
        }
    }
}

// ---------------- questions ----------------

@Composable
fun QuestionsList(title: String, questions: List<QuizQuestion>, onAnswer: (QuizQuestion, String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
        item { SheetHeader(title, "${Bn.num(questions.size)} questions · tap an option to see right/wrong and the explanation · wrong ones go to Mistakes") }
        items(questions, key = { it.key }) { q ->
            McqCard(
                question = q.question, options = q.options, answer = q.answer, explanation = q.explanation,
                header = q.source, footer = q.answerSource, onAnswer = { chosen, _ -> onAnswer(q, chosen) },
            )
        }
    }
}

@Composable
private fun PromptsSheet(s: WSheet.Prompts, vm: WeeklyTodayViewModel) {
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
        item { SheetHeader("Today's 5 mistakes", "You got these wrong before — answer again. A right answer pushes the next review back.") }
        items(s.items, key = { it.id }) { m ->
            val q = QuizBuilder.fromMistake(m)
            McqCard(
                question = q.question, options = q.options, answer = q.answer, explanation = q.explanation,
                header = (if (m.id in s.answered) "✓ Answered today · " else "") + com.maruf.bcsprostuti.content.SubjectNames.en(m.subject), footer = m.source,
                onAnswer = { chosen, _ -> vm.answerPrompt(m, chosen) },
            )
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun ReadNoteSheet(s: WSheet.ReadNote, vm: WeeklyTodayViewModel) {
    val notes by vm.observeSubjectNotes(s.subjectId).collectAsState(initial = emptyList())
    val subjectName = com.maruf.bcsprostuti.content.SubjectNames.en(s.subjectId)
    val streamName = Reading.STREAM_NAMES[s.stream]
    var editingNote by remember(s.task.id) { mutableStateOf<com.maruf.bcsprostuti.notes.SubjectNote?>(null) }
    var title by rememberSaveable(s.task.id) { mutableStateOf("") }
    var body by rememberSaveable(s.task.id) { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf<com.maruf.bcsprostuti.notes.SubjectNote?>(null) }

    confirmDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete note?") },
            text = { Text("Remove this note from $subjectName?") },
            confirmButton = {
                TextButton(onClick = {
                    val id = target.id
                    confirmDelete = null
                    if (editingNote?.id == id) { editingNote = null; title = ""; body = "" }
                    vm.deleteSubjectNote(id)
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }

    LazyColumn(Modifier.imePadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            SheetHeader(
                subjectName,
                buildString {
                    if (!streamName.isNullOrBlank()) append(streamName)
                    if (s.chapterTitle.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(s.chapterTitle)
                    }
                }.ifBlank { "Write what you learnt or important information" },
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Topic / heading (optional)") },
                    placeholder = if (s.chapterTitle.isNotBlank()) { { Text(s.chapterTitle) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("What I learnt / important info *") },
                    placeholder = { Text("Write key points, formulas, dates, rules or summaries…") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (editingNote != null) {
                        TextButton(onClick = { editingNote = null; title = ""; body = "" }) { Text("Cancel") }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            val cur = editingNote
                            vm.saveSubjectNote(
                                id = cur?.id.orEmpty(),
                                subjectId = s.subjectId,
                                stream = cur?.stream ?: s.stream,
                                chapter = cur?.chapter ?: s.chapterTitle,
                                title = title,
                                body = body,
                                day = cur?.day ?: s.task.createdDay,
                            )
                            editingNote = null; title = ""; body = ""
                        },
                        enabled = body.isNotBlank(),
                    ) { Text(if (editingNote == null) "Save note" else "Update note") }
                }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
            }
        }
        if (notes.isEmpty()) {
            item {
                Text(
                    "No notes for $subjectName yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        } else {
            items(notes, key = { it.id }) { n ->
                SubjectNoteCard(
                    note = n,
                    onEdit = { editingNote = n; title = n.title; body = n.body },
                    onDelete = { confirmDelete = n },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
fun SubjectNoteCard(
    note: com.maruf.bcsprostuti.notes.SubjectNote,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    showSubject: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    if (showSubject) {
                        Text(
                            com.maruf.bcsprostuti.content.SubjectNames.en(note.subjectId),
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.primary,
                        )
                    }
                    if (note.title.isNotBlank()) {
                        Text(note.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                    } else if (note.chapter.isNotBlank()) {
                        Text(note.chapter, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                    }
                    val meta = buildList {
                        Reading.STREAM_NAMES[note.stream]?.let { add(it) }
                        if (note.chapter.isNotBlank() && note.title.isNotBlank()) add(note.chapter)
                        if (note.day > 0L) add(Bn.dateShort(java.time.LocalDate.ofEpochDay(note.day)))
                    }.joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(meta, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
                TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Edit") }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Delete note", tint = cs.error) }
            }
            Text(note.body, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
        }
    }
}

@Composable
fun WeekPdfDialog(
    weekStart: Long,
    typedCount: Int,
    allCount: Int,
    onPickScope: (includeAll: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sat = java.time.LocalDate.ofEpochDay(weekStart)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Download week PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Week of ${Bn.date(sat)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("Choose what to include in the PDF:", style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = { onPickScope(false) },
                    enabled = typedCount > 0,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("My typed inputs (${Bn.num(typedCount)})") }
                androidx.compose.material3.OutlinedButton(
                    onClick = { onPickScope(true) },
                    enabled = allCount > 0,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("All memorizing items (${Bn.num(allCount)})") }
                if (typedCount == 0 && allCount == 0) {
                    Text(
                        "Nothing recorded for this week yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}



// ---------------- memorized list behind a counter chip ----------------

/** Tap a counter chip (Words 40, Idioms 108, Prep 68 …): everything memorized of that kind, searchable. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearnedSheet(s: WSheet.Learned, vm: WeeklyTodayViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable { mutableStateOf(false) }
    var covered by rememberSaveable { mutableStateOf(false) }
    var deck by remember { mutableStateOf<Pair<String, List<MemoEntry>>?>(null) }
    deck?.let { (title, items) -> FlashcardDialog(title, items, onClose = { deck = null }) }
    val shown = remember(s.items, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) s.items
        else s.items.filter { m -> (listOf(m.term, m.answer, m.extra) + m.rows.map { it.text }).any { it.lowercase().contains(q) } }
    }
    LazyColumn(Modifier.imePadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            SheetHeader(s.title, "${Bn.num(s.items.size)} memorized · newest first · tap an item for details") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (shown.isNotEmpty()) com.maruf.bcsprostuti.ui.components.Stamp("Cards", onClick = { deck = s.title to shown })
                    if (s.items.isNotEmpty()) EditToggle(editing) { editing = !editing }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(query, { query = it }, singleLine = true, label = { Text("Search") }, modifier = Modifier.fillMaxWidth())
                androidx.compose.material3.FilterChip(
                    selected = covered, onClick = { covered = !covered },
                    label = { Text(if (covered) "Meanings hidden · tap a row to check" else "Hide meanings (test yourself)") },
                )
            }
        }
        if (shown.isEmpty()) item {
            Text(if (s.items.isEmpty()) "Nothing here yet — items appear once you finish their task." else "No matches.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp))
        }
        items(shown, key = { it.ref }) { m ->
            MemoItemView(m, Modifier.padding(horizontal = 14.dp), editing = editing, covered = covered,
                onEdit = m.ref.takeIf { it.isNotBlank() }?.let { r -> { vm.openEdit(r) } })
        }
    }
}

// ---------------- idioms typed in by hand ----------------

/** Add the remaining idioms yourself: one by one or pasted; repeats (of the built-in list, earlier additions or inside the paste) are skipped. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddIdiomsSheet(s: WSheet.AddIdioms, vm: WeeklyTodayViewModel) {
    var bulk by rememberSaveable { mutableStateOf(true) }
    var idiom by rememberSaveable { mutableStateOf("") }
    var bn by rememberSaveable { mutableStateOf("") }
    var en by rememberSaveable { mutableStateOf("") }
    var text by rememberSaveable { mutableStateOf("") }
    val parsed = remember(text) { EntryParser.parse(text) }
    val lines = if (bulk) parsed.items
    else if (idiom.isBlank() || bn.isBlank()) emptyList() else listOf(EntryParser.Line(idiom.trim(), bn.trim(), en.trim()))
    val split = remember(lines, s.pool.keys) { IdiomPool.split(s.pool.keys, lines) }
    val cs = MaterialTheme.colorScheme
    LazyColumn(Modifier.imePadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            SheetHeader(
                "Add idioms",
                "${Bn.num(s.pool.total)} in your list · ${Bn.num(s.pool.memorized)} memorized · ${Bn.num(s.pool.total - s.pool.memorized)} still to learn",
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    androidx.compose.material3.FilterChip(selected = bulk, onClick = { bulk = true }, label = { Text("Paste many") })
                    androidx.compose.material3.FilterChip(selected = !bulk, onClick = { bulk = false }, label = { Text("One by one") })
                }
                if (bulk) {
                    Text("One per line: idiom | বাংলা অর্থ | English meaning · Ex: example\ne.g. A bed of roses | সুখ-স্বাচ্ছন্দ্যপূর্ণ জীবন। | A life of joy · Ex: Life is not a bed of roses.",
                        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    OutlinedTextField(text, { text = it }, label = { Text("Paste here") }, minLines = 6, modifier = Modifier.fillMaxWidth())
                    if (parsed.bad.isNotEmpty()) Text("${Bn.num(parsed.bad.size)} lines not understood (need idiom | meaning): ${parsed.bad.first().take(40)}",
                        style = MaterialTheme.typography.labelSmall, color = cs.error)
                } else {
                    OutlinedTextField(idiom, { idiom = it }, label = { Text("Idiom / phrase *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(bn, { bn = it }, label = { Text("বাংলা অর্থ *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(en, { en = it }, label = { Text("English meaning · Ex: example (optional)") }, modifier = Modifier.fillMaxWidth())
                }
                if (lines.isNotEmpty()) {
                    Text("${Bn.num(split.fresh.size)} new · ${Bn.num(split.duplicates.size)} already in your list",
                        style = MaterialTheme.typography.labelLarge, color = if (split.fresh.isNotEmpty()) BcsTheme.colors.success else cs.error)
                    if (split.duplicates.isNotEmpty()) Text("Skipped: " + split.duplicates.take(6).joinToString(", ") { it.term } + if (split.duplicates.size > 6) " …" else "",
                        style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
                Button(
                    onClick = { vm.addIdioms(lines); text = ""; idiom = ""; bn = ""; en = "" },
                    enabled = split.fresh.isNotEmpty(), modifier = Modifier.fillMaxWidth(),
                ) { Text("Add ${Bn.num(split.fresh.size)} idioms") }
                if (s.lastAdded > 0 || s.lastSkipped.isNotEmpty()) Text(
                    "Last time: ${Bn.num(s.lastAdded)} added" + if (s.lastSkipped.isNotEmpty()) " · skipped ${Bn.num(s.lastSkipped.size)}: " + s.lastSkipped.take(6).joinToString(", ") else "",
                    style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant,
                )
                Text("New idioms are added after the existing ones, so the daily 15 carries on where it stopped.", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
        }
    }
}