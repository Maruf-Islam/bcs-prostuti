package com.maruf.bcsprostuti.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maruf.bcsprostuti.BuildConfig
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.ui.components.ScreenHeader
import com.maruf.bcsprostuti.ui.components.StitchCard
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: SettingsViewModel, onShowWhatsNew: () -> Unit, updatesCard: @Composable () -> Unit = {}) {
    val k by vm.knobs.collectAsStateWithLifecycle()
    val cfg by vm.config.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.message.value = null }
    }

    var timeEdit by remember { mutableStateOf<Pair<String, LocalTime>?>(null) }
    var dateEdit by remember { mutableStateOf(false) }
    var routineDateEdit by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf<android.net.Uri?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::importFile) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(vm::exportBackup) }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { confirmRestore = it }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 40.dp),
        ) {
            ScreenHeader("Settings")

            updatesCard()

            Section("Exam") {
                Row2("Exam date", k.exam()?.let { Bn.date(it) } ?: "Not set") { dateEdit = true }
            }

            Section("Routine") {
                Row2("Day 1", k.routineStartDay()?.let { Bn.date(LocalDate.ofEpochDay(it)) } ?: "Not started — start it on Today") { }
                Hint("Runs until the exam; each part moves on only when you tick it.")
                SwitchRow("Weekly exam (Friday)", k.weeklyExam) { v -> vm.update { it.copy(weeklyExam = v) } }
                if (k.weeklyExam) Stepper("Weekly exam questions", k.weeklyExamQuestions, 10..100) { v -> vm.update { it.copy(weeklyExamQuestions = v) } }
                Stepper("Mistake review per day (max)", k.mistakeReviewPerDay, 0..50) { v -> vm.update { it.copy(mistakeReviewPerDay = v) } }
                Stepper("New words per day", k.vocabPerDay, 1..15) { v -> vm.update { it.copy(vocabPerDay = v) } }
                if (k.routineId != com.maruf.bcsprostuti.weekly.Week.ROUTINE_ID) {
                    Stepper("Memo topics per day", k.memoTopicsPerDay, 1..cfg.memoTopics.size.coerceAtLeast(1)) { v -> vm.update { it.copy(memoTopicsPerDay = v) } }
                    Stepper("Items per memo task", k.memoItemsPerTask, 5..10) { v -> vm.update { it.copy(memoItemsPerTask = v) } }
                    Stepper("Questions per test", k.examQuestions, 5..50) { v -> vm.update { it.copy(examQuestions = v) } }
                    val flexN = cfg.flexibleSubjects.size
                    Stepper(
                        "Subjects per day (besides Bangladesh)",
                        if (k.subjectsPerDay <= 0) flexN else k.subjectsPerDay,
                        1..flexN.coerceAtLeast(1),
                        format = { if (it >= flexN) "All ($it)" else Bn.num(it) },
                    ) { v -> vm.update { it.copy(subjectsPerDay = if (v >= flexN) 0 else v) } }
                    Stepper("Catch-up hint after overdue", k.backlogThreshold, 3..30) { v -> vm.update { it.copy(backlogThreshold = v) } }
                    Stepper("Split chapters longer than (pages)", k.splitPagesOver, 5..100) { v -> vm.update { it.copy(splitPagesOver = v) } }
                    Stepper("Pages per part", k.chunkPages, 3..50) { v -> vm.update { it.copy(chunkPages = v) } }
                }
                Hint("Changes apply from tomorrow's list.")
            }

            Section("Notifications") {
                Row2("Morning reminder", Bn.time(k.morning)) { timeEdit = "morning" to k.morning }
                SwitchRow("Afternoon nudge (if anything is left)", k.afternoonNudge) { v -> vm.update { it.copy(afternoonNudge = v) } }
                if (k.afternoonNudge) Row2("Afternoon time", Bn.time(k.afternoon)) { timeEdit = "afternoon" to k.afternoon }
                Row2("Evening check-in", Bn.time(k.evening)) { timeEdit = "evening" to k.evening }
                SwitchRow("3-minute bedtime recall", k.bedtimeRecall) { v -> vm.update { it.copy(bedtimeRecall = v) } }
                if (k.bedtimeRecall) Row2("Bedtime recall at", Bn.time(k.bedtime)) { timeEdit = "bedtime" to k.bedtime }
                Row2(
                    "Quiet Hours",
                    "${Bn.time(Knobs.time(k.quietStart, LocalTime.MIDNIGHT))} – ${Bn.time(Knobs.time(k.quietEnd, LocalTime.of(6, 0)))}",
                ) { timeEdit = "quietStart" to Knobs.time(k.quietStart, LocalTime.MIDNIGHT) }
            }

            Section("Theme") {
                val options = listOf("system" to "System", "light" to "Poster Light", "dark" to "Dark Blue")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    options.forEachIndexed { i, (id, label) ->
                        SegmentedButton(
                            selected = k.theme == id,
                            onClick = { vm.update { it.copy(theme = id) } },
                            shape = SegmentedButtonDefaults.itemShape(i, options.size),
                        ) { Text(label, maxLines = 1) }
                    }
                }
            }

            val built = cfg.features.filter { it.built }
            if (built.isNotEmpty()) Section("Features") {
                built.forEach { f ->
                    SwitchRow(f.nameEn.ifBlank { f.name }, k.feature(f.id)) { v -> vm.update { it.copy(features = it.features + (f.id to v)) } }
                }
            }

            Section("Content") {
                Text(
                    "Chapters ${counts["chapter"] ?: 0} · Memo items ${counts["memo"] ?: 0} · Words ${counts["vocab"] ?: 0} · Questions ${counts["question"] ?: 0}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Import from file (JSON / word CSV)")
                }
            }

            Section("Backup") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { exportLauncher.launch("bcs-backup-${LocalDate.now()}.json") }) { Text("Back up") }
                    OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) }) { Text("Restore") }
                }
                Hint("Holds all progress, settings and content. Keep it in Downloads.")
            }

            Box(Modifier.padding(horizontal = 16.dp)) { SetupChecklist(compact = false) }

            Section("App") {
                Row2("Version", BuildConfig.VERSION_NAME) { onShowWhatsNew() }
                Row2("Reset all settings to defaults", "") { vm.resetDefaults() }
                Row2("Reset progress (days, tasks, scores)", "") { confirmReset = true }
            }
            Box(Modifier.height(12.dp))
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    timeEdit?.let { (key, initial) ->
        androidx.compose.runtime.key(key) { TimeDialog(initial, onDismiss = { timeEdit = null }) { t ->
            val s = Knobs.fmt(t)
            vm.update {
                when (key) {
                    "morning" -> it.copy(morningTime = s)
                    "afternoon" -> it.copy(afternoonTime = s)
                    "evening" -> it.copy(eveningTime = s)
                    "bedtime" -> it.copy(bedtimeTime = s)
                    "quietStart" -> it.copy(quietStart = s)
                    else -> it
                }
            }
            timeEdit = if (key == "quietStart") "quietEnd" to Knobs.time(k.quietEnd, LocalTime.of(6, 0)) else null
            if (key == "quietEnd") vm.update { it.copy(quietEnd = s) }
        } }
    }

    if (dateEdit) {
        val initial = k.exam()?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { dateEdit = false },
            confirmButton = {
                TextButton(onClick = {
                    val ms = state.selectedDateMillis
                    val d = ms?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    vm.update { it.copy(examDate = d?.toString()) }
                    dateEdit = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { dateEdit = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }

    if (routineDateEdit) {
        val initial = k.routineStartDay()?.let { LocalDate.ofEpochDay(it) }?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { routineDateEdit = false },
            confirmButton = {
                TextButton(onClick = {
                    val d = state.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    if (d != null) vm.update { it.copy(routineStart = d.toString()) }
                    routineDateEdit = false
                }) { Text("Start routine on this date") }
            },
            dismissButton = { TextButton(onClick = { routineDateEdit = false }) { Text("Cancel") } },
        ) {
            Column {
                Text(
                    "Changing the date restarts the routine at Day 1 (today's ticks are kept).",
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
                DatePicker(state)
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset progress?") },
            text = { Text("All day records, tasks, routine position and exam scores are deleted. The question bank, mistakes, quotes and settings stay. The routine starts again at Day 1.") },
            confirmButton = { TextButton(onClick = { vm.resetProgress(); confirmReset = false }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }

    confirmRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmRestore = null },
            title = { Text("Restore backup?") },
            text = { Text("Everything on this phone is replaced by the backup's data. Take a fresh backup first.") },
            confirmButton = { TextButton(onClick = { vm.restoreBackup(uri); confirmRestore = null }) { Text("Restore") } },
            dismissButton = { TextButton(onClick = { confirmRestore = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

@Composable
private fun Row2(title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun Stepper(title: String, value: Int, range: IntRange, format: (Int) -> String = { Bn.num(it) }, onChange: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        FilledTonalIconButton(onClick = { onChange((value - 1).coerceIn(range)) }, enabled = value > range.first) { Text("−") }
        Text(
            format(value),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .width(64.dp)
                .padding(horizontal = 4.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        FilledTonalIconButton(onClick = { onChange((value + 1).coerceIn(range)) }, enabled = value < range.last) { Text("+") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initial: LocalTime, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onPick(LocalTime.of(state.hour, state.minute)) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        text = { TimePicker(state) },
    )
}
