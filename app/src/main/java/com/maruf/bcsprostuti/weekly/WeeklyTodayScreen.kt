package com.maruf.bcsprostuti.weekly

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.ui.theme.BcsTheme
import com.maruf.bcsprostuti.ui.components.PosterCard
import com.maruf.bcsprostuti.ui.components.Stamp
import androidx.compose.foundation.background
import androidx.compose.runtime.setValue

/** আজ for the weekly-stack routine: status bar, অসমাপ্ত banner, phase card, memorizing + reading cards, drawers. */
@Composable
fun WeeklyTodayScreen(
    vm: WeeklyTodayViewModel,
    onOpenRevision: (Long) -> Unit,
    onOpenEntries: () -> Unit = {},
    onStartExam: (Long) -> Unit,
    onStartReview: (Long) -> Unit,
    setupCard: @Composable () -> Unit = {},
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val preview by vm.preview.collectAsStateWithLifecycle()
    var info by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var calendar by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val sheet by vm.sheet.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snack.showSnackbar(Bn.show(it)); vm.messageShown() } }
    val context = androidx.compose.ui.platform.LocalContext.current
    val pdfCounts by vm.pdfCounts.collectAsStateWithLifecycle()
    var pendingPdfWeek by remember { mutableStateOf(0L) }
    var pendingPdfAll by remember { mutableStateOf(false) }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let { vm.exportWeekPdf(context, it, pendingPdfWeek, pendingPdfAll) }
    }
    pdfCounts?.let { (weekStart, typedCount, allCount) ->
        WeekPdfDialog(
            weekStart = weekStart,
            typedCount = typedCount,
            allCount = allCount,
            onPickScope = { includeAll ->
                vm.dismissWeekPdf()
                pendingPdfWeek = weekStart
                pendingPdfAll = includeAll
                pdfLauncher.launch(WeeklyPdfExporter.defaultFileName(weekStart, includeAll))
            },
            onDismiss = vm::dismissWeekPdf,
        )
    }
    val u = ui ?: return

    Box {
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { StatusBar(u, onPrompts = vm::openPrompts, onCounter = vm::openLearned) }
            item { WeekStrip(u, preview?.day, onDay = vm::previewDay, onMonth = { calendar = true }) }
            preview?.let { pv ->
                item { DayPreviewCard(pv, onBack = vm::backToToday) }
                return@LazyColumn
            }
            item { setupCard() }
            if (u.waiting) {
                item { StartCard(onToday = { vm.start(0) }, onSaturday = { vm.start(-1) }) }
                return@LazyColumn
            }
            item { StackStrip(u, onViewAll = { onOpenRevision(u.weekStart) }, onInfo = { info = true }) }
            if (u.backlog.isNotEmpty()) item {
                BacklogBanner(u, vm, onStartExam, onOpenRevision, onStartReview)
            }
            if (u.hero != null) item { PhaseCard(u, vm, onOpenRevision, onStartExam) }
            if (u.memorize.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { SectionTitle("Memorize", "Today's new items — stacked with earlier days until Wednesday") }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SmallAction("Add idioms") { vm.openAddIdioms() }
                            SmallAction("My entries", onOpenEntries)
                        }
                    }
                }
                u.memorize.forEach { r -> item(key = r.task.id) { TaskCard(r, vm, onOpenRevision, onStartExam, onStartReview) } }
            }
            if (u.reading.isNotEmpty()) {
                item { SectionTitle("Reading", "This week's subject — today's sub-indexes") }
                u.reading.forEach { r -> item(key = r.task.id) { TaskCard(r, vm, onOpenRevision, onStartExam, onStartReview, noteCount = u.readNoteCount(r.task)) } }
            }
            if (u.others.isNotEmpty()) {
                item { SectionTitle("Optional", null) }
                u.others.forEach { r -> item(key = r.task.id) { TaskCard(r, vm, onOpenRevision, onStartExam, onStartReview) } }
            }
            if (u.allDone) item { DoneCard() }
            item { Spacer(Modifier.height(24.dp)) }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter))
    }
    sheet?.let { WeeklySheet(it, vm) }
    val cards by vm.cards.collectAsStateWithLifecycle()
    cards?.let { (title, items) -> FlashcardDialog(title, items, onClose = vm::closeCards) }
    if (info) CycleInfoSheet(onDismiss = { info = false })
    if (calendar) MonthCalendarDialog(u.day, onPick = { calendar = false; vm.previewDay(it) }, onDismiss = { calendar = false })
}

