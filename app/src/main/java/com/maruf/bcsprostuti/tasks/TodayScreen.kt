package com.maruf.bcsprostuti.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.plan.LoadSuggestion
import com.maruf.bcsprostuti.ui.components.EmptyState
import com.maruf.bcsprostuti.ui.components.LotusDivider
import com.maruf.bcsprostuti.ui.components.ProgressRing
import com.maruf.bcsprostuti.ui.components.ScreenHeader
import com.maruf.bcsprostuti.ui.components.StitchCard
import com.maruf.bcsprostuti.ui.theme.BcsTheme

@Composable
fun TodayScreen(
    vm: TodayViewModel,
    onOpenTask: (Long) -> Unit,
    setupCard: @Composable () -> Unit,
) {
    val state by vm.ui.collectAsStateWithLifecycle()
    val ui = state
    if (ui == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item {
            ScreenHeader(
                title = "Today",
                subtitle = Bn.dateWithDay(ui.date),
                trailing = { ui.examDaysLeft?.let { ExamCountdown(it) } },
            )
        }
        ui.routineLabel?.let { label ->
            item {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(start = 66.dp, end = 16.dp, bottom = 4.dp),
                )
            }
        }
        if (ui.routineWaiting) item { StartRoutineCard(onToday = { vm.startRoutine(0) }, onTomorrow = { vm.startRoutine(1) }) }
        item { SummaryCard(ui) }
        item { setupCard() }
        if (ui.catchUpActive) item { InfoBanner("Catch-up day: no new optional tasks. Clear the overdue ones.") }
        if (ui.showCatchUpBanner) item { CatchUpBanner(ui.overdueOpen, vm::startCatchUp) }
        ui.loadSuggestion?.let { s -> item { LoadBanner(s, onAccept = { vm.acceptLoad(s) }, onDismiss = vm::dismissLoad) } }
        ui.closeOut?.let { co -> item { CloseOutCard(co, onPick = vm::pinForTomorrow) } }

        if (ui.isEmpty && !ui.routineWaiting) {
            item { EmptyState("Nothing for today", "Once content is added, the daily list shows up here.") }
        }
        section("Do first", ui.pinned, ui, vm, onOpenTask, accent = true)
        section("Overdue", ui.overdue, ui, vm, onOpenTask)
        section("Must-do", ui.mandatory, ui, vm, onOpenTask)
        section("Other", ui.others, ui, vm, onOpenTask)
        if (!ui.isEmpty) item { LotusDivider(Modifier.padding(horizontal = 40.dp, vertical = 16.dp)) }
    }
}

