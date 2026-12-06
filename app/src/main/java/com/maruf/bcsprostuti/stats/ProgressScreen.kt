package com.maruf.bcsprostuti.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.plan.Tracks
import com.maruf.bcsprostuti.ui.components.ScreenHeader
import com.maruf.bcsprostuti.ui.components.StitchCard
import com.maruf.bcsprostuti.ui.theme.BcsTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate

data class SubjectProgress(val name: String, val marks: Int, val nextChapter: Int, val totalChapters: Int)

data class ProgressUi(
    val today: Long,
    val firstDay: Long,
    val records: Map<Long, DayRecord>,
    val week: Pair<Int, Int>,
    val month: Pair<Int, Int>,
    val streak: Int,
    val best: Int,
    val subjects: List<SubjectProgress>,
    val daily: List<Float?>,
    val dailyLabels: List<String>,
    /** (days done in the main slot, total days) while a routine is active. */
    val routine: Triple<String, Int, Int>? = null,
)

class ProgressViewModel(c: AppContainer) : ViewModel() {
    val ui: StateFlow<ProgressUi?> = combine(
        c.db.dayPlans().observeAll(),
        c.db.tracks().observeAll(),
        c.db.content().observeBookChapters(),
        c.config.config,
        c.settings.knobs,
    ) { plans, tracks, chapters, cfg, _ ->
        val today = c.plan.today()
        val records = HashMap<Long, DayRecord>()
        plans.forEach { p -> records[p.day] = DayRecord(p.day, p.total, p.done, p.mandatoryTotal, p.mandatoryDone) }
        records[today] = c.plan.record(today)
        val first = plans.minOfOrNull { it.day } ?: today
        val trackMap = tracks.associateBy { it.trackKey }
        val chapterCount = chapters.groupBy { it.subjectId }.mapValues { it.value.size }
        val subjects = (listOf(cfg.bangladeshSubject) + cfg.flexibleSubjects).mapNotNull { id ->
            cfg.subject(id)?.let { s ->
                SubjectProgress(s.name, s.marks, (trackMap[Tracks.subject(id)]?.cursor ?: 0), chapterCount[id] ?: 0)
            }
        }
        val window = 30
        val from = maxOf(first, today - window + 1)
        val days = (from..today).toList()
        val daily = days.map { d -> records[d]?.takeIf { it.total > 0 }?.percent?.toFloat() }
        val labels = days.map { Bn.dateShort(LocalDate.ofEpochDay(it)) }
        val routine = c.plan.routinePosition()?.let { (plan, idx) -> Triple(plan.doc.name, idx, plan.size) }
        ProgressUi(
            daily = daily, dailyLabels = labels, routine = routine,
            today = today, firstDay = first, records = records,
            week = Stats.consistency(records, today, first, 7),
            month = Stats.consistency(records, today, first, 30),
            streak = Stats.streak(records, today, first),
            best = Stats.bestStreak(records, first, today),
            subjects = subjects,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun ProgressScreen(vm: ProgressViewModel) {
    val state by vm.ui.collectAsStateWithLifecycle()
    val ui = state ?: return
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { ScreenHeader("Progress", "One bad day isn't a lost streak") }
        item {
            StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("Consistency", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                ConsistencyLine(Bn.show("Last 7 days"), ui.week)
                ConsistencyLine(Bn.show("Last 30 days"), ui.month)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Current streak: ${Bn.num(ui.streak)} days   ·   best: ${Bn.num(ui.best)} days",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    "Missing one day keeps the streak; two in a row restart it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("Progress trend", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Text(Bn.show("Share of tasks done each day (last 30 days)"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                com.maruf.bcsprostuti.ui.components.LineChart(
                    values = ui.daily,
                    labels = ui.dailyLabels,
                    average = com.maruf.bcsprostuti.ui.components.movingAverage(ui.daily, 7),
                    legend = "Daily %" to Bn.show("7-day average"),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                ui.routine?.let { (name, done, total) ->
                    Spacer(Modifier.height(12.dp))
                    Text("Routine: round ${Bn.num(done / total + 1)} · Day ${Bn.num(done % total + 1)}", style = MaterialTheme.typography.titleSmall)
                    LinearProgressIndicator(progress = { (done % total).toFloat() / total }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
            }
        }
        item { CalendarCard(ui) }
        item {
            Text(
                "Chapters by subject",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 4.dp),
            )
        }
        items(ui.subjects) { s -> SubjectRow(s) }
    }
}

@Composable
private fun ConsistencyLine(label: String, v: Pair<Int, Int>) {
    val (c, n) = v
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            if (n == 0) "—" else "${Bn.num(c)} of ${Bn.num(n)} days",
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

@Composable
private fun CalendarCard(ui: ProgressUi) {
    val todayDate = LocalDate.ofEpochDay(ui.today)
    var month by remember { mutableStateOf(todayDate.withDayOfMonth(1)) }
    var selected by remember { mutableStateOf<Long?>(null) }
    StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { month = month.minusMonths(1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(
                Bn.monthYear(month),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { month = month.plusMonths(1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
            }
        }
        // Week starts on Saturday (Bangladesh)
        val order = listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
        Row(Modifier.fillMaxWidth()) {
            order.forEach { d ->
                Text(
                    Bn.weekdayShort(d),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        val lead = order.indexOf(month.dayOfWeek)
        val days = month.lengthOfMonth()
        val cells = lead + days
        val rows = (cells + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val idx = r * 7 + col
                    val dom = idx - lead + 1
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (dom in 1..days) {
                            val date = month.withDayOfMonth(dom)
                            DayCell(date, ui, selected == date.toEpochDay()) { selected = date.toEpochDay() }
                        }
                    }
                }
            }
        }
        selected?.let { day ->
            val rec = ui.records[day]
            val text = when {
                rec != null -> "${Bn.date(LocalDate.ofEpochDay(day))}: ${Bn.num(rec.done)} of ${Bn.num(rec.total)} (${Bn.num(rec.percent)}%)" +
                    if (rec.complete) " · complete" else ""
                day > ui.today -> "${Bn.date(LocalDate.ofEpochDay(day))}: not yet"
                day < ui.firstDay -> "${Bn.date(LocalDate.ofEpochDay(day))}: before the app started"
                else -> "${Bn.date(LocalDate.ofEpochDay(day))}: app not opened"
            }
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, ui: ProgressUi, isSelected: Boolean, onClick: () -> Unit) {
    val day = date.toEpochDay()
    val rec = ui.records[day]
    val colors = BcsTheme.colors
    val bg: Color = when {
        rec == null -> Color.Transparent
        rec.complete -> colors.success.copy(alpha = 0.85f)
        rec.total > 0 -> colors.amber.copy(alpha = 0.15f + 0.6f * rec.percent / 100f)
        else -> Color.Transparent
    }
    val missed = rec == null && day < ui.today && day >= ui.firstDay
    val textColor = if (rec?.complete == true) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
    Box(
        Modifier
            .fillMaxSize()
            .background(bg, RoundedCornerShape(10.dp))
            .then(
                if (isSelected || day == ui.today) {
                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                } else if (missed) {
                    Modifier.border(1.dp, colors.red.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                } else Modifier,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(Bn.num(date.dayOfMonth), style = MaterialTheme.typography.labelLarge, color = textColor)
    }
}

@Composable
private fun SubjectRow(s: SubjectProgress) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(com.maruf.bcsprostuti.content.SubjectNames.en(s.name), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("${Bn.num(s.marks)} marks", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
        if (s.totalChapters > 0) {
            val doneCh = minOf(s.nextChapter, s.totalChapters)
            LinearProgressIndicator(
                progress = { doneCh.toFloat() / s.totalChapters },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            )
            Text(
                "${Bn.num(doneCh)}/${Bn.num(s.totalChapters)} chapters done" + if (s.nextChapter >= s.totalChapters) " · revising" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                "${Bn.num(s.nextChapter)} chapters done (no chapter list yet)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.size(2.dp))
    }
}