// ---------------- status bar ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusBar(u: WeeklyUi, onPrompts: () -> Unit, onCounter: (String, String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Week.dayName(u.day), style = MaterialTheme.typography.headlineLarge, color = cs.onSurface)
                Text(Bn.date(u.date), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
            BadgedBox(badge = { if (u.promptsOpen > 0) Badge { Text(Bn.num(u.promptsOpen)) } }) {
                IconButton(onClick = onPrompts) { Icon(Icons.Filled.Notifications, contentDescription = "Today's 5 mistakes", tint = cs.primary) }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Stamp(Week.phaseLabel(u.day), color = cs.onPrimaryContainer, container = cs.primaryContainer)
            u.examDaysLeft?.takeIf { it >= 0 }?.let { Stamp("Exam in $it days", color = cs.primary) }
            Stamp("Streak ${u.counters.streak}")
        }
        if (u.total > 0) Row(verticalAlignment = Alignment.CenterVertically) {
            LinearProgressIndicator(
                progress = { u.done.toFloat() / u.total },
                modifier = Modifier.weight(1f).height(8.dp), color = cs.primary, trackColor = cs.surfaceContainer,
            )
            Spacer(Modifier.width(10.dp))
            Stamp("${u.done}/${u.total}")
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val k = u.counters
            // every counter opens the list of what you memorized
            Stamp("Words ${k.vocab}", onClick = { onCounter("vocab", "Words") })
            Stamp("Idioms ${k.idioms}", onClick = { onCounter("idiom", "Idioms") })
            EntryKind.ALL.forEach { d ->
                val n = k.byKind[d.kind] ?: 0
                if (n > 0 || d.kind in EntryKind.DAILY) Stamp("${d.chip.ifBlank { d.name }} $n", onClick = { onCounter(d.kind, d.name) })
            }
            Stamp("Chapters ${k.chapters}")
        }
    }
}

/** Sat–Fri strip with status dots; tap a day to preview it, tap the month to open the calendar. */
@Composable
private fun WeekStrip(u: WeeklyUi, selected: Long?, onDay: (Long) -> Unit, onMonth: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bc = BcsTheme.colors
    PosterCard(contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp), shadow = null) {
        Text(Bn.monthYear(java.time.LocalDate.ofEpochDay(selected ?: u.day)) + " ▾", style = MaterialTheme.typography.labelLarge,
            color = cs.secondary, modifier = Modifier.padding(start = 6.dp, bottom = 4.dp).clickable(onClick = onMonth))
        Row(Modifier.fillMaxWidth()) {
            u.week.forEach { cell ->
                val date = java.time.LocalDate.ofEpochDay(cell.day)
                val isSel = (selected ?: u.day) == cell.day
                Column(
                    Modifier.weight(1f).clickable { onDay(cell.day) }.padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(Bn.weekdayShort(date.dayOfWeek), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when { isSel -> cs.onSurface; cell.day == u.day -> bc.highlight; else -> androidx.compose.ui.graphics.Color.Transparent },
                        border = if (cell.day == u.day) BorderStroke(1.dp, bc.ink) else null,
                    ) {
                        Text("${date.dayOfMonth}", style = MaterialTheme.typography.titleSmall, color = if (isSel) cs.surface else cs.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp))
                    }
                    val dot = when (cell.status) {
                        DayStatus.DONE -> bc.success
                        DayStatus.PARTIAL -> bc.amber
                        DayStatus.MISSED -> bc.red
                        DayStatus.TODAY -> cs.primary
                        else -> cs.outlineVariant
                    }
                    Box(Modifier.padding(top = 3.dp).size(6.dp).background(dot, CircleShape))
                }
            }
        }
    }
}