private fun LazyListScope.section(
    title: String,
    rows: List<TaskRow>,
    ui: TodayUi,
    vm: TodayViewModel,
    onOpenTask: (Long) -> Unit,
    accent: Boolean = false,
) {
    if (rows.isEmpty()) return
    item(key = "h-$title") {
        val left = rows.count { !it.done }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = if (accent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (left == 0) "All done" else "${Bn.count(left)} left",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    items(rows, key = { "t-${it.task.id}" }) { row ->
        TaskRowItem(
            row = row,
            redDays = ui.redDays,
            onToggle = { vm.toggle(row.task.id, !row.done) },
            onOpen = { onOpenTask(row.task.id) },
        )
    }
}

@Composable
private fun SummaryCard(ui: TodayUi) {
    StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                done = ui.done,
                total = ui.total,
                color = if (ui.complete) BcsTheme.colors.success else MaterialTheme.colorScheme.primary,
            )
            Column(
                Modifier
                    .padding(start = 18.dp)
                    .weight(1f),
            ) {
                Text(
                    "${Bn.num(ui.done)} of ${Bn.num(ui.total)} done today",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "Must-do: ${Bn.num(ui.mandatoryDone)}/${Bn.num(ui.mandatoryTotal)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(6.dp))
                if (ui.complete) {
                    StatusPill("Complete ✓", BcsTheme.colors.success)
                } else {
                    val (c, n) = ui.consistency
                    if (n > 0) {
                        Text(
                            "${Bn.num(c)} of the last ${Bn.num(n)} days complete",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (ui.streak > 0) {
                    Text(
                        "Streak: ${Bn.num(ui.streak)} days",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamCountdown(daysLeft: Long) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (daysLeft >= 0) Bn.num(daysLeft) else "—",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text("days left", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
    }
}

@Composable
fun StatusPill(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.15f)) {
        Text(
            text,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun ageColor(age: Int, redDays: Int): Color = when {
    age >= redDays -> BcsTheme.colors.red
    age == redDays - 1 && age >= 2 -> BcsTheme.colors.orange
    age >= 2 -> BcsTheme.colors.orange
    else -> BcsTheme.colors.amber
}

@Composable
private fun TaskRowItem(row: TaskRow, redDays: Int, onToggle: () -> Unit, onOpen: () -> Unit) {
    val t = row.task
    val faded = if (row.done) 0.55f else 1f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onOpen, role = Role.Button)
            .padding(start = 12.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = row.done,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = BcsTheme.colors.success),
        )
        Column(
            Modifier
                .weight(1f)
                .padding(start = 4.dp),
        ) {
            Text(
                Bn.task(t.title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = faded),
                textDecoration = if (row.done) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (t.subtitle.isNotBlank()) {
                Text(
                    Bn.task(t.subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = faded),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (row.subsTotal > 0) {
                Text(
                    "Steps ${Bn.num(row.subsDone)}/${Bn.num(row.subsTotal)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = faded),
                )
            }
        }
        if (row.age > 0 && !row.done) {
            val color = ageColor(row.age, redDays)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .background(color, CircleShape),
                )
                Spacer(Modifier.width(4.dp))
                Text("${Bn.num(row.age)}d", style = MaterialTheme.typography.labelMedium, color = color)
            }
        }
    }
}

@Composable
private fun StartRoutineCard(onToday: () -> Unit, onTomorrow: () -> Unit) {
    StitchCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        container = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Text("Daily routine", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(
            Bn.show("The day you start is Day 1 and the routine keeps going from there: main reading, math/mental, Bangla, 5 words and Extra every day; weekly exam on Friday night."),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onTomorrow) { Text("From tomorrow") }
            Button(onClick = onToday) { Text("Start today") }
        }
    }
}

@Composable
private fun InfoBanner(text: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(14.dp),
        )
    }
}

@Composable
private fun CatchUpBanner(overdue: Int, onStart: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                "${Bn.count(overdue)} overdue tasks piled up",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                "Make today a catch-up day? Today's new optional chapters move to tomorrow; today is only overdue + must-do.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = onStart) { Text("Catch-up day") }
            }
        }
    }
}

@Composable
private fun LoadBanner(s: LoadSuggestion, onAccept: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                "Tasks have been left over for a few days",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                "Lighten the load? Subjects per day ${Bn.num(s.fromSubjects)} → ${Bn.num(s.toSubjects)}, " +
                    "memo items ${Bn.num(s.fromItems)} → ${Bn.num(s.toItems)}. You can change it later in Settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Not now") }
                Button(onClick = onAccept) { Text("Reduce") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloseOutCard(co: CloseOutUi, onPick: (Long?) -> Unit) {
    var choice by remember { mutableStateOf<Long?>(null) }
    StitchCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        container = MaterialTheme.colorScheme.surfaceContainerLow,
        stitch = BcsTheme.colors.ornamentAccent.copy(alpha = 0.6f),
    ) {
        Text("Day summary", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.size(4.dp))
        Text("Done: ${Bn.count(co.doneTitles.size)}", style = MaterialTheme.typography.bodyMedium)
        if (co.moving.isEmpty()) {
            Text(
                "Everything done — great day!",
                style = MaterialTheme.typography.bodyMedium,
                color = BcsTheme.colors.success,
                fontWeight = FontWeight.SemiBold,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onPick(null) }) { Text("OK") }
            }
            return@StitchCard
        }
        Text(
            "Moving to tomorrow: ${Bn.count(co.moving.size)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.size(10.dp))
        Text("What comes first tomorrow?", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            co.moving.take(8).forEach { r ->
                FilterChip(
                    selected = choice == r.task.id,
                    onClick = { choice = r.task.id },
                    label = { Text(Bn.show(r.task.title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { onPick(null) }) { Text("Skip") }
            Button(onClick = { onPick(choice) }, enabled = choice != null) { Text("Pin") }
        }
    }
}

@Composable
fun SmallChip(text: String) {
    AssistChip(onClick = {}, label = { Text(text, style = MaterialTheme.typography.labelSmall) })
}