/**
 * The one-line replacement for the old stacking explainer card: "Weekly Stack · Day 3 of 5" with five segments.
 * Tapping the label explains the week (no "?" button); "View all →" opens the week's items.
 */
@Composable
private fun StackStrip(u: WeeklyUi, onViewAll: () -> Unit, onInfo: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val filled = when (u.phase) {
        Phase.STUDY -> Week.studyIndex(u.day) + 1
        else -> 5
    }
    val label = when (u.phase) {
        Phase.STUDY -> "Weekly Stack · Day $filled of 5"
        Phase.REVISION -> "Revision day · whole week"
        Phase.FRIDAY -> "Friday · exam opens 6 PM"
    }
    Surface(shape = RoundedCornerShape(8.dp), color = BcsTheme.colors.highlight, border = BorderStroke(1.5.dp, BcsTheme.colors.ink)) {
        Row(Modifier.padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.weight(1f).clickable(onClick = onInfo).padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(5) { i ->
                        Surface(
                            color = if (i < filled) cs.primary else cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, BcsTheme.colors.ink.copy(alpha = 0.6f)), shape = RoundedCornerShape(2.dp),
                            modifier = Modifier.size(width = 22.dp, height = 6.dp),
                        ) {}
                    }
                }
            }
            TextButton(onClick = onViewAll) { Text("View all →") }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun CycleInfoSheet(onDismiss: () -> Unit) {
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("How the week works", style = MaterialTheme.typography.titleLarge)
            Text("Sat–Wed · Stack: each day's new words, idioms, prepositions, one-word substitutions, synonyms, antonyms, technical terms and one extra topic are added to the earlier days' pile until Wednesday.")
            Text("Thu · Revise: the Revision Hub groups the whole week by subject, with Flashcards and matching MCQs.")
            Text("Fri night · Exam: one MCQ per memorized item, −0.5 per wrong. Saturday's tasks unlock after it.")
            Text("Unfinished tasks always come first — today's tasks unlock once they are cleared.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun MonthCalendarDialog(today: Long, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val state = androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = today * 86_400_000L)
    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { onPick(it / 86_400_000L) } ?: onDismiss() }) { Text("Go") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) { androidx.compose.material3.DatePicker(state) }
}

/** A day picked in the strip / calendar: its tasks (past) or the weekly plan for it (future). */
@Composable
private fun DayPreviewCard(pv: DayPreview, onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val date = java.time.LocalDate.ofEpochDay(pv.day)
    PosterCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Bn.dateWithDay(date), style = MaterialTheme.typography.titleMedium)
                Text(Week.phaseLabel(pv.day), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            }
            Stamp("Back to Today", color = cs.primary, onClick = onBack)
        }
        Spacer(Modifier.height(8.dp))
        if (pv.tasks.isNotEmpty()) pv.tasks.forEach { t ->
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                Text(if (t.status == com.maruf.bcsprostuti.data.TaskStatus.DONE) "✓ " else "○ ",
                    color = if (t.status == com.maruf.bcsprostuti.data.TaskStatus.DONE) BcsTheme.colors.success else cs.outline)
                Column {
                    Text(Bn.task(t.title), style = MaterialTheme.typography.bodyMedium)
                    if (t.subtitle.isNotBlank()) Text(Bn.task(t.subtitle), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2)
                }
            }
        } else {
            Text("Planned", style = MaterialTheme.typography.labelLarge, color = cs.secondary)
            pv.plan.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun Chip(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
private fun SectionTitle(title: String, sub: String?) {
    Column(Modifier.padding(top = 6.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        sub?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

// ---------------- banners & phase card ----------------

@Composable
private fun BacklogBanner(u: WeeklyUi, vm: WeeklyTodayViewModel, onStartExam: (Long) -> Unit, onOpenRevision: (Long) -> Unit, onStartReview: (Long) -> Unit) {
    val c = BcsTheme.colors
    Surface(shape = RoundedCornerShape(20.dp), color = c.orange.copy(alpha = 0.10f), border = BorderStroke(1.5.dp, c.orange.copy(alpha = 0.55f))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Unfinished: ${Bn.num(u.backlog.size)}", style = MaterialTheme.typography.titleMedium, color = c.orange)
            Text("Clear these first — then today's tasks unlock.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            u.backlog.forEach { r -> TaskCard(r, vm, onOpenRevision, onStartExam, onStartReview, late = true, noteCount = if (r.task.type == WType.READ) u.readNoteCount(r.task) else 0) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhaseCard(u: WeeklyUi, vm: WeeklyTodayViewModel, onOpenRevision: (Long) -> Unit, onStartExam: (Long) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val hero = u.hero
    Surface(shape = RoundedCornerShape(20.dp), color = cs.primaryContainer.copy(alpha = 0.55f)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                hero?.task?.type == WType.EXAM -> {
                    Text("Memorizing Exam", style = MaterialTheme.typography.titleLarge, color = cs.onPrimaryContainer)
                    Text("One MCQ for every item memorized this week (BCS / Petrobangla / BCIC style) · −0.5 per wrong",
                        style = MaterialTheme.typography.bodyMedium, color = cs.onPrimaryContainer)
                    if (hero.done) Text("✓ Exam taken", color = BcsTheme.colors.success, style = MaterialTheme.typography.titleSmall)
                    else if (u.examOpen && !hero.locked) Button(onClick = { onStartExam(hero.task.id) }) { Text("Start exam") }
                    else Text(if (hero.locked) "Clear unfinished tasks first" else "Opens Friday 6 PM · take it before Saturday's tasks",
                        style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                }
                hero?.task?.type == WType.REVISION -> {
                    Text("Thursday Revision Hub", style = MaterialTheme.typography.titleLarge, color = cs.onPrimaryContainer)
                    Text("Everything memorized since Saturday, grouped by subject and topic, with matching MCQs.", style = MaterialTheme.typography.bodyMedium, color = cs.onPrimaryContainer)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onOpenRevision(u.weekStart) }, enabled = !hero.locked) { Text("Open Revision Hub") }
                        OutlinedButton(onClick = { vm.requestWeekPdf(u.weekStart) }) { Text("Download PDF") }
                        if (!hero.done) OutlinedButton(onClick = { vm.toggle(hero) }) { Text("Revision done") }
                        else Text("✓ Done", color = BcsTheme.colors.success, modifier = Modifier.align(Alignment.CenterVertically))
                    }
                }
                u.phase == Phase.FRIDAY -> {
                    Text("Friday", style = MaterialTheme.typography.titleLarge, color = cs.onPrimaryContainer)
                    Text("Clear unfinished tasks by day; the memorizing exam opens in the evening.", style = MaterialTheme.typography.bodyMedium, color = cs.onPrimaryContainer)
                }
                else -> {
                    Text("Stacking day", style = MaterialTheme.typography.titleLarge, color = cs.onPrimaryContainer)
                    Text("Each day's new items stack until Wednesday — Thursday revision, Friday night exam.",
                        style = MaterialTheme.typography.bodyMedium, color = cs.onPrimaryContainer)
                    TextButton(onClick = { onOpenRevision(u.weekStart) }, contentPadding = PaddingValues(0.dp)) { Text("View all this week") }
                }
            }
        }
    }
}

@Composable
private fun StartCard(onToday: () -> Unit, onSaturday: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceContainerLowest, border = BorderStroke(1.dp, cs.outlineVariant)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Weekly routine", style = MaterialTheme.typography.titleLarge)
            Text("Sat–Wed: 5 words, 15 idioms, 10 prepositions, 10 one-word substitutions, synonyms, antonyms and technical terms a day plus one extra topic — stacked until Wednesday. " +
                "Thursday revision, Friday night memorizing exam. Plus one subject's reading each week.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onToday) { Text("Start today") }
                OutlinedButton(onClick = onSaturday) { Text("From Saturday") }
            }
        }
    }
}

@Composable
private fun DoneCard() {
    val c = BcsTheme.colors
    Surface(shape = RoundedCornerShape(20.dp), color = c.success.copy(alpha = 0.10f)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CheckCircle, null, tint = c.success)
            Spacer(Modifier.width(10.dp))
            Text("All done for today. Great work!", style = MaterialTheme.typography.titleMedium, color = c.success)
        }
    }
}

// ---------------- task card ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskCard(
    r: WRow, vm: WeeklyTodayViewModel, onOpenRevision: (Long) -> Unit, onStartExam: (Long) -> Unit, onStartReview: (Long) -> Unit,
    late: Boolean = false,
    noteCount: Int = 0,
) {
    val cs = MaterialTheme.colorScheme
    val t = r.task
    val open = { when (t.type) {
        WType.INPUT -> vm.openInput(t)
        WType.VOCAB, WType.IDIOM -> vm.openStack(t)
        WType.REVISION -> onOpenRevision(t.ref.toLongOrNull() ?: Week.start(t.createdDay))
        WType.EXAM -> onStartExam(t.id)
        WType.READ -> vm.toggle(r)
        else -> if (t.type == com.maruf.bcsprostuti.plan.TaskType.REVIEW) onStartReview(t.id) else vm.toggle(r)
    } }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (r.done) cs.surfaceContainer else cs.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, if (late) BcsTheme.colors.orange else if (r.done) cs.outlineVariant else BcsTheme.colors.ink),
        modifier = Modifier.fillMaxWidth().alpha(if (r.locked) 0.55f else 1f).clickable(enabled = !r.locked) { open() },
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            CheckDot(r) { vm.toggle(r) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(Bn.task(t.title), style = MaterialTheme.typography.titleSmall, color = if (r.done) cs.onSurfaceVariant else cs.onSurface)
                if (t.subtitle.isNotBlank()) Text(Bn.task(t.subtitle), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (late) Tag("${Bn.num(r.age)}d late", BcsTheme.colors.orange)
                    if (t.type == WType.INPUT) Tag("Written ${Bn.num(r.entries)}/${Bn.num(r.target)}", if (r.entries >= r.target) BcsTheme.colors.success else cs.primary)
                    if (t.type == WType.VOCAB || t.type == WType.IDIOM) Tag("${Bn.num(r.target)} today + stack", cs.primary)
                    if (r.locked) Tag("Unlocks after unfinished", cs.outline)
                }
                if (!r.locked) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    when (t.type) {
                        WType.INPUT -> SmallAction("Write") { vm.openInput(t) }
                        WType.VOCAB, WType.IDIOM -> SmallAction("Stack") { vm.openStack(t) }
                        WType.READ -> SmallAction(if (noteCount > 0) "Notes (${Bn.num(noteCount)})" else "Note") { vm.openReadNote(t) }
                        else -> {}
                    }
                    if (t.type in setOf(WType.VOCAB, WType.IDIOM, WType.INPUT)) SmallAction("Cards") { vm.openCards(t) }
                    if (t.type in setOf(WType.VOCAB, WType.IDIOM, WType.INPUT, WType.READ, WType.REVISION)) SmallAction("Questions") { vm.openQuestions(t) }
                }
            }
            if (r.locked) Icon(Icons.Filled.Lock, contentDescription = null, tint = cs.outline, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun CheckDot(r: WRow, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val c = BcsTheme.colors
    Surface(
        shape = CircleShape, color = if (r.done) c.success else Color.Transparent,
        border = BorderStroke(2.dp, if (r.done) c.success else cs.outline), modifier = Modifier.size(26.dp).clickable(onClick = onClick),
    ) {
        if (r.done) Box(contentAlignment = Alignment.Center) { Text("✓", color = cs.surface, style = MaterialTheme.typography.labelLarge) }
    }
}

@Composable
private fun Tag(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.10f)) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}

@Composable
internal fun SmallAction(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp), modifier = Modifier.height(32.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}